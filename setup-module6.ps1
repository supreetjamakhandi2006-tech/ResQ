# =====================================================================
# Sentinel - Module 6: data/remote (placeholder network layer)
# =====================================================================
$ErrorActionPreference = 'Stop'

$root = if ($PSScriptRoot) { $PSScriptRoot } else { (Get-Location).Path }
$base = Join-Path $root 'app\src\main\java\com\sentinel'
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

function Write-SourceFile {
    param([string]$RelativePath, [string]$Content)
    $fullPath = Join-Path $base $RelativePath
    $dir = Split-Path $fullPath -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    $normalized = $Content -replace "`r`n", "`n"
    [System.IO.File]::WriteAllText($fullPath, $normalized, $utf8NoBom)
    Write-Host "  wrote $RelativePath"
}

# ------------------------------------------------ prerequisite verification
Write-Host "Checking build configuration..." -ForegroundColor Cyan

$tomlPath = Join-Path $root 'gradle\libs.versions.toml'
$appGradlePath = Join-Path $root 'app\build.gradle.kts'
if (-not (Test-Path $tomlPath) -or -not (Test-Path $appGradlePath)) {
    throw "Could not find gradle\libs.versions.toml or app\build.gradle.kts. Run this script from the project root."
}

$toml = [System.IO.File]::ReadAllText($tomlPath)
$appGradle = [System.IO.File]::ReadAllText($appGradlePath)
$combined = $toml + "`n" + $appGradle

if ($combined -notmatch 'plugin\.serialization|kotlin-serialization|kotlinx-serialization-plugin') {
    throw "The Kotlin Serialization compiler plugin does not appear to be applied. Nothing was written. Paste libs.versions.toml and app/build.gradle.kts in the chat and I will give you the fix."
}
if ($combined -notmatch 'retrofit') { throw "Retrofit dependency not found. Nothing was written. Paste your build files in the chat." }
if ($combined -notmatch 'okhttp')   { throw "OkHttp dependency not found. Nothing was written. Paste your build files in the chat." }

if ($combined -match 'jakewharton') {
    $converterImport = 'com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory'
} elseif ($combined -match 'converter-kotlinx-serialization') {
    $converterImport = 'retrofit2.converter.kotlinx.serialization.asConverterFactory'
} else {
    throw "No Retrofit kotlinx-serialization converter found. Nothing was written. Paste your build files in the chat."
}
Write-Host "  serialization plugin: found" -ForegroundColor Green
Write-Host "  converter import:     $converterImport" -ForegroundColor Green
Write-Host ""

Write-Host "Creating Module 6 files..." -ForegroundColor Cyan

# --------------------------------------------------------------- Constants

Write-SourceFile 'data\remote\ApiConstants.kt' @'
package com.sentinel.data.remote

/**
 * Configuration for the (future) Sentinel backend.
 *
 * PHASE 1: no code path calls the network, so none of these values are used
 * at runtime yet.
 */
object ApiConstants {

    /**
     * Placeholder base URL. The `.invalid` top-level domain is reserved by
     * RFC 2606 and can never resolve, so no real server can be contacted by
     * accident. Must end with a trailing slash (Retrofit requirement).
     *
     * TODO(Phase 2): Replace with the real FastAPI URL, ideally supplied per
     *  build type through `BuildConfig` rather than hard-coded.
     */
    const val BASE_URL = "https://api.sentinel.invalid/"

    const val CONNECT_TIMEOUT_SECONDS = 15L
    const val READ_TIMEOUT_SECONDS = 30L
    const val WRITE_TIMEOUT_SECONDS = 30L
}
'@

# ------------------------------------------------------------------- DTOs

Write-SourceFile 'data\remote\dto\LoginRequestDto.kt' @'
package com.sentinel.data.remote.dto

import kotlinx.serialization.Serializable

/** Request body for the login endpoint. */
@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String
)
'@

Write-SourceFile 'data\remote\dto\RegisterRequestDto.kt' @'
package com.sentinel.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Request body for the registration endpoint.
 *
 * With a real backend the plain password travels over HTTPS and is hashed
 * server-side; local PBKDF2 hashing applies only to the Room-backed Phase 1
 * implementation.
 */
