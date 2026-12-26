package com.sentinel.domain.usecase.protection

import com.sentinel.domain.repository.ProtectionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * ObserveProtectionStatusUseCase
 *
 * Exposes the persisted Protection Mode on/off state so the Home screen's
 * toggle reflects the correct state even after process death/restart.
 *
 * NOTE: This reflects only the PERSISTED intent, not necessarily whether
 * ProtectionService is actually alive at this instant. Reconciling the two
 * (e.g., if the OS killed the service unexpectedly) is handled by the Home
 * ViewModel in a later module, not here.
 */
class ObserveProtectionStatusUseCase @Inject constructor(
    private val protectionRepository: ProtectionRepository
) {
    operator fun invoke(): Flow<Boolean> = protectionRepository.observeProtectionStatus()
}