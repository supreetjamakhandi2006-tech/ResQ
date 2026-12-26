package com.sentinel.domain.usecase.auth

import com.sentinel.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * LogoutUseCase
 *
 * Clears session-scoped state (see AuthRepository.logout contract).
 * Does not delete any locally persisted user data, matching the product
 * requirement that logging out must be non-destructive.
 */
class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke() {
        authRepository.logout()
    }
}