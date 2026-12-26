package com.sentinel.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sentinel.core.Resource
import com.sentinel.domain.repository.AutoCallSettingsRepository
import com.sentinel.domain.usecase.alerts.ClearIncidentHistoryUseCase
import com.sentinel.domain.usecase.auth.LogoutUseCase
import com.sentinel.domain.usecase.auth.ObserveSessionUseCase
import com.sentinel.domain.usecase.protection.ObserveProtectionStatusUseCase
import com.sentinel.domain.usecase.protection.ToggleProtectionModeUseCase
import com.sentinel.notification.EmergencyCountdownManager
import com.sentinel.permissions.AppPermission
import com.sentinel.permissions.PermissionManager
import com.sentinel.service.ProtectionServiceController
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Drives Settings: profile, permission statuses and logout.
 *
 * Logout is deliberately non-destructive. It stops ProtectionService, turns the
 * saved Protection flag OFF (so no "Protection Active" notification outlives the
 * session), then clears session-scoped state. Room data is never touched by
 * logout; incident history has its own explicit clear action.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase,
    private val permissionManager: PermissionManager,
    private val toggleProtectionMode: ToggleProtectionModeUseCase,
    private val observeProtectionStatus: ObserveProtectionStatusUseCase,
    private val logout: LogoutUseCase,
    private val clearIncidentHistory: ClearIncidentHistoryUseCase,
    private val autoCallSettings: AutoCallSettingsRepository,
    private val countdownManager: EmergencyCountdownManager,
    private val serviceController: ProtectionServiceController
) : ViewModel() {

    /** Permissions refused in the in-app prompt this session. Main-thread only. */
    private val deniedPermissions = mutableSetOf<AppPermission>()
    private var lastLocationGranted = permissionManager.isGranted(AppPermission.LOCATION)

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
        viewModelScope.launch {
            autoCallSettings.observeAutoCallStatus().collect { enabled ->
                _uiState.update { it.copy(isAutoCallEnabled = enabled) }
            }
        }
    }

    /** Re-reads every permission; call whenever the screen resumes (e.g. from system settings). */
    fun refreshPermissions() {
        _uiState.update { it.copy(permissions = buildPermissionItems()) }
        val locationGranted = permissionManager.isGranted(AppPermission.LOCATION)
        if (locationGranted == lastLocationGranted) return
        lastLocationGranted = locationGranted
        viewModelScope.launch {
            if (observeProtectionStatus().first()) serviceController.start()
        }
    }

    fun onPermissionResult(permission: AppPermission, granted: Boolean) {
        if (!granted) deniedPermissions.add(permission)
        refreshPermissions()
    }

    fun onAutoCallToggled(enabled: Boolean) {
        viewModelScope.launch {
            autoCallSettings.setAutoCallStatus(enabled)
        }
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
            countdownManager.clearForLogout()
            serviceController.stop()
            toggleProtectionMode(false)
            logout()
            eventChannel.send(SettingsEvent.LoggedOut)
        }
    }

    fun onClearHistoryClick() {
        _uiState.update { it.copy(isClearHistoryDialogVisible = true) }
    }

    fun onClearHistoryDismissed() {
        _uiState.update { it.copy(isClearHistoryDialogVisible = false) }
    }

    fun onClearHistoryConfirmed() {
        if (_uiState.value.isClearingHistory) return
        _uiState.update { it.copy(isClearHistoryDialogVisible = false, isClearingHistory = true) }
        viewModelScope.launch {
            val result = clearIncidentHistory()
            _uiState.update { it.copy(isClearingHistory = false) }
            eventChannel.send(
                if (result is Resource.Success) {
                    SettingsEvent.HistoryCleared
                } else {
                    SettingsEvent.Message(result.message ?: "Could not clear incident history.")
                }
            )
        }
    }

    private fun buildPermissionItems(): List<PermissionItem> =
        AppPermission.entries.map { permission ->
            val granted = permissionManager.isGranted(permission)
            if (granted) deniedPermissions.remove(permission)
            PermissionItem(permission, granted, permission in deniedPermissions)
        }
}