package com.sentinel.domain.usecase.auth

import com.sentinel.core.Constants
import com.sentinel.core.Resource
import com.sentinel.core.Validators
import com.sentinel.domain.model.User
import com.sentinel.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * RegisterUseCase
 *
 * Encapsulates the business rule of account registration: authoritative
 * input validation happens here (not just in the ViewModel) so that these
 * rules are enforced identically regardless of which presentation surface
 * calls them in the future (e.g., a future admin console or public API).
 *
 * Invoked like a function thanks to Kotlin's operator fun invoke, e.g.:
 *   registerUseCase(fullName, email, phone, password, confirmPassword)
 */
class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        fullName: String,
        email: String,
        phoneNumber: String,
        password: String,
        confirmPassword: String
    ): Resource<User> {
        if (!Validators.isValidFullName(fullName)) {
            return Resource.Error("Please enter a valid full name.")
        }
        if (!Validators.isValidEmail(email)) {
            return Resource.Error("Please enter a valid email address.")
        }
        if (!Validators.isValidPhoneNumber(phoneNumber)) {
            return Resource.Error("Please enter a valid phone number.")
        }
        if (!Validators.isValidPassword(password)) {
            return Resource.Error(
                "Password must be at least ${Constants.MIN_PASSWORD_LENGTH} " +
                    "characters and include both letters and numbers."
            )
        }
        if (!Validators.doPasswordsMatch(password, confirmPassword)) {
            return Resource.Error("Passwords do not match.")
        }

        return authRepository.register(
            fullName = fullName.trim(),
            email = email.trim().lowercase(),
            phoneNumber = phoneNumber.trim(),
            password = password
        )
    }
}