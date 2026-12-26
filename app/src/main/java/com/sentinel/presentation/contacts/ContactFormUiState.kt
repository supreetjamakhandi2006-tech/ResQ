package com.sentinel.presentation.contacts

/**
 * Everything the add/edit contact form needs to render.
 *
 * [isLoading] covers fetching an existing contact in edit mode;
 * [isSaving] covers the write after the user taps Save.
 */
data class ContactFormUiState(
    val isEditMode: Boolean = false,
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    val name: String = "",
    val phoneNumber: String = "",
    val relationship: String = "",
    val nameError: String? = null,
    val phoneError: String? = null,
    val relationshipError: String? = null,
    val formError: String? = null,
    val loadErrorMessage: String? = null
)