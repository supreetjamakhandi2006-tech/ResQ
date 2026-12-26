package com.sentinel.domain.usecase.contacts

import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.repository.ContactRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * GetContactsUseCase
 *
 * Exposes the live list of the user's emergency contacts. Returning a Flow
 * directly (rather than wrapping in Resource) is a deliberate choice:
 * Room's Flow queries never "fail" in the traditional sense (a database
 * read error would throw, not emit an error state), and an empty list is a
 * perfectly valid, non-error UI state (handled by the Contacts screen's
 * empty-state UI).
 */
class GetContactsUseCase @Inject constructor(
    private val contactRepository: ContactRepository
) {
    operator fun invoke(): Flow<List<EmergencyContact>> = contactRepository.observeContacts()
}