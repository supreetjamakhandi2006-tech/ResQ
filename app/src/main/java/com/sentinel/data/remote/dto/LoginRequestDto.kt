package com.sentinel.data.remote.dto

import kotlinx.serialization.Serializable

/** Request body for the login endpoint. */
@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String
)