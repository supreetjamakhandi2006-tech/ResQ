package com.sentinel.domain.usecase.protection

import com.sentinel.domain.repository.ProtectionRepository
import javax.inject.Inject

/**
 * ToggleProtectionModeUseCase
 *
 * Persists the user's intended Protection Mode state (ON/OFF).
 *
 * IMPORTANT: This use case ONLY updates persisted state - it deliberately
 * does NOT start or stop ProtectionService itself, since doing so requires
 * an Android Context, which must not leak into the domain layer. The Home
 * screen's ViewModel calls this use case AND separately issues the actual
 * service start/stop command.
 *
 * TODO(Phase 2): Once crash detection is implemented, consider whether
 *  enabling protection mode should also trigger any one-time sensor
 *  calibration logic here.
 */
class ToggleProtectionModeUseCase @Inject constructor(
    private val protectionRepository: ProtectionRepository
) {
    suspend operator fun invoke(isActive: Boolean) {
        protectionRepository.setProtectionStatus(isActive)
    }
}