package com.sentinel.domain.repository

import com.sentinel.core.Resource
import com.sentinel.domain.model.EmergencyContact
import kotlinx.coroutines.flow.Flow

/**
 * ContactRepository
 *
 * Abstraction over CRUD operations for a user's emergency contacts.
 *
 * PHASE 1: Backed entirely by Room (local-only storage).
 * PHASE 2 (future): Could be backed by a hybrid Room+Retrofit implementation
 * (local cache + remote sync) without requiring any change to this interface.
 */
interface ContactRepository {

    /** Emits the live list of emergency contacts, sorted for stable display. */
    fun observeContacts(): Flow<List<EmergencyContact>>

    /** Fetches a single contact by id, or null if it doesn't exist. Used by
     *  the Edit Contact screen to pre-populate its form. */
    suspend fun getContactById(id: Long): EmergencyContact?

    /** Persists a new contact. Returns the generated id wrapped in Resource. */
    suspend fun addContact(contact: EmergencyContact): Resource<Long>

    /** Updates an existing contact's fields. */
    suspend fun updateContact(contact: EmergencyContact): Resource<Unit>

    /** Permanently removes a contact by id. */
    suspend fun deleteContact(contactId: Long): Resource<Unit>
}