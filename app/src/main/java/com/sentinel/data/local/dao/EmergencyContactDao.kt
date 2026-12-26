package com.sentinel.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sentinel.data.local.entity.EmergencyContactEntity
import kotlinx.coroutines.flow.Flow

/** Data access for [EmergencyContactEntity]. */
@Dao
interface EmergencyContactDao {

    /** Emits one user's contacts sorted alphabetically (case-insensitive). */
    @Query(
        """
        SELECT * FROM emergency_contacts
        WHERE user_id = :userId
        ORDER BY name COLLATE NOCASE ASC
        """
    )
    fun observeAll(userId: Long): Flow<List<EmergencyContactEntity>>

    @Query(
        """
        SELECT * FROM emergency_contacts
        WHERE user_id = :userId AND id = :id
        LIMIT 1
        """
    )
    suspend fun getById(userId: Long, id: Long): EmergencyContactEntity?

    /** Inserts a contact and returns its generated row id. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(contact: EmergencyContactEntity): Long

    /** Updates one user's contact. Returns rows affected. */
    @Query(
        """
        UPDATE emergency_contacts
        SET name = :name,
            phone_number = :phoneNumber,
            relationship = :relationship
        WHERE user_id = :userId AND id = :id
        """
    )
    suspend fun updateForUser(
        userId: Long,
        id: Long,
        name: String,
        phoneNumber: String,
        relationship: String
    ): Int

    /** Deletes one user's contact. Returns rows affected. */
    @Query("DELETE FROM emergency_contacts WHERE user_id = :userId AND id = :id")
    suspend fun deleteById(userId: Long, id: Long): Int
}