package com.sentinel.data.datastore

/**
 * Shared configuration for the app's single Preferences DataStore.
 *
 * One DataStore instance backs [SessionManager], [ProtectionStateStore] and
 * [CountdownRecoveryStore]. DataStore requires exactly one active instance
 * per file, and the instance is provided as a singleton by the `di` package.
 */
object DataStoreConfig {
    const val FILE_NAME = "sentinel_preferences"
}