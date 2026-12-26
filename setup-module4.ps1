# =====================================================================
# Sentinel - Module 4: data/local (Room) + data/mapper
# =====================================================================
$ErrorActionPreference = 'Stop'

$root = if ($PSScriptRoot) { $PSScriptRoot } else { (Get-Location).Path }
$base = Join-Path $root 'app\src\main\java\com\sentinel'
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

function Write-SourceFile {
    param([string]$RelativePath, [string]$Content)
    $fullPath = Join-Path $base $RelativePath
    $dir = Split-Path $fullPath -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    $normalized = $Content -replace "`r`n", "`n"
    [System.IO.File]::WriteAllText($fullPath, $normalized, $utf8NoBom)
    Write-Host "  wrote $RelativePath"
}

Write-Host "Creating Module 4 files..." -ForegroundColor Cyan

# ---------------------------------------------------------------- ENTITIES

Write-SourceFile 'data\local\entity\UserEntity.kt' @'
package com.sentinel.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room representation of a registered user.
 *
 * Credentials are stored as two separate columns:
 *  - [passwordHash]: Base64-encoded PBKDF2WithHmacSHA256 derived key.
 *  - [passwordSalt]: Base64-encoded 16-byte random salt, unique per user.
 *
 * The plain-text password is never persisted. This entity must never leak
 * into the domain or presentation layers; use `UserEntity.toDomain()`.
 *
 * [email] carries a unique index so the database itself guarantees that two
 * accounts can never share an address. Callers are expected to store emails
 * in normalized (trimmed, lower-case) form.
 */
@Entity(
    tableName = "users",
    indices = [Index(value = ["email"], unique = true)]
)
data class UserEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "full_name")
    val fullName: String,

    @ColumnInfo(name = "email")
    val email: String,

    @ColumnInfo(name = "phone_number")
    val phoneNumber: String,

    @ColumnInfo(name = "password_hash")
    val passwordHash: String,

    @ColumnInfo(name = "password_salt")
    val passwordSalt: String
)
'@

Write-SourceFile 'data\local\entity\EmergencyContactEntity.kt' @'
package com.sentinel.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room representation of a person to notify in an emergency.
 *
 * An [id] of 0 means "not yet inserted"; Room generates the real value.
 */
@Entity(tableName = "emergency_contacts")
data class EmergencyContactEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "phone_number")
    val phoneNumber: String,

    @ColumnInfo(name = "relationship")
    val relationship: String
)
'@

Write-SourceFile 'data\local\entity\EmergencyAlertEntity.kt' @'
package com.sentinel.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room representation of an emergency alert.
 *
 * Phase 1 only defines the schema; nothing creates alerts yet. Defining it
 * now avoids a database migration when alert generation is introduced.
 *
 * @property timestamp Creation time in epoch milliseconds.
 * @property status    Name of the domain `AlertStatus` enum
 *                     (PENDING / SENT / CANCELLED), stored as plain text.
 * @property latitude  Optional location at the time of the alert.
 * @property longitude Optional location at the time of the alert.
 * @property note      Optional free-form note.
 */
@Entity(tableName = "emergency_alerts")
data class EmergencyAlertEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "timestamp")
    val timestamp: Long,

    @ColumnInfo(name = "status")
    val status: String,

    @ColumnInfo(name = "latitude")
    val latitude: Double? = null,

    @ColumnInfo(name = "longitude")
    val longitude: Double? = null,

    @ColumnInfo(name = "note")
    val note: String? = null
)
'@

# -------------------------------------------------------------------- DAOS

Write-SourceFile 'data\local\dao\UserDao.kt' @'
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
'@

Write-SourceFile 'data\local\dao\EmergencyContactDao.kt' @'
package com.sentinel.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.sentinel.data.local.entity.EmergencyContactEntity
import kotlinx.coroutines.flow.Flow

/** Data access for [EmergencyContactEntity]. */
@Dao
interface EmergencyContactDao {

