package com.sentinel.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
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

/** The minimum information needed to continue a countdown after process death. */
data class PersistedCountdown(
    val startedAtMillis: Long,
    val alertId: Long? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationCapturedAtMillis: Long? = null,
    val dispatching: Boolean = false,
    val sendHelpRequested: Boolean = false,
    val cancelled: Boolean = false,
    val actionToken: String? = null,
)

enum class CountdownRecoveryAction {
    RESTORE,
    DISPATCH_NOW,
    IGNORE_INTERRUPTED_DISPATCH,
    IGNORE_CANCELLED,
}

fun PersistedCountdown.recoveryAction(): CountdownRecoveryAction = when {
    cancelled -> CountdownRecoveryAction.IGNORE_CANCELLED
    dispatching -> CountdownRecoveryAction.IGNORE_INTERRUPTED_DISPATCH
    sendHelpRequested -> CountdownRecoveryAction.DISPATCH_NOW
    else -> CountdownRecoveryAction.RESTORE
}

/**
 * Persists the active emergency confirmation countdown.
 *
 * Without this, a process kill during the 30-second safety check loses the
 * notification and the incident never reaches the emergency contacts. The
 * absolute start time is stored so the restored countdown resumes with the
 * correct remaining time instead of restarting from 30 seconds.
 */
@Singleton
class CountdownRecoveryStore @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    val state: Flow<PersistedCountdown?> = dataStore.data
        .catch { throwable ->
            if (throwable is IOException) emit(emptyPreferences()) else throw throwable
        }
        .map { preferences ->
            if (preferences[KEY_ACTIVE] != true) {
                null
            } else {
                val startedAt = preferences[KEY_STARTED_AT] ?: return@map null
                PersistedCountdown(
                    startedAtMillis = startedAt,
                    alertId = preferences[KEY_ALERT_ID]?.takeIf { it >= 0 },
                    latitude = preferences[KEY_LATITUDE]?.takeIf { !it.isNaN() },
                    longitude = preferences[KEY_LONGITUDE]?.takeIf { !it.isNaN() },
                    locationCapturedAtMillis = preferences[KEY_LOCATION_CAPTURED_AT]
                        ?.takeIf { it > 0L },
                    dispatching = preferences[KEY_DISPATCHING] ?: false,
                    sendHelpRequested = preferences[KEY_SEND_HELP_REQUESTED] ?: false,
                    cancelled = preferences[KEY_CANCELLED] ?: false,
                    actionToken = preferences[KEY_ACTION_TOKEN]?.takeIf { it.isNotBlank() },
                )
            }
        }
        .distinctUntilChanged()

    suspend fun save(state: PersistedCountdown) {
        dataStore.edit { preferences ->
            preferences[KEY_ACTIVE] = true
            preferences[KEY_STARTED_AT] = state.startedAtMillis
            preferences[KEY_ALERT_ID] = state.alertId ?: INVALID_ALERT_ID
            preferences[KEY_LATITUDE] = state.latitude ?: Double.NaN
            preferences[KEY_LONGITUDE] = state.longitude ?: Double.NaN
            preferences[KEY_LOCATION_CAPTURED_AT] = state.locationCapturedAtMillis ?: INVALID_CAPTURE_TIME
            preferences[KEY_DISPATCHING] = state.dispatching
            preferences[KEY_SEND_HELP_REQUESTED] = state.sendHelpRequested
            preferences[KEY_CANCELLED] = state.cancelled
            preferences[KEY_ACTION_TOKEN] = state.actionToken.orEmpty()
        }
    }

    suspend fun markCancelled() {
        dataStore.edit { preferences ->
            if (preferences[KEY_ACTIVE] == true) {
                preferences[KEY_CANCELLED] = true
                preferences[KEY_SEND_HELP_REQUESTED] = false
            }
        }
    }

    suspend fun markSendHelpRequested(): Boolean {
        val preferences = dataStore.edit { preferences ->
            if (preferences[KEY_ACTIVE] == true &&
                preferences[KEY_CANCELLED] != true &&
                preferences[KEY_DISPATCHING] != true
            ) {
                preferences[KEY_SEND_HELP_REQUESTED] = true
            }
        }
        return preferences[KEY_ACTIVE] == true &&
            preferences[KEY_SEND_HELP_REQUESTED] == true &&
            preferences[KEY_CANCELLED] != true &&
            preferences[KEY_DISPATCHING] != true
    }

    suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(KEY_ACTIVE)
            preferences.remove(KEY_STARTED_AT)
            preferences.remove(KEY_ALERT_ID)
            preferences.remove(KEY_LATITUDE)
            preferences.remove(KEY_LONGITUDE)
            preferences.remove(KEY_LOCATION_CAPTURED_AT)
            preferences.remove(KEY_DISPATCHING)
            preferences.remove(KEY_SEND_HELP_REQUESTED)
            preferences.remove(KEY_CANCELLED)
            preferences.remove(KEY_ACTION_TOKEN)
        }
    }

    private companion object {
        const val INVALID_ALERT_ID = -1L
        const val INVALID_CAPTURE_TIME = -1L
        val KEY_ACTIVE = booleanPreferencesKey("countdown_active")
        val KEY_STARTED_AT = longPreferencesKey("countdown_started_at")
        val KEY_ALERT_ID = longPreferencesKey("countdown_alert_id")
        val KEY_LATITUDE = doublePreferencesKey("countdown_latitude")
        val KEY_LONGITUDE = doublePreferencesKey("countdown_longitude")
        val KEY_LOCATION_CAPTURED_AT = longPreferencesKey("countdown_location_captured_at")
        val KEY_DISPATCHING = booleanPreferencesKey("countdown_dispatching")
        val KEY_SEND_HELP_REQUESTED = booleanPreferencesKey("countdown_send_help_requested")
        val KEY_CANCELLED = booleanPreferencesKey("countdown_cancelled")
        val KEY_ACTION_TOKEN = stringPreferencesKey("countdown_action_token")
    }
}
