package com.sentinel.domain.repository

import com.sentinel.core.Resource
import com.sentinel.domain.model.AlertStatus
import com.sentinel.domain.model.EmergencyAlert
import kotlinx.coroutines.flow.Flow

/**
 * EmergencyAlertRepository
 *
 * Persists the incident history for the signed-in user. The SMS delivery
 * itself is handled by the alert-dispatch use case, not by this repository.
 */
interface EmergencyAlertRepository {

    /** Emits the signed-in user's alerts, newest first. */
    fun observeAlerts(): Flow<List<EmergencyAlert>>

    /** Creates a PENDING alert when the confirmation countdown begins. */
    suspend fun createPendingAlert(
        note: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
    ): Resource<Long>

    /** Updates an alert's outcome and note. */
    suspend fun updateStatus(
        alertId: Long,
        status: AlertStatus,
        note: String? = null
    ): Resource<Unit>

    /** Permanently removes the signed-in user's incident history. */
    suspend fun clearHistory(): Resource<Unit>
}
