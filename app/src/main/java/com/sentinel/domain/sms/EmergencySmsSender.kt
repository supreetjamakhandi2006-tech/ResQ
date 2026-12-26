package com.sentinel.domain.sms

import com.sentinel.core.Resource

/** Sends one emergency message to one contact phone number. */
interface EmergencySmsSender {
    suspend fun send(phoneNumber: String, message: String): Resource<Unit>
}
