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