package com.sentinel.presentation.contacts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sentinel.core.Resource
import com.sentinel.core.Validators
import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.usecase.contacts.AddContactUseCase
import com.sentinel.domain.usecase.contacts.GetContactByIdUseCase
import com.sentinel.domain.usecase.contacts.UpdateContactUseCase
import com.sentinel.navigation.Screen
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
 * Drives the add/edit form. The mode comes from the optional contactId
 * navigation argument: a real id (> 0) means edit, anything else means add.
 */
@HiltViewModel
class ContactFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getContactById: GetContactByIdUseCase,
    private val addContact: AddContactUseCase,
    private val updateContact: UpdateContactUseCase
) : ViewModel() {

    private val contactId: Long = savedStateHandle[Screen.ARG_CONTACT_ID] ?: NEW_CONTACT_ID
    private val isEditMode = contactId > 0L

    private val _uiState = MutableStateFlow(
        ContactFormUiState(isEditMode = isEditMode, isLoading = isEditMode)
    )
    val uiState: StateFlow<ContactFormUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<ContactFormEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    init {
        if (isEditMode) loadContact()
    }

    fun onNameChange(value: String) = _uiState.update {
        it.copy(name = value, nameError = null, formError = null)
    }

    fun onPhoneChange(value: String) = _uiState.update {
        it.copy(phoneNumber = value, phoneError = null, formError = null)
    }

    fun onRelationshipChange(value: String) = _uiState.update {
        it.copy(relationship = value, relationshipError = null, formError = null)
    }

    fun onSaveClick() {
        val current = _uiState.value
        if (current.isSaving || current.isLoading) return

        val nameError = if (current.name.isBlank()) NAME_ERROR else null
        val phoneError = if (Validators.isValidPhoneNumber(current.phoneNumber)) null else PHONE_ERROR
        val relationshipError =
            if (Validators.isValidRelationship(current.relationship)) null else RELATIONSHIP_ERROR

        if (nameError != null || phoneError != null || relationshipError != null) {
            _uiState.update {
                it.copy(nameError = nameError, phoneError = phoneError, relationshipError = relationshipError)
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, formError = null) }
        viewModelScope.launch {
            val result = persist(current)
            _uiState.update { it.copy(isSaving = false) }
            when (result) {
                is Resource.Success -> eventChannel.send(ContactFormEvent.Saved)
                is Resource.Error -> _uiState.update { it.copy(formError = result.message) }
                else -> Unit
            }
        }
    }

    /** The use cases re-validate and trim, so business rules hold for any caller. */
    private suspend fun persist(form: ContactFormUiState): Resource<*> =
        if (isEditMode) {
            updateContact(EmergencyContact(contactId, form.name, form.phoneNumber, form.relationship))
        } else {
            addContact(form.name, form.phoneNumber, form.relationship)
        }

    private fun loadContact() {
        viewModelScope.launch {
            val contact = getContactById(contactId)
            _uiState.update {
                if (contact == null) {
                    it.copy(isLoading = false, loadErrorMessage = "This contact no longer exists.")
                } else {
                    it.copy(
                        isLoading = false,
                        name = contact.name,
                        phoneNumber = contact.phoneNumber,
                        relationship = contact.relationship
                    )
                }
            }
        }
    }

    private companion object {
        const val NEW_CONTACT_ID = -1L
        const val NAME_ERROR = "Please enter a name."
        const val PHONE_ERROR = "Please enter a valid phone number (7-15 digits)."
        const val RELATIONSHIP_ERROR = "Please enter a relationship (e.g., Parent, Friend)."
    }
}