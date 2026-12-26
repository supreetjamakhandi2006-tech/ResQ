package com.sentinel.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Persists which user is logged in, so the session survives app restarts.
 *
 * The user id and the backend access token are stored. The user profile stays
 * in Room, which keeps a single source of truth.
 *
 * [clearSession] removes ONLY the session key. It never touches Room data
 * (accounts, contacts) or unrelated preferences.
 */
@Singleton
class SessionManager @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    /** Emits the logged-in user's id, or null when logged out. */
    val loggedInUserId: Flow<Long?> = dataStore.data
        .catch { throwable ->
            // A corrupted or unreadable file must not crash the app; treat
            // it as "no session". Anything else is a real bug: rethrow.
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { preferences -> preferences[KEY_USER_ID] }
        .distinctUntilChanged()

    suspend fun saveSession(userId: Long) {
        dataStore.edit { preferences -> preferences[KEY_USER_ID] = userId }
    }

    /** Emits the backend access token, or null when none has been saved. */
    val accessToken: Flow<String?> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { preferences -> preferences[KEY_ACCESS_TOKEN] }
        .distinctUntilChanged()

    suspend fun saveAccessToken(token: String) {
        dataStore.edit { preferences -> preferences[KEY_ACCESS_TOKEN] = token }
    }

    suspend fun clearAccessToken() {
        dataStore.edit { preferences -> preferences.remove(KEY_ACCESS_TOKEN) }
    }

    suspend fun clearSession() {
        dataStore.edit { preferences ->
            preferences.remove(KEY_USER_ID)
            preferences.remove(KEY_ACCESS_TOKEN)
        }
    }

    private companion object {
        val KEY_USER_ID = longPreferencesKey("logged_in_user_id")
        val KEY_ACCESS_TOKEN = stringPreferencesKey("backend_access_token")
    }
}