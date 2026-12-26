package com.sentinel.domain.usecase.contacts

import com.sentinel.core.Resource
import com.sentinel.core.Validators
import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.repository.ContactRepository
import javax.inject.Inject

/**
 * AddContactUseCase
 *
 * Validates and persists a new emergency contact. Business rule: a contact
 * must have a non-blank name, a plausible phone number, and a non-blank
 * relationship - enforced here so these rules hold regardless of which UI
 * (current Compose screen, or a future import-from-device-contacts feature)
 * triggers contact creation.
 */
class AddContactUseCase @Inject constructor(
    private val contactRepository: ContactRepository
) {
    suspend operator fun invoke(
        name: String,
        phoneNumber: String,
        relationship: String
    ): Resource<Long> {
        if (name.isBlank()) {
            return Resource.Error("Contact name cannot be empty.")
        }
        if (!Validators.isValidPhoneNumber(phoneNumber)) {
            return Resource.Error("Please enter a valid phone number.")
        }
        if (!Validators.isValidRelationship(relationship)) {
            return Resource.Error("Please enter a relationship (e.g., Parent, Friend).")
        }

        return contactRepository.addContact(
            EmergencyContact(
                name = name.trim(),
                phoneNumber = phoneNumber.trim(),
                relationship = relationship.trim()
            )
        )
    }
}