package com.sentinel.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * Persists the user's Protection Mode preference (ON / OFF).
 *
 * This records the user's INTENT only. Starting and stopping the actual
 * foreground service is the presentation layer's job, because the domain and
 * data layers must not depend on Android components.
 */
@Singleton
class ProtectionStateStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    /** Emits whether Protection Mode is enabled. Defaults to false. */
    val isProtectionEnabled: Flow<Boolean> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { preferences -> preferences[KEY_PROTECTION_ENABLED] ?: false }
        .distinctUntilChanged()

    suspend fun setProtectionEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[KEY_PROTECTION_ENABLED] = enabled }
    }

    private companion object {
        val KEY_PROTECTION_ENABLED = booleanPreferencesKey("protection_enabled")
    }
}