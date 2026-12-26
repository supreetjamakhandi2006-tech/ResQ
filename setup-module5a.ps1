# =====================================================================
# Sentinel - Module 5a: PasswordHasher + DataStore (session/protection)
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

Write-Host "Creating Module 5a files..." -ForegroundColor Cyan

# ---------------------------------------------------------- PasswordHasher

Write-SourceFile 'data\local\security\PasswordHasher.kt' @'
package com.sentinel.data.local.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Salted password hashing using PBKDF2 with HMAC-SHA256 (RFC 8018).
 *
 * Why PBKDF2 is implemented on top of [Mac] instead of `SecretKeyFactory`:
 * the `PBKDF2WithHmacSHA256` factory algorithm only exists on Android API 26+,
 * while Sentinel supports API 23. `HmacSHA256` is available on every API
 * level, so this class produces identical, deterministic results everywhere
 * (including after a user upgrades their OS), with no external library.
 *
 * Storage format: hash and salt are returned as separate Base64 strings
 * (`android.util.Base64`, because `java.util.Base64` requires API 26) and are
 * persisted in separate columns of `UserEntity`.
 *
 * Changing [ITERATIONS], [SALT_SIZE_BYTES] or [KEY_SIZE_BYTES] invalidates
 * every stored hash. Introduce a versioned hash format before doing so.
 *
 * Hashing is CPU-intensive: call it from a background dispatcher.
 */
@Singleton
class PasswordHasher @Inject constructor() {

    private val secureRandom = SecureRandom()

    /** Hash and salt, both Base64 encoded, ready for persistence. */
    data class HashedPassword(
        val hash: String,
        val salt: String
    )

    /** Hashes [password] with a freshly generated random salt. */
    fun hash(password: String): HashedPassword {
        val salt = ByteArray(SALT_SIZE_BYTES).also(secureRandom::nextBytes)
        val derived = deriveKey(password, salt)
        return HashedPassword(
            hash = derived.toBase64(),
            salt = salt.toBase64()
        )
    }

    /**
     * Returns true if [password] matches the stored [expectedHash] / [salt].
     * Uses a constant-time comparison. Malformed stored values yield false
     * instead of throwing.
     */
    fun verify(password: String, expectedHash: String, salt: String): Boolean {
        return try {
            val saltBytes = Base64.decode(salt, BASE64_FLAGS)
            val expectedBytes = Base64.decode(expectedHash, BASE64_FLAGS)
            val actualBytes = deriveKey(password, saltBytes)
            MessageDigest.isEqual(expectedBytes, actualBytes)
        } catch (e: IllegalArgumentException) {
            false
        }
    }

    /**
     * PBKDF2-HMAC-SHA256 producing a single 32-byte block.
     *
     * Because the HMAC output length equals [KEY_SIZE_BYTES], only block 1 is
     * needed:  T1 = U1 xor U2 xor ... xor Uc, where
     *   U1 = HMAC(password, salt || INT_32_BE(1))
     *   Uj = HMAC(password, U(j-1))
     */
    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        val passwordBytes = password.toByteArray(Charsets.UTF_8)
        require(passwordBytes.isNotEmpty()) { "Password must not be empty" }
        try {
            val mac = Mac.getInstance(HMAC_ALGORITHM)
            mac.init(SecretKeySpec(passwordBytes, HMAC_ALGORITHM))

            mac.update(salt)
            mac.update(BLOCK_INDEX_ONE)
            var u = mac.doFinal()
            val result = u.copyOf()

            for (iteration in 1 until ITERATIONS) {
                u = mac.doFinal(u)
                for (i in result.indices) {
                    result[i] = (result[i].toInt() xor u[i].toInt()).toByte()
                }
            }
            return result
        } finally {
            passwordBytes.fill(0)
        }
    }

    private fun ByteArray.toBase64(): String = Base64.encodeToString(this, BASE64_FLAGS)

    private companion object {
        const val HMAC_ALGORITHM = "HmacSHA256"
        const val ITERATIONS = 100_000
        const val SALT_SIZE_BYTES = 16
        const val KEY_SIZE_BYTES = 32 // Must equal the HMAC-SHA256 output size.
        val BLOCK_INDEX_ONE = byteArrayOf(0, 0, 0, 1)
        const val BASE64_FLAGS = Base64.NO_WRAP
    }
}
'@

# --------------------------------------------------------------- DataStore

Write-SourceFile 'data\datastore\DataStoreConfig.kt' @'
package com.sentinel.data.datastore

/**
 * Shared configuration for the app's single Preferences DataStore.
 *
 * One DataStore instance backs both [SessionManager] and
 * [ProtectionStateStore]. DataStore requires exactly one active instance per
 * file, and the instance is provided as a singleton by the `di` package.
 */
object DataStoreConfig {
    const val FILE_NAME = "sentinel_preferences"
}
'@

Write-SourceFile 'data\datastore\SessionManager.kt' @'
package com.sentinel.data.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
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
 * Only the user id is stored. The user profile stays in Room, which keeps a
 * single source of truth.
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

    suspend fun clearSession() {
        dataStore.edit { preferences -> preferences.remove(KEY_USER_ID) }
    }

    private companion object {
        val KEY_USER_ID = longPreferencesKey("logged_in_user_id")
    }
}
'@

Write-SourceFile 'data\datastore\ProtectionStateStore.kt' @'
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
'@

Write-Host ""
Write-Host "Module 5a complete. 4 files written." -ForegroundColor Green