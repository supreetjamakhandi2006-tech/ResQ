package com.sentinel.data.repository

import android.database.sqlite.SQLiteException
import com.sentinel.core.Resource
import com.sentinel.data.datastore.SessionManager
import com.sentinel.data.local.dao.EmergencyAlertDao
import com.sentinel.data.mapper.toDomain
import com.sentinel.data.mapper.toEntity
import com.sentinel.domain.model.AlertStatus
import com.sentinel.domain.model.EmergencyAlert
import com.sentinel.domain.repository.EmergencyAlertRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Room-backed incident history. Every read and write is scoped to the
 * signed-in user, matching the contacts repository.
 */
@Singleton
class EmergencyAlertRepositoryImpl @Inject constructor(
    private val alertDao: EmergencyAlertDao,
    private val sessionManager: SessionManager
) : EmergencyAlertRepository {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeAlerts(): Flow<List<EmergencyAlert>> =
        sessionManager.loggedInUserId.flatMapLatest { userId ->
            if (userId == null) {
                flowOf(emptyList())
            } else {
                alertDao.observeAll(userId).map { entities -> entities.toDomain() }
            }
        }

    override suspend fun createPendingAlert(
        note: String?,
        latitude: Double?,
        longitude: Double?,
    ): Resource<Long> {
        val userId = currentUserId() ?: return Resource.Error(MESSAGE_NOT_LOGGED_IN)
        return try {
            val alert = EmergencyAlert(
                timestamp = System.currentTimeMillis(),
                status = AlertStatus.PENDING,
                latitude = latitude,
                longitude = longitude,
                note = note
            )
            Resource.Success(alertDao.insert(alert.toEntity(userId)))
        } catch (e: SQLiteException) {
            Resource.Error(MESSAGE_SAVE_FAILED)
        }
    }

    override suspend fun updateStatus(
        alertId: Long,
        status: AlertStatus,
        note: String?
    ): Resource<Unit> {
        val userId = currentUserId() ?: return Resource.Error(MESSAGE_NOT_LOGGED_IN)
        return try {
            val rows = alertDao.updateStatusAndNote(
                userId = userId,
                id = alertId,
                status = status.name,
                note = note
            )
            if (rows > 0) Resource.Success(Unit) else Resource.Error(MESSAGE_NOT_FOUND)
        } catch (e: SQLiteException) {
            Resource.Error(MESSAGE_SAVE_FAILED)
        }
    }

    override suspend fun clearHistory(): Resource<Unit> {
        val userId = currentUserId() ?: return Resource.Error(MESSAGE_NOT_LOGGED_IN)
        return try {
            alertDao.deleteAllForUser(userId)
            Resource.Success(Unit)
        } catch (e: SQLiteException) {
            Resource.Error(MESSAGE_SAVE_FAILED)
        }
    }

    private suspend fun currentUserId(): Long? = sessionManager.loggedInUserId.first()

    private companion object {
        const val MESSAGE_SAVE_FAILED = "Could not update incident history."
        const val MESSAGE_NOT_FOUND = "This incident no longer exists."
        const val MESSAGE_NOT_LOGGED_IN = "Please sign in again to view incident history."
    }
}
