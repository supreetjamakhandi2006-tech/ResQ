package com.sentinel.domain.usecase.contacts

import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.repository.ContactRepository
import javax.inject.Inject

/**
 * GetContactByIdUseCase
 *
 * Loads one emergency contact, used to pre-fill the edit form. Returns null
 * for a non-persisted id (<= 0) or a contact that no longer exists, so
 * callers handle "not found" without catching exceptions.
 */
class GetContactByIdUseCase @Inject constructor(
    private val contactRepository: ContactRepository
) {
    suspend operator fun invoke(contactId: Long): EmergencyContact? =
        if (contactId <= 0L) null else contactRepository.getContactById(contactId)
}