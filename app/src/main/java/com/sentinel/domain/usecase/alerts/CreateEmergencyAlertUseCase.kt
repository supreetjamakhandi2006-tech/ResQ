package com.sentinel.domain.usecase.alerts

import com.sentinel.core.Resource
import com.sentinel.domain.repository.EmergencyAlertRepository
import javax.inject.Inject

/** Creates the PENDING incident record when a confirmation countdown begins. */
class CreateEmergencyAlertUseCase @Inject constructor(
    private val alertRepository: EmergencyAlertRepository
) {
    suspend operator fun invoke(
        latitude: Double? = null,
        longitude: Double? = null,
    ): Resource<Long> =
        alertRepository.createPendingAlert(
            note = "Crash confirmation countdown started; awaiting user response.",
            latitude = latitude,
            longitude = longitude,
        )
}
