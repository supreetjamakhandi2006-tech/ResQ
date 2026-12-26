$rel = "app\src\main\java\com\sentinel\presentation\settings"
New-Item -ItemType Directory -Force -Path $rel | Out-Null
$dir = (Resolve-Path $rel).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)

$state = @'
package com.sentinel.presentation.settings

import com.sentinel.domain.model.User
import com.sentinel.permissions.AppPermission

/**
 * One row in the Permissions section.
 *
 * [wasDenied] is true once the user refused the in-app prompt during this
 * session, so the row offers "Open settings" instead of asking again.
 */
data class PermissionItem(
    val permission: AppPermission,
    val isGranted: Boolean,
    val wasDenied: Boolean
)

/** Everything the Settings screen needs to render. */
data class SettingsUiState(
    val user: User? = null,
    val permissions: List<PermissionItem> = emptyList(),
    val isLogoutDialogVisible: Boolean = false,
    val isLoggingOut: Boolean = false
)
'@
[System.IO.File]::WriteAllText((Join-Path $dir "SettingsUiState.kt"), $state, $utf8)

$event = @'
package com.sentinel.presentation.settings

/** One-shot commands from the Settings ViewModel to its screen. */
sealed interface SettingsEvent {
    /** Logout finished; the screen should navigate to Login. */
    data object LoggedOut : SettingsEvent
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "SettingsEvent.kt"), $event, $utf8)

$vm = @'
package com.sentinel.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sentinel.domain.usecase.auth.LogoutUseCase
import com.sentinel.domain.usecase.auth.ObserveSessionUseCase
import com.sentinel.domain.usecase.protection.ToggleProtectionModeUseCase
import com.sentinel.permissions.AppPermission
import com.sentinel.permissions.PermissionManager
import com.sentinel.service.ProtectionServiceController
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Drives Settings: profile, permission statuses and logout.
 *
 * Logout is deliberately non-destructive. It stops ProtectionService, turns the
 * saved Protection flag OFF (so no "Protection Active" notification outlives the
 * session), then clears only the session. Room data is never touched.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
    private val permissionManager: PermissionManager,
    private val toggleProtectionMode: ToggleProtectionModeUseCase,
    private val logout: LogoutUseCase,
    private val serviceController: ProtectionServiceController
) : ViewModel() {

    /** Permissions refused in the in-app prompt this session. Main-thread only. */
    private val deniedPermissions = mutableSetOf<AppPermission>()

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<SettingsEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        refreshPermissions()
        viewModelScope.launch {
            observeSession().collect { user ->
                // Keep the last known profile when the session clears, so the
                // card does not blank out for a moment while logout navigates away.
                _uiState.update { it.copy(user = user ?: it.user) }
            }
        }
    }

    /** Re-reads every permission; call whenever the screen resumes (e.g. from system settings). */
    fun refreshPermissions() {
        _uiState.update { it.copy(permissions = buildPermissionItems()) }
    }

    fun onPermissionResult(permission: AppPermission, granted: Boolean) {
        if (!granted) deniedPermissions.add(permission)
        refreshPermissions()
    }

    fun onLogoutClick() {
        _uiState.update { it.copy(isLogoutDialogVisible = true) }
    }

    fun onLogoutDismissed() {
        _uiState.update { it.copy(isLogoutDialogVisible = false) }
    }

    fun onLogoutConfirmed() {
        if (_uiState.value.isLoggingOut) return
        _uiState.update { it.copy(isLogoutDialogVisible = false, isLoggingOut = true) }
        viewModelScope.launch {
            serviceController.stop()
            toggleProtectionMode(false)
            logout()
            eventChannel.send(SettingsEvent.LoggedOut)
        }
    }

    private fun buildPermissionItems(): List<PermissionItem> =
        AppPermission.entries.map { permission ->
            val granted = permissionManager.isGranted(permission)
            if (granted) deniedPermissions.remove(permission)
            PermissionItem(permission, granted, permission in deniedPermissions)
        }
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "SettingsViewModel.kt"), $vm, $utf8)

Write-Host "Module 13b done: SettingsUiState, SettingsEvent, SettingsViewModel created." -ForegroundColor Green