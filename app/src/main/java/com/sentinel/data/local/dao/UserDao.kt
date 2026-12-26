package com.sentinel.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sentinel.data.local.entity.UserEntity
import kotlinx.coroutines.flow.Flow

/** Data access for [UserEntity]. */
@Dao
interface UserDao {

    /**
     * Inserts a new user and returns its generated row id.
     *
     * Throws `SQLiteConstraintException` if the email already exists, because
     * of the unique index. Repositories should check [findByEmail] first and
     * treat the exception as a race-condition fallback.
     */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(user: UserEntity): Long

    /** Returns the user with the given (normalized) email, or null. */
    @Query("SELECT * FROM users WHERE email = :email LIMIT 1")
    suspend fun findByEmail(email: String): UserEntity?

    /** Emits the user with the given id, and re-emits on every change. */
    @Query("SELECT * FROM users WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<UserEntity?>
}