@Serializable
data class RegisterRequestDto(
    @SerialName("full_name") val fullName: String,
    val email: String,
    @SerialName("phone_number") val phoneNumber: String,
    val password: String
)
'@

Write-SourceFile 'data\remote\dto\UserDto.kt' @'
package com.sentinel.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A user profile as returned by the backend. Never contains credentials. */
@Serializable
data class UserDto(
    val id: Long,
    @SerialName("full_name") val fullName: String,
    val email: String,
    @SerialName("phone_number") val phoneNumber: String
)
'@

Write-SourceFile 'data\remote\dto\AuthResponseDto.kt' @'
package com.sentinel.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Response of a successful login or registration. */
@Serializable
data class AuthResponseDto(
    @SerialName("access_token") val accessToken: String,
    val user: UserDto
)
'@

Write-SourceFile 'data\remote\dto\EmergencyContactDto.kt' @'
package com.sentinel.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** An emergency contact as sent to / received from the backend. */
@Serializable
data class EmergencyContactDto(
    val id: Long? = null,
    val name: String,
    @SerialName("phone_number") val phoneNumber: String,
    val relationship: String
)
'@

Write-SourceFile 'data\remote\dto\EmergencyAlertDto.kt' @'
package com.sentinel.data.remote.dto

import kotlinx.serialization.Serializable

/**
 * An emergency alert as sent to the backend.
 *
 * [status] mirrors the domain `AlertStatus` names (PENDING / SENT /
 * CANCELLED) as plain text.
 */
@Serializable
data class EmergencyAlertDto(
    val id: Long? = null,
    val timestamp: Long,
    val status: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val note: String? = null
)
'@

# ------------------------------------------------------------- API service

Write-SourceFile 'data\remote\api\SentinelApiService.kt' @'
package com.sentinel.data.remote.api

import com.sentinel.data.remote.dto.AuthResponseDto
import com.sentinel.data.remote.dto.EmergencyAlertDto
import com.sentinel.data.remote.dto.EmergencyContactDto
import com.sentinel.data.remote.dto.LoginRequestDto
import com.sentinel.data.remote.dto.RegisterRequestDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * PLACEHOLDER Retrofit contract for the future FastAPI backend.
 *
 * PHASE 1: nothing injects or calls this interface. The endpoints below are
 * a best-guess shape and WILL change once the backend contract is designed.
 *
 * PHASE 2 usage: write network-backed implementations of the domain
 * repository interfaces that call this service and map DTOs to domain
 * models. Those calls throw `IOException` (no connectivity) or
 * `retrofit2.HttpException` (non-2xx), and the repository must translate
 * them into `Resource.Error`.
 *
 * TODO(Phase 2): Attach the access token through an OkHttp interceptor.
 */
interface SentinelApiService {

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequestDto): AuthResponseDto

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    @GET("contacts")
    suspend fun getContacts(): List<EmergencyContactDto>

    @POST("contacts")
    suspend fun addContact(@Body contact: EmergencyContactDto): EmergencyContactDto

    @PUT("contacts/{id}")
    suspend fun updateContact(
        @Path("id") id: Long,
        @Body contact: EmergencyContactDto
    ): EmergencyContactDto

    @DELETE("contacts/{id}")
    suspend fun deleteContact(@Path("id") id: Long)

    @POST("alerts")
    suspend fun sendAlert(@Body alert: EmergencyAlertDto): EmergencyAlertDto
}
'@

# ----------------------------------------------------------------- Factory

$factory = @'
package com.sentinel.data.remote

import __CONVERTER_IMPORT__
import com.sentinel.data.remote.api.SentinelApiService
import java.util.concurrent.TimeUnit
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit

/**
 * Builds the networking objects. Contains no Android or DI code; the Hilt
 * `NetworkModule` calls these functions and scopes the results as singletons.
 *
 * TODO(Phase 2): Add an auth interceptor that attaches the access token.
 * TODO(Phase 2): Add a logging interceptor in debug builds only (requires
 *  the `okhttp3:logging-interceptor` dependency).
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

    fun createOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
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
'@

Write-SourceFile 'data\remote\NetworkClientFactory.kt' $factory.Replace('__CONVERTER_IMPORT__', $converterImport)

Write-Host ""
Write-Host "Module 6 complete. 9 files written." -ForegroundColor Green