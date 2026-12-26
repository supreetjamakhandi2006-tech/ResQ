package com.sentinel.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sentinel.domain.usecase.auth.ObserveSessionUseCase
import com.sentinel.domain.usecase.contacts.GetContactsUseCase
import com.sentinel.domain.usecase.protection.ObserveProtectionStatusUseCase
import com.sentinel.domain.usecase.protection.ToggleProtectionModeUseCase
import com.sentinel.permissions.AppPermission
import com.sentinel.permissions.PermissionManager
import com.sentinel.service.ProtectionServiceController
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Drives the Home screen.
 *
 * The use cases only persist state; this ViewModel pairs every persisted
 * change with the matching ProtectionService start/stop command.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
    getContacts: GetContactsUseCase,
    private val observeProtectionStatus: ObserveProtectionStatusUseCase,
    private val toggleProtectionMode: ToggleProtectionModeUseCase,
    private val permissionManager: PermissionManager,
    private val serviceController: ProtectionServiceController
) : ViewModel() {

    /** UI-only messages that are not backed by any repository. */
    private data class TransientState(
        val isNotificationPermissionGranted: Boolean = true,
        val isSmsPermissionGranted: Boolean = true,
        val isLocationPermissionGranted: Boolean = true,
        val errorMessage: String? = null
    )

    private val transientState = MutableStateFlow(TransientState())
    private val eventChannel = Channel<HomeEvent>(Channel.BUFFERED)

    val events = eventChannel.receiveAsFlow()

    val uiState: StateFlow<HomeUiState> = combine(
        observeSession(),
        getContacts(),
        observeProtectionStatus(),
        transientState
    ) { user, contacts, isActive, transient ->
        HomeUiState(
            userFirstName = user?.fullName?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() },
            isProtectionActive = isActive,
            contactCount = contacts.size,
            isNotificationPermissionDenied = !transient.isNotificationPermissionGranted,
            isSmsPermissionMissing = isActive && !transient.isSmsPermissionGranted,
            isLocationPermissionMissing = isActive && !transient.isLocationPermissionGranted,
            errorMessage = transient.errorMessage
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HomeUiState())

    init {
        refreshPermissions()
        viewModelScope.launch { reconcileServiceWithSavedState(observeProtectionStatus().first()) }
    }

    /** Re-reads permissions after returning from system settings. */
    fun refreshPermissions() {
        transientState.update {
            it.copy(
                isNotificationPermissionGranted = permissionManager.isGranted(AppPermission.NOTIFICATIONS),
                isSmsPermissionGranted = permissionManager.isGranted(AppPermission.SMS),
                isLocationPermissionGranted = permissionManager.isGranted(AppPermission.LOCATION),
                errorMessage = null
            )
        }
    }

    /** Called when the user flips the Protection Mode switch. */
    fun onProtectionToggled(enable: Boolean) {
        viewModelScope.launch {
            transientState.value = TransientState(
                isNotificationPermissionGranted = permissionManager.isGranted(AppPermission.NOTIFICATIONS),
                isSmsPermissionGranted = permissionManager.isGranted(AppPermission.SMS),
                isLocationPermissionGranted = permissionManager.isGranted(AppPermission.LOCATION)
            )
            when {
                !enable -> disableProtection()
                !permissionManager.isGranted(AppPermission.NOTIFICATIONS) ->
                    eventChannel.send(HomeEvent.RequestNotificationPermission)
                !permissionManager.isGranted(AppPermission.SMS) ->
                    eventChannel.send(HomeEvent.RequestSmsPermission)
                else -> enableProtection()
            }
        }
    }

    /** Called with the outcome of the notification prompt this ViewModel requested. */
    fun onNotificationPermissionResult(granted: Boolean) {
        viewModelScope.launch {
            if (!granted) {
                transientState.update {
                    it.copy(isNotificationPermissionGranted = false, errorMessage = null)
                }
            } else if (!permissionManager.isGranted(AppPermission.SMS)) {
                eventChannel.send(HomeEvent.RequestSmsPermission)
            } else {
                enableProtection()
            }
        }
    }

    /** Called with the outcome of the SMS prompt. Protection Mode still runs if denied. */
    fun onSmsPermissionResult(granted: Boolean) {
        viewModelScope.launch {
            transientState.update { it.copy(isSmsPermissionGranted = granted, errorMessage = null) }
            enableProtection()
        }
    }

    private suspend fun enableProtection() {
        transientState.update { it.copy(errorMessage = null) }
        if (!startService()) {
            transientState.update { it.copy(errorMessage = START_FAILED_MESSAGE) }
            return
        }
        toggleProtectionMode(true)
    }

    private suspend fun disableProtection() {
        transientState.update { it.copy(errorMessage = null) }
        serviceController.stop()
        toggleProtectionMode(false)
    }

    /**
     * Self-healing: the saved flag can say ON while the service is dead
     * (force-stop, process kill) or the permission was revoked in Settings.
     * Starting an already-running service is harmless, so we simply re-issue it.
     */
    private suspend fun reconcileServiceWithSavedState(isSavedActive: Boolean) {
        if (!isSavedActive) return
        val canRun = permissionManager.isGranted(AppPermission.NOTIFICATIONS) && startService()
        if (!canRun) {
            disableProtection()
            transientState.update { it.copy(errorMessage = RESTART_FAILED_MESSAGE) }
        }
    }

    /** Returns false when the OS refuses a foreground-service start (e.g. app in background). */
    private fun startService(): Boolean = try {
        serviceController.start()
        true
    } catch (e: IllegalStateException) {
        false
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val START_FAILED_MESSAGE = "Could not start Protection Mode. Please try again."
        const val RESTART_FAILED_MESSAGE =
            "Protection Mode was turned off because ResQ could not restart it. Turn it on again to resume."
    }
}