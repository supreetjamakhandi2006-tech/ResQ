package com.sentinel.di

import com.sentinel.BuildConfig
import com.sentinel.data.remote.ApiConstants
import com.sentinel.data.remote.AuthInterceptor
import com.sentinel.data.remote.AuthTokenManager
import com.sentinel.data.remote.NetworkClientFactory
import com.sentinel.data.remote.api.SentinelApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import retrofit2.Retrofit

/** Provides the networking stack by delegating to [NetworkClientFactory]. */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = NetworkClientFactory.createJson()

    @Provides
    @Singleton
    fun provideOkHttpClient(tokenManager: AuthTokenManager): OkHttpClient =
        NetworkClientFactory.createOkHttpClient(
            authInterceptor = AuthInterceptor { tokenManager.currentToken() },
            enableLogging = false,
        )

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        val baseUrl = if (BuildConfig.API_BASE_URL == ApiConstants.BASE_URL) {
            ApiConstants.BASE_URL
        } else {
            BuildConfig.API_BASE_URL
        }
        return NetworkClientFactory.createRetrofit(okHttpClient, json, baseUrl)
    }

    @Provides
    @Singleton
    fun provideSentinelApiService(retrofit: Retrofit): SentinelApiService =
        NetworkClientFactory.createApiService(retrofit)
}
