package com.sentinel.domain.usecase.alerts

import com.sentinel.core.Resource
import com.sentinel.domain.model.AlertStatus
import com.sentinel.domain.repository.EmergencyAlertRepository
import javax.inject.Inject

/** Marks an incident as cancelled after the user confirms they are OK. */
class CancelEmergencyAlertUseCase @Inject constructor(
    private val alertRepository: EmergencyAlertRepository
) {
    suspend operator fun invoke(alertId: Long): Resource<Unit> =
        alertRepository.updateStatus(
            alertId = alertId,
            status = AlertStatus.CANCELLED,
            note = "Cancelled by the user."
        )
}
