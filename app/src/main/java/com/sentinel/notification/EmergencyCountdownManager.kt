package com.sentinel.notification

import android.util.Log
import com.sentinel.core.DispatcherProvider
import com.sentinel.core.Resource
import com.sentinel.data.datastore.CountdownRecoveryAction
import com.sentinel.data.datastore.CountdownRecoveryStore
import com.sentinel.data.datastore.PersistedCountdown
import com.sentinel.data.datastore.recoveryAction
import com.sentinel.domain.model.AlertDispatchResult
import com.sentinel.domain.usecase.alerts.CancelEmergencyAlertUseCase
import com.sentinel.domain.usecase.alerts.CreateEmergencyAlertUseCase
import com.sentinel.domain.usecase.alerts.DispatchEmergencyAlertUseCase
import com.sentinel.sensor.LocationPolicy
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Runs the "Are you OK?" confirmation countdown after a possible crash.
 *
 * Only one countdown can run at a time. A PENDING incident is recorded when
 * the countdown starts. If the user cancels, the incident becomes CANCELLED.
 * When the countdown expires, the incident is dispatched to every emergency
 * contact and becomes SENT or FAILED.
 *
 * The countdown's start time and incident id are persisted. If the process is
 * killed mid-countdown, [restoreIfNeeded] resumes from the original deadline
 * instead of losing the safety check.
 */
