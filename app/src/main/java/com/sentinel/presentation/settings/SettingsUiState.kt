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
    val isLoggingOut: Boolean = false,
    val isClearHistoryDialogVisible: Boolean = false,
    val isClearingHistory: Boolean = false,
    val isAutoCallEnabled: Boolean = false
)
