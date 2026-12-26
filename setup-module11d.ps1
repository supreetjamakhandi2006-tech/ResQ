$rel = "app\src\main\java\com\sentinel\presentation\home"
New-Item -ItemType Directory -Force -Path $rel | Out-Null
$dir = (Resolve-Path $rel).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)

$state = @'
package com.sentinel.presentation.home

/**
 * Everything the Home screen needs to render, in one immutable snapshot.
 */
data class HomeUiState(
    val userFirstName: String? = null,
    val isProtectionActive: Boolean = false,
    val contactCount: Int = 0,
    val isNotificationPermissionDenied: Boolean = false,
    val errorMessage: String? = null
)
'@
[System.IO.File]::WriteAllText((Join-Path $dir "HomeUiState.kt"), $state, $utf8)

$event = @'
package com.sentinel.presentation.home

/**
 * One-shot commands from the ViewModel to the Home screen.
 * Permission prompts need an Activity, so the UI layer must launch them.
 */
sealed interface HomeEvent {
    data object RequestNotificationPermission : HomeEvent
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "HomeEvent.kt"), $event, $utf8)

$vm = @'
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
        val isPermissionDenied: Boolean = false,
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
            isNotificationPermissionDenied = transient.isPermissionDenied,
            errorMessage = transient.errorMessage
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HomeUiState())

    init {
        viewModelScope.launch { reconcileServiceWithSavedState(observeProtectionStatus().first()) }
    }

    /** Called when the user flips the Protection Mode switch. */
    fun onProtectionToggled(enable: Boolean) {
        viewModelScope.launch {
            transientState.value = TransientState()
            when {
                !enable -> disableProtection()
                permissionManager.isGranted(AppPermission.NOTIFICATIONS) -> enableProtection()
                else -> eventChannel.send(HomeEvent.RequestNotificationPermission)
            }
        }
    }

    /** Called with the outcome of the permission prompt this ViewModel requested. */
    fun onNotificationPermissionResult(granted: Boolean) {
        viewModelScope.launch {
            if (granted) {
                enableProtection()
            } else {
                transientState.update { it.copy(isPermissionDenied = true) }
            }
        }
    }

    private suspend fun enableProtection() {
        if (!startService()) {
            transientState.update { it.copy(errorMessage = START_FAILED_MESSAGE) }
            return
        }
        toggleProtectionMode(true)
    }

    private suspend fun disableProtection() {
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
            "Protection Mode was turned off because Sentinel could not restart it. Turn it on again to resume."
    }
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "HomeViewModel.kt"), $vm, $utf8)

Write-Host "Module 11d done: HomeUiState, HomeEvent, HomeViewModel created." -ForegroundColor Green