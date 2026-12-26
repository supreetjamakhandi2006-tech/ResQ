package com.sentinel.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Response of a successful login or registration. */
@Serializable
data class AuthResponseDto(
    @SerialName("access_token") val accessToken: String,
    val user: UserDto
)