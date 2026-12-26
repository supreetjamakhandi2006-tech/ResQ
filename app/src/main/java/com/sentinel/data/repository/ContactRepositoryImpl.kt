package com.sentinel.data.repository

import android.database.sqlite.SQLiteException
import com.sentinel.core.Resource
import com.sentinel.data.datastore.SessionManager
import com.sentinel.data.local.dao.EmergencyContactDao
import com.sentinel.data.mapper.toDomain
import com.sentinel.data.mapper.toEntity
import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.repository.ContactRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Phase 1 [ContactRepository] backed entirely by Room.
 *
 * Every read and write is scoped to the signed-in user so contacts are never
 * shared between accounts. Room's suspend DAO functions and Flow queries
 * already run off the main thread, so no explicit dispatcher switching is
 * needed here.
 */
@Singleton
class ContactRepositoryImpl @Inject constructor(
    private val contactDao: EmergencyContactDao,
    private val sessionManager: SessionManager
) : ContactRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeContacts(): Flow<List<EmergencyContact>> =
        sessionManager.loggedInUserId.flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                contactDao.observeAll(userId).map { entities -> entities.toDomain() }
            }
        }

    override suspend fun getContactById(id: Long): EmergencyContact? {
        val userId = currentUserId() ?: return null
        return contactDao.getById(userId, id)?.toDomain()
    }

    override suspend fun addContact(contact: EmergencyContact): Resource<Long> {
        val userId = currentUserId() ?: return Resource.Error(MESSAGE_NOT_LOGGED_IN)
        return try {
            // id 0 tells Room to generate a new primary key.
            Resource.Success(contactDao.insert(contact.copy(id = 0L).toEntity(userId)))
        } catch (e: SQLiteException) {
            Resource.Error(MESSAGE_SAVE_FAILED)
        }
    }

    override suspend fun updateContact(contact: EmergencyContact): Resource<Unit> {
        val userId = currentUserId() ?: return Resource.Error(MESSAGE_NOT_LOGGED_IN)
        return try {
            val rows = contactDao.updateForUser(
                userId = userId,
                id = contact.id,
                name = contact.name,
                phoneNumber = contact.phoneNumber,
                relationship = contact.relationship
            )
            if (rows > 0) Resource.Success(Unit) else Resource.Error(MESSAGE_NOT_FOUND)
        } catch (e: SQLiteException) {
            Resource.Error(MESSAGE_SAVE_FAILED)
        }
    }

    override suspend fun deleteContact(contactId: Long): Resource<Unit> {
        val userId = currentUserId() ?: return Resource.Error(MESSAGE_NOT_LOGGED_IN)
        return try {
            if (contactDao.deleteById(userId, contactId) > 0) {
                Resource.Success(Unit)
            } else {
                Resource.Error(MESSAGE_NOT_FOUND)
            }
        } catch (e: SQLiteException) {
            Resource.Error(MESSAGE_DELETE_FAILED)
        }
    }

    /** Reads the current session once for a single repository operation. */
    private suspend fun currentUserId(): Long? = sessionManager.loggedInUserId.first()

    private companion object {
        const val MESSAGE_SAVE_FAILED = "Could not save the contact. Please try again."
        const val MESSAGE_DELETE_FAILED = "Could not delete the contact. Please try again."
        const val MESSAGE_NOT_FOUND = "This contact no longer exists."
        const val MESSAGE_NOT_LOGGED_IN = "Please sign in again to manage contacts."
    }
}