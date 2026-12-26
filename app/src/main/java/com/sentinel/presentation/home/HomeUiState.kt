package com.sentinel.presentation.home

/**
 * Everything the Home screen needs to render, in one immutable snapshot.
 */
data class HomeUiState(
    val userFirstName: String? = null,
    val isProtectionActive: Boolean = false,
    val contactCount: Int = 0,
    val isNotificationPermissionDenied: Boolean = false,
    val isSmsPermissionMissing: Boolean = false,
    val isLocationPermissionMissing: Boolean = false,
    val errorMessage: String? = null
)