package com.sentinel.data.repository

import com.sentinel.data.datastore.AutoCallStateStore
import com.sentinel.domain.repository.AutoCallSettingsRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class AutoCallSettingsRepositoryImpl @Inject constructor(
    private val autoCallStateStore: AutoCallStateStore
) : AutoCallSettingsRepository {

    override fun observeAutoCallStatus(): Flow<Boolean> =
        autoCallStateStore.isAutoCallEnabled

    override suspend fun setAutoCallStatus(enabled: Boolean) {
        autoCallStateStore.setAutoCallEnabled(enabled)
    }
}
