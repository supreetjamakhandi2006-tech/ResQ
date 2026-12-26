package com.sentinel.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sentinel.data.local.entity.EmergencyAlertEntity
import kotlinx.coroutines.flow.Flow

/** Data access for [EmergencyAlertEntity]. */
@Dao
interface EmergencyAlertDao {

    /** Emits one user's alerts, newest first. */
    @Query(
        """
        SELECT * FROM emergency_alerts
        WHERE user_id = :userId
        ORDER BY timestamp DESC
        """
    )
    fun observeAll(userId: Long): Flow<List<EmergencyAlertEntity>>

    @Query(
        """
        SELECT * FROM emergency_alerts
        WHERE user_id = :userId AND id = :id
        LIMIT 1
        """
    )
    suspend fun getById(userId: Long, id: Long): EmergencyAlertEntity?

    /** Inserts an alert and returns its generated row id. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(alert: EmergencyAlertEntity): Long

    /** Updates the status and note of one user's alert. Returns rows affected. */
    @Query(
        """
        UPDATE emergency_alerts
        SET status = :status,
            note = :note
        WHERE user_id = :userId AND id = :id
        """
    )
    suspend fun updateStatusAndNote(
        userId: Long,
        id: Long,
        status: String,
        note: String?
    ): Int

    @Query("DELETE FROM emergency_alerts WHERE user_id = :userId")
    suspend fun deleteAllForUser(userId: Long)
}
