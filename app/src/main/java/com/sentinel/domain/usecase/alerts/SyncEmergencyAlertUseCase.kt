package com.sentinel.domain.usecase.alerts

import com.sentinel.core.Resource
import com.sentinel.domain.model.EmergencyAlert
import com.sentinel.domain.repository.AlertSyncRepository
import javax.inject.Inject

/** Uploads a completed incident to the backend without blocking local work. */
class SyncEmergencyAlertUseCase @Inject constructor(
    private val repository: AlertSyncRepository,
) {
    suspend operator fun invoke(alert: EmergencyAlert): Resource<Unit> =
        repository.syncAlert(alert)
}
