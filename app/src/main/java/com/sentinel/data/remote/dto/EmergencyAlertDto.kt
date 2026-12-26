package com.sentinel.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * An emergency alert as sent to the backend.
 *
 * [status] mirrors the domain `AlertStatus` names (PENDING / SENT /
 * CANCELLED) as plain text.
 */
@Serializable
data class EmergencyAlertDto(
    val id: Long? = null,
    val timestamp: Long,
    val status: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val note: String? = null
)