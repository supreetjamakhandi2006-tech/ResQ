package com.sentinel.data.remote

/**
 * Fallback configuration for the Sentinel backend.
 *
 * The real base URL comes from `BuildConfig.API_BASE_URL`, which is set by the
 * `sentinelApiBaseUrl` Gradle property. This constant is used only when no
 * property was supplied.
 */
object ApiConstants {

    /**
     * Reserved `.invalid` domain so no real server can be contacted by
     * accident when the backend URL has not been configured.
     *
     * Must end with a trailing slash (Retrofit requirement).
     */
    const val BASE_URL = "https://api.sentinel.invalid/"

    const val CONNECT_TIMEOUT_SECONDS = 15L
    const val READ_TIMEOUT_SECONDS = 30L
    const val WRITE_TIMEOUT_SECONDS = 30L
}
