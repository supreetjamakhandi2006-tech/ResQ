package com.sentinel.data.remote

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.sentinel.data.remote.api.SentinelApiService
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit

/**
 * Builds the networking objects. Contains no Android or DI code; the Hilt
 * `NetworkModule` calls these functions and scopes the results as singletons.
 */
object NetworkClientFactory {

    private const val JSON_MEDIA_TYPE = "application/json"

    /**
     * Lenient on input so the server can add fields without crashing older
     * app versions; strict on output.
     */
    fun createJson(): Json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    fun createOkHttpClient(
        authInterceptor: Interceptor? = null,
        enableLogging: Boolean = false,
    ): OkHttpClient = OkHttpClient.Builder()
        .apply {
            if (authInterceptor != null) addInterceptor(authInterceptor)
            if (enableLogging) {
                addInterceptor(
                    HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
                )
            }
        }
        .connectTimeout(ApiConstants.CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .readTimeout(ApiConstants.READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .writeTimeout(ApiConstants.WRITE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
        .build()

    fun createRetrofit(
        okHttpClient: OkHttpClient,
        json: Json,
        baseUrl: String = ApiConstants.BASE_URL
    ): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(json.asConverterFactory(JSON_MEDIA_TYPE.toMediaType()))
        .build()

    fun createApiService(retrofit: Retrofit): SentinelApiService =
        retrofit.create(SentinelApiService::class.java)
}
