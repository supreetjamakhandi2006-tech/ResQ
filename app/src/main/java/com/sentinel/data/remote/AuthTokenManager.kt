package com.sentinel.data.remote

import com.sentinel.data.datastore.SessionManager
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Keeps the backend access token available to OkHttp without blocking its
 * interceptor thread. The durable copy lives in DataStore; [currentToken]
 * reads an in-memory cache that is refreshed at app start and on token change.
 */
@Singleton
class AuthTokenManager @Inject constructor(
    private val sessionManager: SessionManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedToken: String? = null

    fun currentToken(): String? = cachedToken

    fun initialize() {
        scope.launch {
            cachedToken = sessionManager.accessToken.first()
        }
    }

    suspend fun save(token: String) {
        cachedToken = token
        sessionManager.saveAccessToken(token)
    }

    suspend fun clear() {
        cachedToken = null
        sessionManager.clearAccessToken()
    }
}
