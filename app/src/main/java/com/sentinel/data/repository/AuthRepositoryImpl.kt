package com.sentinel.data.repository

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import com.sentinel.core.DispatcherProvider
import com.sentinel.core.Resource
import com.sentinel.data.datastore.CountdownRecoveryStore
import com.sentinel.data.datastore.ProtectionStateStore
import com.sentinel.data.datastore.SessionManager
import com.sentinel.data.local.dao.UserDao
import com.sentinel.data.local.entity.UserEntity
import com.sentinel.data.local.security.PasswordHasher
import com.sentinel.data.mapper.toDomain
import com.sentinel.data.remote.AuthTokenManager
import com.sentinel.domain.model.User
import com.sentinel.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Phase 1 [AuthRepository]: accounts live in Room, the session in DataStore.
 *
 * Security notes:
 *  - Passwords are hashed with [PasswordHasher] (salted PBKDF2-HMAC-SHA256).
 *    The plain-text password never leaves this class.
 *  - Login failures use one generic message so the app never reveals whether
 *    an email address is registered.
 *
 * A future FastAPI-backed implementation can replace this class through the
 * Hilt binding without any change to use cases or UI.
 */
@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val userDao: UserDao,
    private val passwordHasher: PasswordHasher,
    private val sessionManager: SessionManager,
    private val authTokenManager: AuthTokenManager,
    private val recoveryStore: CountdownRecoveryStore,
    private val protectionStateStore: ProtectionStateStore,
    private val dispatchers: DispatcherProvider
) : AuthRepository {

    override suspend fun register(
        fullName: String,
        email: String,
        phoneNumber: String,
        password: String
    ): Resource<User> {
        val normalizedEmail = email.normalizedEmail()

        if (userDao.findByEmail(normalizedEmail) != null) {
            return Resource.Error(MESSAGE_EMAIL_TAKEN)
        }

        // PBKDF2 is CPU-bound: keep it off the main thread.
        val hashed = withContext(dispatchers.default) { passwordHasher.hash(password) }

        val entity = UserEntity(
            fullName = fullName.trim(),
            email = normalizedEmail,
            phoneNumber = phoneNumber.trim(),
            passwordHash = hashed.hash,
            passwordSalt = hashed.salt
        )

        return try {
            val generatedId = userDao.insert(entity)
            Resource.Success(entity.copy(id = generatedId).toDomain())
        } catch (e: SQLiteConstraintException) {
            // Lost a race with another registration of the same email.
            Resource.Error(MESSAGE_EMAIL_TAKEN)
        } catch (e: SQLiteException) {
            Resource.Error(MESSAGE_REGISTER_FAILED)
        }
    }

    override suspend fun login(email: String, password: String): Resource<User> {
        val user = userDao.findByEmail(email.normalizedEmail())
            ?: return Resource.Error(MESSAGE_INVALID_CREDENTIALS)

        val passwordMatches = withContext(dispatchers.default) {
            passwordHasher.verify(
                password = password,
                expectedHash = user.passwordHash,
                salt = user.passwordSalt
            )
        }
        if (!passwordMatches) return Resource.Error(MESSAGE_INVALID_CREDENTIALS)

        sessionManager.saveSession(user.id)
        return Resource.Success(user.toDomain())
    }

    /** Clears session-scoped state. Room data is intentionally left untouched. */
    override suspend fun logout() {
        authTokenManager.clear()
        protectionStateStore.setProtectionEnabled(false)
        recoveryStore.clear()
        sessionManager.clearSession()
    }

    /**
     * Emits the logged-in user, or null when there is no session (or the
     * stored id no longer matches a user). Switches to the new user's row
     * whenever the session changes.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    override fun observeLoggedInUser(): Flow<User?> =
        sessionManager.loggedInUserId.flatMapLatest { userId ->
            if (userId == null) {
                flowOf(null)
            } else {
                userDao.observeById(userId).map { entity -> entity?.toDomain() }
            }
        }

    private fun String.normalizedEmail(): String = trim().lowercase()

    private companion object {
        const val MESSAGE_EMAIL_TAKEN = "An account with this email already exists."
        const val MESSAGE_INVALID_CREDENTIALS = "Invalid email or password."
        const val MESSAGE_REGISTER_FAILED = "Could not create the account. Please try again."
    }
}