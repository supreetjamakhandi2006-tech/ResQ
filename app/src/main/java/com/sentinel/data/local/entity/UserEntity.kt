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