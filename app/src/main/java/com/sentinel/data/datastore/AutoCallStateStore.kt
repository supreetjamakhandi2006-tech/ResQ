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

@Singleton
class AutoCallStateStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    val isAutoCallEnabled: Flow<Boolean> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { preferences -> preferences[KEY_AUTO_CALL_ENABLED] ?: false }
        .distinctUntilChanged()

    suspend fun setAutoCallEnabled(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[KEY_AUTO_CALL_ENABLED] = enabled }
    }

    private companion object {
        val KEY_AUTO_CALL_ENABLED = booleanPreferencesKey("auto_call_enabled")
    }
}
