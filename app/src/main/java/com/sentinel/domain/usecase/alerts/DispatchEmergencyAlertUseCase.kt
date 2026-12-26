package com.sentinel.domain.usecase.alerts

import com.sentinel.core.Resource
import com.sentinel.domain.call.EmergencyCallSender
import com.sentinel.domain.model.AlertDispatchResult
import com.sentinel.domain.model.AlertStatus
import com.sentinel.domain.model.EmergencyAlert
import com.sentinel.domain.repository.AutoCallSettingsRepository
import com.sentinel.domain.repository.ContactRepository
import com.sentinel.domain.repository.EmergencyAlertRepository
import com.sentinel.domain.sms.EmergencySmsSender
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * Sends the emergency message to every saved contact and records the
 * outcome on the incident. One failed recipient never blocks the others.
 * A best-effort backend sync runs after the local result is saved.
 */
class DispatchEmergencyAlertUseCase @Inject constructor(
    private val contactRepository: ContactRepository,
    private val smsSender: EmergencySmsSender,
    private val autoCallSettings: AutoCallSettingsRepository,
    private val callSender: EmergencyCallSender,
    private val alertRepository: EmergencyAlertRepository,
    private val syncAlert: SyncEmergencyAlertUseCase,
) {

    suspend operator fun invoke(
        alertId: Long?,
        latitude: Double? = null,
        longitude: Double? = null,
    ): AlertDispatchResult {
        val message = buildMessage(latitude, longitude)
        val contacts = try {
            contactRepository.observeContacts().first()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return finish(
                alertId = alertId,
                latitude = latitude,
                longitude = longitude,
                result = AlertDispatchResult(
                    sentCount = 0,
                    totalCount = 0,
                    failureMessage = MESSAGE_CONTACTS_UNAVAILABLE,
                    ),
                note = "Alert not sent: emergency contacts could not be loaded.",
            )
        }

        if (contacts.isEmpty()) {
            return finish(
                alertId = alertId,
                latitude = latitude,
                longitude = longitude,
                result = AlertDispatchResult(
                    sentCount = 0,
                    totalCount = 0,
                    failureMessage = MESSAGE_NO_CONTACTS,
                    ),
                note = "Alert not sent: no emergency contacts saved.",
            )
        }

        var sentCount = 0
        var firstFailure: String? = null
        for (contact in contacts) {
            when (val result = smsSender.send(contact.phoneNumber, message)) {
                is Resource.Success -> sentCount++
                is Resource.Error -> if (firstFailure == null) firstFailure = result.message
                else -> Unit
            }
        }

        val autoCallEnabled = try {
            autoCallSettings.observeAutoCallStatus().first()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        var callAttempted = false
        var firstCallFailure: String? = null
        if (autoCallEnabled) {
            callAttempted = true
            for (contact in contacts) {
                when (val result = callSender.call(contact.phoneNumber)) {
                    is Resource.Success -> Unit
                    is Resource.Error -> if (firstCallFailure == null) {
                        firstCallFailure = result.message
                    }
                    else -> Unit
                }
            }
        }
        val callNote = if (callAttempted && firstCallFailure != null) {
            " Auto-call: $firstCallFailure"
        } else {
            ""
        }

        return if (sentCount > 0) {
            val failedCount = contacts.size - sentCount
            finish(
                alertId = alertId,
                latitude = latitude,
                longitude = longitude,
                result = AlertDispatchResult(
                    sentCount = sentCount,
                    totalCount = contacts.size,
                    failureMessage = if (failedCount > 0) {
                        "$failedCount contact(s) could not be reached."
                    } else {
                        null
                    },
                    ),
                note = "Alert sent to $sentCount of ${contacts.size} emergency contact(s).$callNote",
            )
        } else {
            finish(
                alertId = alertId,
                latitude = latitude,
                longitude = longitude,
                result = AlertDispatchResult(
                    sentCount = 0,
                    totalCount = contacts.size,
                    failureMessage = firstFailure ?: MESSAGE_SEND_FAILED,
                    ),
                note = "Alert not sent: ${firstFailure ?: MESSAGE_SEND_FAILED}$callNote",
            )
        }
    }

    private fun buildMessage(latitude: Double?, longitude: Double?): String {
        if (latitude == null || longitude == null) return MESSAGE
        if (!latitude.isFinite() || !longitude.isFinite()) return MESSAGE
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return MESSAGE
        val mapsUrl = String.format(
            Locale.US,
            "https://maps.google.com/?q=%.6f,%.6f",
            latitude,
            longitude,
        )
        return "$MESSAGE Location: $mapsUrl"
    }

    private suspend fun finish(
        alertId: Long?,
        latitude: Double?,
        longitude: Double?,
        result: AlertDispatchResult,
        note: String,
    ): AlertDispatchResult {
        if (alertId != null) {
            val status = if (result.wasSent) AlertStatus.SENT else AlertStatus.FAILED
            alertRepository.updateStatus(
                alertId = alertId,
                status = status,
                note = note,
            )
            try {
                syncAlert(
                    EmergencyAlert(
                        id = alertId,
                        timestamp = System.currentTimeMillis(),
                        status = status,
                        latitude = latitude,
                        longitude = longitude,
                        note = note,
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                Unit
            }
        }
        return result
    }

    private companion object {
        const val MESSAGE =
            "SENTINEL: A possible crash was detected and the user did not respond to the " +
                "safety check. Please contact them now. Automated message."
        const val MESSAGE_NO_CONTACTS = "No emergency contacts are saved."
        const val MESSAGE_CONTACTS_UNAVAILABLE = "Emergency contacts could not be loaded."
        const val MESSAGE_SEND_FAILED = "No emergency messages could be sent."
    }
}
