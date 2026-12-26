package com.sentinel.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * ProtectionRepository
 *
 * Abstraction over the PERSISTED on/off state of Sentinel's Protection Mode.
 *
 * IMPORTANT SCOPE NOTE: This repository is only responsible for remembering
 * whether protection mode SHOULD be active (so the Home screen toggle
 * reflects the correct state after a process restart). It intentionally does
 * NOT start or stop the actual ProtectionService - that requires an Android
 * Context, which is deliberately kept out of the domain layer. The Home
 * screen's ViewModel is responsible for both calling this repository (via
 * ToggleProtectionModeUseCase) AND issuing the actual startService/stopService
 * call.
 */
interface ProtectionRepository {

    /** Emits the current persisted protection mode state. */
    fun observeProtectionStatus(): Flow<Boolean>

    /** Persists the new protection mode state. */
    suspend fun setProtectionStatus(isActive: Boolean)
}