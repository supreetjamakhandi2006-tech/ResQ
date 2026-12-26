package com.sentinel.data.repository

import com.sentinel.BuildConfig
import com.sentinel.core.Resource
import com.sentinel.data.mapper.toDto
import com.sentinel.data.remote.ApiConstants
import com.sentinel.data.remote.api.SentinelApiService
import com.sentinel.domain.model.EmergencyAlert
import com.sentinel.domain.repository.AlertSyncRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import retrofit2.HttpException

/**
 * Best-effort backend upload for finished incidents.
 *
 * Local Room history is the source of truth. A sync failure is reported to
 * the caller but never blocks the SMS workflow or changes the visible result.
 */
@Singleton
class AlertSyncRepositoryImpl @Inject constructor(
    private val api: SentinelApiService,
) : AlertSyncRepository {

    override suspend fun syncAlert(alert: EmergencyAlert): Resource<Unit> {
        if (BuildConfig.API_BASE_URL == ApiConstants.BASE_URL) {
            return Resource.Error(MESSAGE_NOT_CONFIGURED)
        }
        return try {
            api.sendAlert(alert.toDto())
            Resource.Success(Unit)
        } catch (_: IOException) {
            Resource.Error(MESSAGE_NETWORK)
        } catch (e: HttpException) {
            Resource.Error("Backend rejected the incident (${e.code()}).")
        } catch (_: Exception) {
            Resource.Error(MESSAGE_FAILED)
        }
    }

    private companion object {
        const val MESSAGE_NOT_CONFIGURED = "Backend URL is not configured."
        const val MESSAGE_NETWORK = "Could not reach the backend."
        const val MESSAGE_FAILED = "Incident sync failed."
    }
}