    /** Emits all contacts sorted alphabetically (case-insensitive). */
    @Query("SELECT * FROM emergency_contacts ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<EmergencyContactEntity>>

    @Query("SELECT * FROM emergency_contacts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): EmergencyContactEntity?

    /** Inserts a contact and returns its generated row id. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(contact: EmergencyContactEntity): Long

    /** Updates a contact matched by primary key. Returns rows affected. */
    @Update
    suspend fun update(contact: EmergencyContactEntity): Int

    /** Deletes a contact by id. Returns rows affected. */
    @Query("DELETE FROM emergency_contacts WHERE id = :id")
    suspend fun deleteById(id: Long): Int
}
'@

Write-SourceFile 'data\local\dao\EmergencyAlertDao.kt' @'
package com.sentinel.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.sentinel.data.local.entity.EmergencyAlertEntity
import kotlinx.coroutines.flow.Flow

/**
 * Data access for [EmergencyAlertEntity].
 *
 * Not yet consumed by any repository in Phase 1; it exists so the schema
 * and access layer are ready when alert generation is implemented.
 */
@Dao
interface EmergencyAlertDao {

    /** Emits all alerts, newest first. */
    @Query("SELECT * FROM emergency_alerts ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<EmergencyAlertEntity>>

    @Query("SELECT * FROM emergency_alerts WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): EmergencyAlertEntity?

    /** Inserts an alert and returns its generated row id. */
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(alert: EmergencyAlertEntity): Long

    /** Updates only the status column. Returns rows affected. */
    @Query("UPDATE emergency_alerts SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String): Int
}
'@

# ---------------------------------------------------------------- DATABASE

Write-SourceFile 'data\local\database\SentinelDatabase.kt' @'
package com.sentinel.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.sentinel.data.local.dao.EmergencyAlertDao
import com.sentinel.data.local.dao.EmergencyContactDao
import com.sentinel.data.local.dao.UserDao
import com.sentinel.data.local.entity.EmergencyAlertEntity
import com.sentinel.data.local.entity.EmergencyContactEntity
import com.sentinel.data.local.entity.UserEntity

/**
 * Single Room database for Sentinel.
 *
 * The instance is created and scoped as a singleton by Hilt (see the `di`
 * package); never construct it manually.
 *
 * Schema versioning:
 *  - Any change to an entity requires bumping [version] and supplying a
 *    `Migration`. Do NOT use destructive migration: users' contacts and
 *    accounts must survive app updates.
 *  - `exportSchema` is false for Phase 1. Enable it (with the
 *    `room.schemaLocation` KSP argument) before the first schema change.
 */
@Database(
    entities = [
        UserEntity::class,
        EmergencyContactEntity::class,
        EmergencyAlertEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SentinelDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao

    abstract fun emergencyContactDao(): EmergencyContactDao

    abstract fun emergencyAlertDao(): EmergencyAlertDao

    companion object {
        const val DATABASE_NAME = "sentinel.db"
    }
}
'@

# ----------------------------------------------------------------- MAPPERS

Write-SourceFile 'data\mapper\UserMapper.kt' @'
package com.sentinel.data.mapper

import com.sentinel.data.local.entity.UserEntity
import com.sentinel.domain.model.User

/**
 * Maps a persisted user to the domain model.
 *
 * Intentionally one-directional: the password hash and salt are dropped here
 * so credentials can never reach the domain or UI layers. Creating a
 * [UserEntity] is the responsibility of the repository, because it requires
 * hashing the password.
 */
fun UserEntity.toDomain(): User = User(
    id = id,
    fullName = fullName,
    email = email,
    phoneNumber = phoneNumber
)
'@

Write-SourceFile 'data\mapper\EmergencyContactMapper.kt' @'
package com.sentinel.data.mapper

import com.sentinel.data.local.entity.EmergencyContactEntity
import com.sentinel.domain.model.EmergencyContact

fun EmergencyContactEntity.toDomain(): EmergencyContact = EmergencyContact(
    id = id,
    name = name,
    phoneNumber = phoneNumber,
    relationship = relationship
)

fun EmergencyContact.toEntity(): EmergencyContactEntity = EmergencyContactEntity(
    id = id,
    name = name,
    phoneNumber = phoneNumber,
    relationship = relationship
)

fun List<EmergencyContactEntity>.toDomain(): List<EmergencyContact> = map { it.toDomain() }
'@

Write-SourceFile 'data\mapper\EmergencyAlertMapper.kt' @'
package com.sentinel.data.mapper

import com.sentinel.data.local.entity.EmergencyAlertEntity
import com.sentinel.domain.model.AlertStatus
import com.sentinel.domain.model.EmergencyAlert

/**
 * Converts the stored status text back to [AlertStatus].
 *
 * Falls back to [AlertStatus.PENDING] for unrecognised values (for example
 * data written by a newer app version after a downgrade) so a bad row can
 * never crash the app.
 */
private fun String.toAlertStatus(): AlertStatus =
    AlertStatus.entries.firstOrNull { it.name == this } ?: AlertStatus.PENDING

fun EmergencyAlertEntity.toDomain(): EmergencyAlert = EmergencyAlert(
    id = id,
    timestamp = timestamp,
    status = status.toAlertStatus(),
    latitude = latitude,
    longitude = longitude,
    note = note
)

fun EmergencyAlert.toEntity(): EmergencyAlertEntity = EmergencyAlertEntity(
    id = id,
    timestamp = timestamp,
    status = status.name,
    latitude = latitude,
    longitude = longitude,
    note = note
)

fun List<EmergencyAlertEntity>.toDomain(): List<EmergencyAlert> = map { it.toDomain() }
'@

Write-Host ""
Write-Host "Module 4 complete. 10 files written." -ForegroundColor Green