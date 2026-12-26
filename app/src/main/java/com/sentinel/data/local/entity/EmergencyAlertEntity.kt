package com.sentinel.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room representation of an emergency alert.
 *
 * Created when the crash-confirmation countdown starts and updated with the
 * final outcome after cancellation or expiry.
 *
 * @property userId    Owner of the alert, used to isolate incident history.
 * @property timestamp Creation time in epoch milliseconds.
 * @property status    Name of the domain `AlertStatus` enum
 *                     (PENDING / SENT / CANCELLED / FAILED), stored as text.
 * @property latitude  Optional location at the time of the alert.
 * @property longitude Optional location at the time of the alert.
 * @property note      Optional free-form note.
 */
@Entity(
    tableName = "emergency_alerts",
    indices = [Index(value = ["user_id"])]
)
data class EmergencyAlertEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "user_id", defaultValue = "0")
    val userId: Long,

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