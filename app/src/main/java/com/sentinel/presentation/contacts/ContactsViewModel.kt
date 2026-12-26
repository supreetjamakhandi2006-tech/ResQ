package com.sentinel.presentation.contacts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sentinel.core.Resource
import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.usecase.contacts.DeleteContactUseCase
import com.sentinel.domain.usecase.contacts.GetContactsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Drives the Contacts list: live data from Room plus the delete-confirmation flow.
 * Add and edit happen on the separate form screen.
 */
@HiltViewModel
class ContactsViewModel @Inject constructor(
    getContacts: GetContactsUseCase,
    private val deleteContact: DeleteContactUseCase
) : ViewModel() {

    /** UI-only state that no repository knows about. */
    private data class TransientState(
        val pendingDelete: EmergencyContact? = null,
        val errorMessage: String? = null
    )

    private val transientState = MutableStateFlow(TransientState())

    val uiState: StateFlow<ContactsUiState> = combine(
        getContacts(),
        transientState
    ) { contacts, transient ->
        ContactsUiState(
            contacts = contacts,
            isLoading = false,
            contactPendingDelete = transient.pendingDelete,
            errorMessage = transient.errorMessage
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ContactsUiState())

    /** The user tapped Delete on a list item: ask for confirmation first. */
    fun onDeleteRequested(contact: EmergencyContact) {
        transientState.value = TransientState(pendingDelete = contact)
    }

    fun onDeleteDismissed() {
        transientState.update { it.copy(pendingDelete = null) }
    }

    fun onDeleteConfirmed() {
        val contact = transientState.value.pendingDelete ?: return
        transientState.value = TransientState() // Close the dialog immediately.
        viewModelScope.launch {
            val result = deleteContact(contact.id)
            if (result is Resource.Error) {
                transientState.update { it.copy(errorMessage = result.message) }
            }
        }
    }

    /** Called once the error has been shown, so it is not shown again. */
    fun onErrorShown() {
        transientState.update { it.copy(errorMessage = null) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}