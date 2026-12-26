package com.sentinel.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room representation of a person to notify in an emergency.
 *
 * An [id] of 0 means "not yet inserted"; Room generates the real value.
 * Every contact is owned by exactly one user so accounts never see each
 * other's emergency contacts.
 */
@Entity(
    tableName = "emergency_contacts",
    indices = [Index(value = ["user_id"])]
)
data class EmergencyContactEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "user_id", defaultValue = "0")
    val userId: Long,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "phone_number")
    val phoneNumber: String,

    @ColumnInfo(name = "relationship")
    val relationship: String
)