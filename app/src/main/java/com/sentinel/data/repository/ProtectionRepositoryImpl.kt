package com.sentinel.data.repository

import com.sentinel.data.datastore.ProtectionStateStore
import com.sentinel.domain.repository.ProtectionRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/**
 * Persists the Protection Mode ON/OFF preference in DataStore.
 *
 * Deliberately does NOT start or stop the foreground service: that needs an
 * Android Context, which the data layer keeps out of its contract. The
 * presentation layer pairs this repository with the actual service calls.
 */
@Singleton
class ProtectionRepositoryImpl @Inject constructor(
    private val protectionStateStore: ProtectionStateStore
) : ProtectionRepository {

    override fun observeProtectionStatus(): Flow<Boolean> =
        protectionStateStore.isProtectionEnabled

    override suspend fun setProtectionStatus(isActive: Boolean) {
        protectionStateStore.setProtectionEnabled(isActive)
    }
}