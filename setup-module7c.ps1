$ErrorActionPreference = 'Stop'
$root = if ($PSScriptRoot) { $PSScriptRoot } else { (Get-Location).Path }
$base = Join-Path $root 'app\src\main\java\com\sentinel'
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

function Write-SourceFile {
    param([string]$RelativePath, [string]$Content)
    $fullPath = Join-Path $base $RelativePath
    $dir = Split-Path $fullPath -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    [System.IO.File]::WriteAllText($fullPath, ($Content -replace "`r`n", "`n"), $utf8NoBom)
    Write-Host "  wrote $RelativePath"
}

Write-SourceFile 'di\RepositoryModule.kt' @'
package com.sentinel.di

import com.sentinel.data.repository.AuthRepositoryImpl
import com.sentinel.data.repository.ContactRepositoryImpl
import com.sentinel.data.repository.ProtectionRepositoryImpl
import com.sentinel.domain.repository.AuthRepository
import com.sentinel.domain.repository.ContactRepository
import com.sentinel.domain.repository.ProtectionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Binds each domain repository interface to its implementation.
 *
 * This is the ONLY place that decides which implementation the app uses.
 * To move to a FastAPI backend, change the binding here; use cases,
 * ViewModels and screens need no changes.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindContactRepository(impl: ContactRepositoryImpl): ContactRepository

    @Binds
    @Singleton
    abstract fun bindProtectionRepository(impl: ProtectionRepositoryImpl): ProtectionRepository
}
'@

Write-SourceFile 'di\NetworkModule.kt' @'
package com.sentinel.di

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

/**
 * Provides the networking stack by delegating to [NetworkClientFactory].
 *
 * PHASE 1: nothing injects these objects, and Hilt creates them lazily, so
 * no network client exists at runtime until a Phase 2 repository needs one.
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = NetworkClientFactory.createJson()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient = NetworkClientFactory.createOkHttpClient()

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit =
        NetworkClientFactory.createRetrofit(okHttpClient, json)

    @Provides
    @Singleton
    fun provideSentinelApiService(retrofit: Retrofit): SentinelApiService =
        NetworkClientFactory.createApiService(retrofit)
}
'@

Write-Host "Module 7c complete. 2 files written." -ForegroundColor Green