package com.sentinel.domain.repository

import kotlinx.coroutines.flow.Flow

interface AutoCallSettingsRepository {
    fun observeAutoCallStatus(): Flow<Boolean>
    suspend fun setAutoCallStatus(enabled: Boolean)
}
