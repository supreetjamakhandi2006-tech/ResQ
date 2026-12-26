package com.sentinel.data.mapper

import com.sentinel.data.local.entity.EmergencyAlertEntity
import com.sentinel.data.remote.dto.EmergencyAlertDto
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

fun EmergencyAlert.toEntity(userId: Long): EmergencyAlertEntity = EmergencyAlertEntity(
    id = id,
    userId = userId,
    timestamp = timestamp,
    status = status.name,
    latitude = latitude,
    longitude = longitude,
    note = note
)

fun List<EmergencyAlertEntity>.toDomain(): List<EmergencyAlert> = map { it.toDomain() }

fun EmergencyAlert.toDto(): EmergencyAlertDto = EmergencyAlertDto(
    id = id.takeIf { it != 0L },
    timestamp = timestamp,
    status = status.name,
    latitude = latitude,
    longitude = longitude,
    note = note,
)