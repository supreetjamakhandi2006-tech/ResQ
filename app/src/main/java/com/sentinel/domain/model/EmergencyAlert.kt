package com.sentinel.domain.model

/**
 * AlertStatus
 *
 * Lifecycle states of an emergency alert. A PENDING alert is created when
 * the confirmation countdown starts, then becomes SENT, CANCELLED, or
 * FAILED depending on what happens before the countdown ends.
 */
enum class AlertStatus {
    PENDING,
    SENT,
    CANCELLED,
    FAILED
}

/**
 * EmergencyAlert
 *
 * A single emergency event raised after crash detection. The record is
 * created when the confirmation countdown starts and is updated with the
 * outcome once the countdown is cancelled or expires.
 */
data class EmergencyAlert(
    val id: Long = 0L,
    val timestamp: Long,
    val status: AlertStatus,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val note: String? = null
)