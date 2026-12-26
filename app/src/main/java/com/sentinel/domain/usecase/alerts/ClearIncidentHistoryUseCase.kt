package com.sentinel.domain.usecase.alerts

import com.sentinel.core.Resource
import com.sentinel.domain.repository.EmergencyAlertRepository
import javax.inject.Inject

class ClearIncidentHistoryUseCase @Inject constructor(
    private val alertRepository: EmergencyAlertRepository
) {
    suspend operator fun invoke(): Resource<Unit> = alertRepository.clearHistory()
}
