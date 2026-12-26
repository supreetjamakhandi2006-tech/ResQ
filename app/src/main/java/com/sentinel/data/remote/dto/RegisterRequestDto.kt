package com.sentinel.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request body for the registration endpoint.
 *
 * With a real backend the plain password travels over HTTPS and is hashed
 * server-side; local PBKDF2 hashing applies only to the Room-backed Phase 1
 * implementation.
 */
@Serializable
data class RegisterRequestDto(
    @SerialName("full_name") val fullName: String,
    val email: String,
    @SerialName("phone_number") val phoneNumber: String,
    val password: String
)