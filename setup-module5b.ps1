# =====================================================================
# Sentinel - Module 5b: data/repository implementations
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

Write-Host "Creating Module 5b files..." -ForegroundColor Cyan

# ------------------------------------------------ DispatcherProvider check
$existing = Get-ChildItem -Path $base -Recurse -Filter *.kt |
    Select-String -Pattern '(interface|class)\s+DispatcherProvider'

if ($existing) {
    Write-Host ""
    Write-Host "DispatcherProvider already exists - NOT creating a new one:" -ForegroundColor Yellow
    $existing | ForEach-Object { Write-Host "  $($_.Path)" }
    Write-Host "----- contents -----" -ForegroundColor Yellow
    Get-Content $existing[0].Path
    Write-Host "--------------------" -ForegroundColor Yellow
    Write-Host ""
} else {
    Write-SourceFile 'core\DispatcherProvider.kt' @'
package com.sentinel.core

import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/**
 * Abstraction over coroutine dispatchers.
 *
 * Classes that switch threads depend on this interface instead of referencing
 * [Dispatchers] directly, so tests can later substitute a test dispatcher
 * without refactoring production code.
 */
interface DispatcherProvider {
    val main: CoroutineDispatcher
    val io: CoroutineDispatcher
    val default: CoroutineDispatcher
}

/** Production implementation backed by the real [Dispatchers]. */
class DefaultDispatcherProvider @Inject constructor() : DispatcherProvider {
    override val main: CoroutineDispatcher = Dispatchers.Main
    override val io: CoroutineDispatcher = Dispatchers.IO
    override val default: CoroutineDispatcher = Dispatchers.Default
}
'@
}

# --------------------------------------------------------- AuthRepositoryImpl

Write-SourceFile 'data\repository\AuthRepositoryImpl.kt' @'
package com.sentinel.data.repository

import android.database.sqlite.SQLiteConstraintException
import android.database.sqlite.SQLiteException
import com.sentinel.core.DispatcherProvider
import com.sentinel.core.Resource
import com.sentinel.data.datastore.SessionManager
import com.sentinel.data.local.dao.UserDao
import com.sentinel.data.local.entity.UserEntity
import com.sentinel.data.local.security.PasswordHasher
import com.sentinel.data.mapper.toDomain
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

    /** Clears ONLY the session. Room data is intentionally left untouched. */
    override suspend fun logout() {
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
'@

# ----------------------------------------------------- ContactRepositoryImpl

Write-SourceFile 'data\repository\ContactRepositoryImpl.kt' @'
package com.sentinel.data.repository

import android.database.sqlite.SQLiteException
import com.sentinel.core.Resource
import com.sentinel.data.local.dao.EmergencyContactDao
import com.sentinel.data.mapper.toDomain
import com.sentinel.data.mapper.toEntity
import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.repository.ContactRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Phase 1 [ContactRepository] backed entirely by Room.
 *
 * Room's suspend DAO functions and Flow queries already run off the main
 * thread, so no explicit dispatcher switching is needed here.
 */
@Singleton
class ContactRepositoryImpl @Inject constructor(
    private val contactDao: EmergencyContactDao
) : ContactRepository {

    override fun observeContacts(): Flow<List<EmergencyContact>> =
        contactDao.observeAll().map { entities -> entities.toDomain() }

    override suspend fun getContactById(id: Long): EmergencyContact? =
        contactDao.getById(id)?.toDomain()

    override suspend fun addContact(contact: EmergencyContact): Resource<Long> =
        try {
            // id 0 tells Room to generate a new primary key.
            Resource.Success(contactDao.insert(contact.copy(id = 0L).toEntity()))
        } catch (e: SQLiteException) {
            Resource.Error(MESSAGE_SAVE_FAILED)
        }

    override suspend fun updateContact(contact: EmergencyContact): Resource<Unit> =
        try {
            if (contactDao.update(contact.toEntity()) > 0) {
                Resource.Success(Unit)
            } else {
                Resource.Error(MESSAGE_NOT_FOUND)
            }
        } catch (e: SQLiteException) {
            Resource.Error(MESSAGE_SAVE_FAILED)
        }

    override suspend fun deleteContact(contactId: Long): Resource<Unit> =
        try {
            if (contactDao.deleteById(contactId) > 0) {
                Resource.Success(Unit)
            } else {
                Resource.Error(MESSAGE_NOT_FOUND)
            }
        } catch (e: SQLiteException) {
            Resource.Error(MESSAGE_DELETE_FAILED)
        }

    private companion object {
        const val MESSAGE_SAVE_FAILED = "Could not save the contact. Please try again."
        const val MESSAGE_DELETE_FAILED = "Could not delete the contact. Please try again."
        const val MESSAGE_NOT_FOUND = "This contact no longer exists."
    }
}
'@

# -------------------------------------------------- ProtectionRepositoryImpl

Write-SourceFile 'data\repository\ProtectionRepositoryImpl.kt' @'
package com.sentinel.data.repository

import com.sentinel.data.datastore.ProtectionStateStore
import com.sentinel.domain.repository.ProtectionRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/**
 * Persists the Protection Mode ON/OFF preference in DataStore.
 *
 * Deliberately does NOT start or stop the foreground service: that needs an
 * Android Context, which the data layer keeps out of its contract. The
 * presentation layer pairs this repository with the actual service calls.
 */
@Singleton
class ProtectionRepositoryImpl @Inject constructor(
    private val protectionStateStore: ProtectionStateStore
) : ProtectionRepository {

    override fun observeProtectionStatus(): Flow<Boolean> =
        protectionStateStore.isProtectionEnabled

    override suspend fun setProtectionStatus(isActive: Boolean) {
        protectionStateStore.setProtectionEnabled(isActive)
    }
}
'@

Write-Host ""
Write-Host "Module 5b complete." -ForegroundColor Green