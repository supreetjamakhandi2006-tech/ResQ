package com.sentinel.domain.usecase.contacts

import com.sentinel.core.Resource
import com.sentinel.domain.repository.ContactRepository
import javax.inject.Inject

/**
 * DeleteContactUseCase
 *
 * Permanently removes an emergency contact. No confirmation logic lives
 * here - the presentation layer (Compose UI) is responsible for prompting
 * the user with a confirmation dialog before invoking this use case.
 */
class DeleteContactUseCase @Inject constructor(
    private val contactRepository: ContactRepository
) {
    suspend operator fun invoke(contactId: Long): Resource<Unit> {
        if (contactId <= 0L) {
            return Resource.Error("Invalid contact reference.")
        }
        return contactRepository.deleteContact(contactId)
    }
}