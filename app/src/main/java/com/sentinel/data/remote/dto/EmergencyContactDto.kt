package com.sentinel.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** An emergency contact as sent to / received from the backend. */
@Serializable
data class EmergencyContactDto(
    val id: Long? = null,
    val name: String,
    @SerialName("phone_number") val phoneNumber: String,
    val relationship: String
)