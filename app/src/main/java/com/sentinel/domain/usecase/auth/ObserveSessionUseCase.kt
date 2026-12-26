package com.sentinel.domain.usecase.auth

import com.sentinel.domain.model.User
import com.sentinel.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * ObserveSessionUseCase
 *
 * Exposes the currently logged-in user (or null) as a reactive stream.
 * Primary consumer: the Splash screen, which uses this to decide whether
 * to navigate to Home (session active) or Login (no session), and the
 * Settings screen, which displays the current user's profile.
 */
class ObserveSessionUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Flow<User?> = authRepository.observeLoggedInUser()
}