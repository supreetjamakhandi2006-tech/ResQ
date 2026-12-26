package com.sentinel.domain.call

import com.sentinel.core.Resource

interface EmergencyCallSender {
    suspend fun call(phoneNumber: String): Resource<Unit>
}
