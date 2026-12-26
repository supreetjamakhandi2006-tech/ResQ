package com.sentinel.domain.usecase.auth

import com.sentinel.core.Resource
import com.sentinel.core.Validators
import com.sentinel.domain.model.User
import com.sentinel.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * LoginUseCase
 *
 * Encapsulates the business rule of authenticating an existing user.
 * Performs lightweight format validation before delegating to the
 * repository, which performs the actual password-hash verification.
 */
class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): Resource<User> {
        if (!Validators.isValidEmail(email)) {
            return Resource.Error("Please enter a valid email address.")
        }
        if (password.isBlank()) {
            return Resource.Error("Password cannot be empty.")
        }

        return authRepository.login(email = email.trim().lowercase(), password = password)
    }
}