@Singleton
class EmergencyCountdownManager @Inject constructor(
    private val notificationManager: EmergencyNotificationManager,
    private val createAlert: CreateEmergencyAlertUseCase,
    private val dispatchAlert: DispatchEmergencyAlertUseCase,
    private val cancelAlert: CancelEmergencyAlertUseCase,
    private val recoveryStore: CountdownRecoveryStore,
    dispatcherProvider: DispatcherProvider,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatcherProvider.default)

    private var countdownJob: Job? = null
    private var alertId: Long? = null
    private var latitude: Double? = null
    private var longitude: Double? = null
    private var locationCapturedAtMillis: Long? = null
    private var cancelled = false
    private var dispatching = false
    private var actionToken: String? = null

    @Volatile
    private var sendHelpRequested = false

    @Volatile
    private var dispatchNow = false

    @Volatile
    private var restorePending = false

    @Volatile
    private var generation = 0L

    @Volatile
    private var pendingRestoreAction: PendingRestoreAction? = null

    private data class PendingRestoreAction(
        val generation: Long,
        val token: String,
        val sendHelp: Boolean,
    )

    @Synchronized
    fun startCountdown(
        latitude: Double? = null,
        longitude: Double? = null,
        locationCapturedAtMillis: Long? = null,
    ) {
        beginCountdown(
            startedAtMillis = System.currentTimeMillis(),
            alertId = null,
            latitude = latitude,
            longitude = longitude,
            locationCapturedAtMillis = locationCapturedAtMillis,
        )
    }

    /** Resumes a countdown that was active before the process was killed. */
    @Synchronized
    fun restoreIfNeeded() {
        if (restorePending) return
        restorePending = true
        val restoreGeneration = generation
        scope.launch {
            try {
                val saved = try {
                    recoveryStore.state.first()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Could not read restored countdown state", e)
                    null
                } ?: return@launch

                when (saved.recoveryAction()) {
                    CountdownRecoveryAction.IGNORE_CANCELLED -> {
                        saved.alertId?.let { cancelAlert(it) }
                        notificationManager.cancelAll()
                        recoveryStore.clear()
                        Log.i(TAG, "Restored countdown was already cancelled; ignoring it")
                        return@launch
                    }

                    CountdownRecoveryAction.IGNORE_INTERRUPTED_DISPATCH -> {
                        notificationManager.showAlertOutcome(
                            AlertDispatchResult(
                                sentCount = 0,
                                totalCount = 0,
                                failureMessage = MESSAGE_INTERRUPTED_DISPATCH,
                            )
                        )
                        recoveryStore.clear()
                        Log.w(TAG, "Restored an interrupted dispatch; skipping it to avoid duplicate SMS")
                        return@launch
                    }

                    CountdownRecoveryAction.DISPATCH_NOW,
                    CountdownRecoveryAction.RESTORE -> Unit
                }

                val began = synchronized(this) {
                    if (generation != restoreGeneration || countdownJob?.isActive == true) {
                        false
                    } else {
                        saved.actionToken?.takeIf { it.isNotBlank() }?.let { actionToken = it }
                        beginCountdown(
                            startedAtMillis = saved.startedAtMillis,
                            alertId = saved.alertId,
                            latitude = saved.latitude,
                            longitude = saved.longitude,
                            locationCapturedAtMillis = saved.locationCapturedAtMillis,
                            dispatchNow = saved.sendHelpRequested,
                            actionToken = saved.actionToken,
                        )
                    }
                }
                if (began) {
                    applyPendingRestoreAction(restoreGeneration)
                    Log.w(TAG, "Restored emergency confirmation countdown after process death")
                } else {
                    Log.i(TAG, "Countdown already active; restored state ignored")
                }
            } finally {
                restorePending = false
            }
        }
    }

    private fun deferRestoreAction(actionToken: String?, sendHelp: Boolean): Boolean {
        if (restorePending && this.actionToken.isNullOrBlank() && !actionToken.isNullOrBlank()) {
            pendingRestoreAction = PendingRestoreAction(generation, actionToken, sendHelp)
            Log.i(TAG, "Deferred emergency notification action until restore completes")
            return true
        }
        return false
    }

    private fun applyPendingRestoreAction(restoreGeneration: Long) {
        val pending = synchronized(this) {
            val value = pendingRestoreAction?.takeIf { it.generation == restoreGeneration }
            pendingRestoreAction = null
            value
        } ?: return
        val expectedToken = synchronized(this) { actionToken }
        if (!EmergencyActionReceiver.isValidActionToken(expectedToken, pending.token)) return
        if (pending.sendHelp) {
            sendHelpNow(pending.token)
        } else {
            cancel(pending.token)
        }
    }

    @Synchronized
    fun cancel(actionToken: String?) {
        if (!EmergencyActionReceiver.isValidActionToken(this.actionToken, actionToken)) {
            if (deferRestoreAction(actionToken, sendHelp = false)) return
            Log.w(TAG, "Ignored emergency notification action with a stale token")
            return
        }
        if (countdownJob?.isActive != true) {
            Log.i(TAG, "No active countdown to cancel")
            return
        }
        if (dispatching) {
            Log.i(TAG, "Alert dispatch already started; cancellation ignored")
            return
        }

        cancelled = true
        val createdAlertId = alertId
        alertId = null
        dispatchNow = false
        scope.launch {
            recoveryStore.markCancelled()
            createdAlertId?.let { cancelAlert(it) }
            notificationManager.cancelAll()
            recoveryStore.clear()
        }
        Log.i(TAG, "Emergency confirmation countdown cancelled")
    }

    @Synchronized
    fun clearForLogout() {
        generation++
        pendingRestoreAction = null
        countdownJob?.cancel()
        countdownJob = null
        alertId = null
        latitude = null
        longitude = null
        locationCapturedAtMillis = null
        cancelled = false
        dispatching = false
        sendHelpRequested = false
        dispatchNow = false
        actionToken = null
        notificationManager.cancelAll()
        scope.launch { recoveryStore.clear() }
    }

    /** Skips the remaining countdown and dispatches the alert immediately. */
    @Synchronized
    fun sendHelpNow(actionToken: String?) {
        if (!EmergencyActionReceiver.isValidActionToken(this.actionToken, actionToken)) {
            if (deferRestoreAction(actionToken, sendHelp = true)) return
            Log.w(TAG, "Ignored emergency notification action with a stale token")
            return
        }
        if (dispatching || cancelled || (countdownJob?.isActive != true && !restorePending)) return
        sendHelpRequested = true
        dispatchNow = true
        scope.launch {
            if (recoveryStore.markSendHelpRequested()) {
                notificationManager.showAlertSending()
            }
        }
        Log.w(TAG, "Manual Send Help requested; dispatching immediately")
    }

    @Synchronized
    private fun beginCountdown(
        startedAtMillis: Long,
        alertId: Long?,
        latitude: Double?,
        longitude: Double?,
        locationCapturedAtMillis: Long? = null,
        dispatchNow: Boolean = false,
        actionToken: String? = null,
    ): Boolean {
        if (countdownJob?.isActive == true) return false

        generation++
        val currentGeneration = generation
        val token = actionToken?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        this.actionToken = token

        val locationIsUsable = LocationPolicy.isRestoredLocationUsable(
            latitude = latitude,
            longitude = longitude,
            capturedAtMillis = locationCapturedAtMillis,
            nowMillis = System.currentTimeMillis(),
        )
        val safeLatitude = latitude.takeIf { locationIsUsable }
        val safeLongitude = longitude.takeIf { locationIsUsable }
        val safeCaptureTime = locationCapturedAtMillis.takeIf { locationIsUsable }

        notificationManager.cancelAll()
        cancelled = false
        dispatching = false
        sendHelpRequested = dispatchNow
        this.dispatchNow = dispatchNow
        this.alertId = alertId
        this.latitude = safeLatitude
        this.longitude = safeLongitude
        this.locationCapturedAtMillis = safeCaptureTime
        countdownJob = scope.launch {
            runCountdown(startedAtMillis, alertId, token, currentGeneration)
        }
        return true
    }

    private suspend fun runCountdown(
        startedAtMillis: Long,
        restoredAlertId: Long?,
        token: String,
        currentGeneration: Long,
    ) {
        try {
            var currentAlertId = restoredAlertId
            if (currentAlertId == null) {
                currentAlertId = try {
                    (createAlert(latitude, longitude) as? Resource.Success<Long>)?.data
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Could not create incident history record", e)
                    null
                }
            }

            if (!isCurrentGeneration(currentGeneration)) return

            val alreadyCancelled = synchronized(this) {
                alertId = currentAlertId
                cancelled
            }
            if (alreadyCancelled) {
                currentAlertId?.let { cancelAlert(it) }
                recoveryStore.clear()
                return
            }

            recoveryStore.save(
                PersistedCountdown(
                    startedAtMillis = startedAtMillis,
                    alertId = currentAlertId,
                    latitude = latitude,
                    longitude = longitude,
                    locationCapturedAtMillis = locationCapturedAtMillis,
                    sendHelpRequested = sendHelpRequested,
                    actionToken = token,
                )
            )

            Log.w(TAG, "Starting emergency confirmation countdown")
            val deadline = startedAtMillis + TOTAL_COUNTDOWN_MS
            while (true) {
                if (!isCurrentGeneration(currentGeneration) || isCancelled()) return
                if (dispatchNow) break
                val remainingMillis = deadline - System.currentTimeMillis()
                if (remainingMillis <= 0) break
                notificationManager.showCountdown(
                    COUNTDOWN_SECONDS,
                    remainingSeconds(remainingMillis),
                    token,
                )
                delay(minOf(ONE_SECOND_MS, remainingMillis))
            }

            if (!isCurrentGeneration(currentGeneration)) return
            val shouldDispatch = synchronized(this) {
                if (generation != currentGeneration || cancelled) {
                    false
                } else {
                    dispatching = true
                    true
                }
            }
            if (!shouldDispatch) return
            if (!isCurrentGeneration(currentGeneration)) return

            recoveryStore.save(
                PersistedCountdown(
                    startedAtMillis = startedAtMillis,
                    alertId = currentAlertId,
                    latitude = latitude,
                    longitude = longitude,
                    locationCapturedAtMillis = locationCapturedAtMillis,
                    dispatching = true,
                    sendHelpRequested = sendHelpRequested,
                    actionToken = token,
                )
            )

            if (!isCurrentGeneration(currentGeneration)) return
            notificationManager.showAlertSending()
            val result = dispatchAlert(currentAlertId, latitude, longitude)
            if (!isCurrentGeneration(currentGeneration)) return
            notificationManager.showAlertOutcome(result)
            Log.w(
                TAG,
                "Confirmation countdown expired; alert sent to " +
                    "${result.sentCount} of ${result.totalCount} contact(s)",
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Emergency alert dispatch failed unexpectedly", e)
            if (isCurrentGeneration(currentGeneration)) {
                notificationManager.showAlertOutcome(
                    AlertDispatchResult(
                        sentCount = 0,
                        totalCount = 0,
                        failureMessage = "The emergency alert could not be completed.",
                    )
                )
            }
        } finally {
            val shouldClear = synchronized(this) {
                if (generation != currentGeneration) {
                    false
                } else {
                    countdownJob = null
                    alertId = null
                    latitude = null
                    longitude = null
                    locationCapturedAtMillis = null
                    cancelled = false
                    dispatching = false
                    sendHelpRequested = false
                    dispatchNow = false
                    actionToken = null
                    true
                }
            }
            if (shouldClear) recoveryStore.clear()
        }
    }

    @Synchronized
    private fun isCancelled(): Boolean = cancelled

    @Synchronized
    private fun isCurrentGeneration(currentGeneration: Long): Boolean =
        generation == currentGeneration

    private fun remainingSeconds(remainingMillis: Long): Int =
        ((remainingMillis + ONE_SECOND_MS - 1) / ONE_SECOND_MS)
            .toInt()
            .coerceIn(1, COUNTDOWN_SECONDS)

    companion object {
        const val COUNTDOWN_SECONDS = 30
        private const val ONE_SECOND_MS = 1_000L
        private const val TOTAL_COUNTDOWN_MS = COUNTDOWN_SECONDS * ONE_SECOND_MS
        private const val TAG = "EmergencyCountdown"
        private const val MESSAGE_INTERRUPTED_DISPATCH =
            "The previous emergency alert was interrupted before it could be sent."
    }
}
