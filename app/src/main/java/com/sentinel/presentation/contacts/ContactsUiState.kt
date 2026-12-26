package com.sentinel.presentation.contacts

import com.sentinel.domain.model.EmergencyContact

/**
 * Everything the Contacts list screen needs to render.
 *
 * [isLoading] is true only until Room delivers its first list, so the empty
 * state never flashes before the real data arrives.
 */
data class ContactsUiState(
    val contacts: List<EmergencyContact> = emptyList(),
    val isLoading: Boolean = true,
    val contactPendingDelete: EmergencyContact? = null,
    val errorMessage: String? = null
)