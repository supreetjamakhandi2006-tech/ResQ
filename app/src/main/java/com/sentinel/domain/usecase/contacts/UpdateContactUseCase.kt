package com.sentinel.domain.usecase.contacts

import com.sentinel.core.Resource
import com.sentinel.core.Validators
import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.repository.ContactRepository
import javax.inject.Inject

/**
 * UpdateContactUseCase
 *
 * Validates and persists changes to an existing emergency contact. Requires
 * a valid (non-zero) EmergencyContact.id since this operates on a contact
 * that already exists in Room.
 */
class UpdateContactUseCase @Inject constructor(
    private val contactRepository: ContactRepository
) {
    suspend operator fun invoke(contact: EmergencyContact): Resource<Unit> {
        if (contact.id <= 0L) {
            return Resource.Error("Invalid contact reference.")
        }
        if (contact.name.isBlank()) {
            return Resource.Error("Contact name cannot be empty.")
        }
        if (!Validators.isValidPhoneNumber(contact.phoneNumber)) {
            return Resource.Error("Please enter a valid phone number.")
        }
        if (!Validators.isValidRelationship(contact.relationship)) {
            return Resource.Error("Please enter a relationship (e.g., Parent, Friend).")
        }

        return contactRepository.updateContact(
            contact.copy(
                name = contact.name.trim(),
                phoneNumber = contact.phoneNumber.trim(),
                relationship = contact.relationship.trim()
            )
        )
    }
}