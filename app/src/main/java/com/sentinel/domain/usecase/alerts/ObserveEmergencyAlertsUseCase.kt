package com.sentinel.domain.usecase.alerts

import com.sentinel.domain.model.EmergencyAlert
import com.sentinel.domain.repository.EmergencyAlertRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/** Exposes the signed-in user's incident history, newest first. */
class ObserveEmergencyAlertsUseCase @Inject constructor(
    private val alertRepository: EmergencyAlertRepository
) {
    operator fun invoke(): Flow<List<EmergencyAlert>> = alertRepository.observeAlerts()
}
