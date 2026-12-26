$base = $PSScriptRoot
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

function Write-File {
    param([string]$Path, [string]$Content)
    $dir = Split-Path -Path $Path -Parent
    if (!(Test-Path $dir)) {
        New-Item -ItemType Directory -Force -Path $dir | Out-Null
    }
    [System.IO.File]::WriteAllText($Path, $Content, $utf8NoBom)
    Write-Host "Wrote: $Path"
}

$root = "$base\app\src\main\java\com\sentinel\domain"

# ============================================================
# MODEL
# ============================================================

Write-File "$root\model\User.kt" @'
package com.sentinel.domain.model

/**
 * User
 *
 * Clean domain representation of an authenticated Sentinel user. Deliberately
 * excludes security-sensitive fields (password hash, salt) - those are a
 * data-layer concern (see data.local.entity.UserEntity) and must never leak
 * into the domain or presentation layers.
 *
 * This model is also deliberately decoupled from Room (no @Entity annotation)
 * and from any future network DTO, so that swapping the data source
 * (Room -> Room+Retrofit backend) in Phase 2 requires zero changes here or
 * in any ViewModel that consumes it.
 */
data class User(
    val id: Long,
    val fullName: String,
    val email: String,
    val phoneNumber: String
)
'@

Write-File "$root\model\EmergencyContact.kt" @'
package com.sentinel.domain.model

/**
 * EmergencyContact
 *
 * Clean domain representation of a person the user has designated to be
 * notified in an emergency. The [id] defaults to 0L to signal "not yet
 * persisted" for newly created contacts prior to insertion into Room
 * (Room will auto-generate the real id on insert).
 */
data class EmergencyContact(
    val id: Long = 0L,
    val name: String,
    val phoneNumber: String,
    val relationship: String
)
'@

Write-File "$root\model\EmergencyAlert.kt" @'
package com.sentinel.domain.model

/**
 * AlertStatus
 *
 * Lifecycle states of an emergency alert. Phase 1 defines this enum purely
 * as architectural scaffolding - no code currently transitions an alert
 * through these states, since crash detection is not implemented yet.
 */
enum class AlertStatus {
    PENDING,
    SENT,
    CANCELLED
}

/**
 * EmergencyAlert
 *
 * PLACEHOLDER domain model for Phase 2's crash-detection feature. Represents
 * a single emergency event that was (or will be) raised by the
 * CrashDetectionEngine and potentially dispatched to emergency contacts.
 *
 * TODO(Phase 2): This model will be populated and transitioned through
 *  AlertStatus by the future CrashDetectionEngine + EmergencyNotificationManager
 *  pipeline. No part of the current codebase creates or mutates instances of
 *  this model yet - it exists solely so the Room table/DAO can be built now.
 */
data class EmergencyAlert(
    val id: Long = 0L,
    val timestamp: Long,
    val status: AlertStatus,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val note: String? = null
)
'@

# ============================================================
# REPOSITORY INTERFACES
# ============================================================

Write-File "$root\repository\AuthRepository.kt" @'
package com.sentinel.domain.repository

import com.sentinel.core.Resource
import com.sentinel.domain.model.User
import kotlinx.coroutines.flow.Flow

/**
 * AuthRepository
 *
 * Abstraction over all authentication operations. ViewModels and UseCases
 * depend ONLY on this interface, never on a concrete implementation.
 *
 * PHASE 1: Implemented entirely by com.sentinel.data.repository.AuthRepositoryImpl
 * backed by Room + DataStore (data/local).
 *
 * PHASE 2 (future): A new implementation backed by Retrofit calls to a
 * FastAPI backend can be substituted via the Hilt binding in di/RepositoryModule
 * WITHOUT any change to this interface, any UseCase, or any ViewModel/screen.
 */
interface AuthRepository {

    /**
     * Registers a new user account. Implementations are responsible for
     * enforcing email uniqueness and securely hashing the password before
     * persisting it.
     */
    suspend fun register(
        fullName: String,
        email: String,
        phoneNumber: String,
        password: String
    ): Resource<User>

    /**
     * Authenticates an existing user. Implementations verify the supplied
     * password against the stored hash and, on success, persist the
     * resulting session via DataStore.
     */
    suspend fun login(email: String, password: String): Resource<User>

    /**
     * Clears ONLY the persisted session (DataStore). Per product
     * requirements, this must NOT delete the user's Room record, their
     * emergency contacts, or any other local data.
     */
    suspend fun logout()

    /**
     * Emits the currently logged-in User, or null when no session is
     * active. Used by the Splash screen to decide initial navigation, and
     * by Settings to display the current profile.
     */
    fun observeLoggedInUser(): Flow<User?>
}
'@

Write-File "$root\repository\ContactRepository.kt" @'
package com.sentinel.domain.repository

import com.sentinel.core.Resource
import com.sentinel.domain.model.EmergencyContact
import kotlinx.coroutines.flow.Flow

/**
 * ContactRepository
 *
 * Abstraction over CRUD operations for a user's emergency contacts.
 *
 * PHASE 1: Backed entirely by Room (local-only storage).
 * PHASE 2 (future): Could be backed by a hybrid Room+Retrofit implementation
 * (local cache + remote sync) without requiring any change to this interface.
 */
interface ContactRepository {

    /** Emits the live list of emergency contacts, sorted for stable display. */
    fun observeContacts(): Flow<List<EmergencyContact>>

    /** Fetches a single contact by id, or null if it doesn't exist. Used by
     *  the Edit Contact screen to pre-populate its form. */
    suspend fun getContactById(id: Long): EmergencyContact?

    /** Persists a new contact. Returns the generated id wrapped in Resource. */
    suspend fun addContact(contact: EmergencyContact): Resource<Long>

    /** Updates an existing contact's fields. */
    suspend fun updateContact(contact: EmergencyContact): Resource<Unit>

    /** Permanently removes a contact by id. */
    suspend fun deleteContact(contactId: Long): Resource<Unit>
}
'@

Write-File "$root\repository\ProtectionRepository.kt" @'
package com.sentinel.domain.repository

import kotlinx.coroutines.flow.Flow

/**
 * ProtectionRepository
 *
 * Abstraction over the PERSISTED on/off state of Sentinel's Protection Mode.
 *
 * IMPORTANT SCOPE NOTE: This repository is only responsible for remembering
 * whether protection mode SHOULD be active (so the Home screen toggle
 * reflects the correct state after a process restart). It intentionally does
 * NOT start or stop the actual ProtectionService - that requires an Android
 * Context, which is deliberately kept out of the domain layer. The Home
 * screen's ViewModel is responsible for both calling this repository (via
 * ToggleProtectionModeUseCase) AND issuing the actual startService/stopService
 * call.
 */
interface ProtectionRepository {

    /** Emits the current persisted protection mode state. */
    fun observeProtectionStatus(): Flow<Boolean>

    /** Persists the new protection mode state. */
    suspend fun setProtectionStatus(isActive: Boolean)
}
'@

# ============================================================
# USE CASES - AUTH
# ============================================================

Write-File "$root\usecase\auth\RegisterUseCase.kt" @'
package com.sentinel.domain.usecase.auth

import com.sentinel.core.Constants
import com.sentinel.core.Resource
import com.sentinel.core.Validators
import com.sentinel.domain.model.User
import com.sentinel.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * RegisterUseCase
 *
 * Encapsulates the business rule of account registration: authoritative
 * input validation happens here (not just in the ViewModel) so that these
 * rules are enforced identically regardless of which presentation surface
 * calls them in the future (e.g., a future admin console or public API).
 *
 * Invoked like a function thanks to Kotlin's operator fun invoke, e.g.:
 *   registerUseCase(fullName, email, phone, password, confirmPassword)
 */
class RegisterUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        fullName: String,
        email: String,
        phoneNumber: String,
        password: String,
        confirmPassword: String
    ): Resource<User> {
        if (!Validators.isValidFullName(fullName)) {
            return Resource.Error("Please enter a valid full name.")
        }
        if (!Validators.isValidEmail(email)) {
            return Resource.Error("Please enter a valid email address.")
        }
        if (!Validators.isValidPhoneNumber(phoneNumber)) {
            return Resource.Error("Please enter a valid phone number.")
        }
        if (!Validators.isValidPassword(password)) {
            return Resource.Error(
                "Password must be at least ${Constants.MIN_PASSWORD_LENGTH} " +
                    "characters and include both letters and numbers."
            )
        }
        if (!Validators.doPasswordsMatch(password, confirmPassword)) {
            return Resource.Error("Passwords do not match.")
        }

        return authRepository.register(
            fullName = fullName.trim(),
            email = email.trim().lowercase(),
            phoneNumber = phoneNumber.trim(),
            password = password
        )
    }
}
'@

Write-File "$root\usecase\auth\LoginUseCase.kt" @'
package com.sentinel.domain.usecase.auth

import com.sentinel.core.Resource
import com.sentinel.core.Validators
import com.sentinel.domain.model.User
import com.sentinel.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * LoginUseCase
 *
 * Encapsulates the business rule of authenticating an existing user.
 * Performs lightweight format validation before delegating to the
 * repository, which performs the actual password-hash verification.
 */
class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(email: String, password: String): Resource<User> {
        if (!Validators.isValidEmail(email)) {
            return Resource.Error("Please enter a valid email address.")
        }
        if (password.isBlank()) {
            return Resource.Error("Password cannot be empty.")
        }

        return authRepository.login(email = email.trim().lowercase(), password = password)
    }
}
'@

Write-File "$root\usecase\auth\LogoutUseCase.kt" @'
package com.sentinel.domain.usecase.auth

import com.sentinel.domain.repository.AuthRepository
import javax.inject.Inject

/**
 * LogoutUseCase
 *
 * Clears only the active session (see AuthRepository.logout contract).
 * Does not delete any locally persisted user data, matching the product
 * requirement that logging out must be non-destructive.
 */
class LogoutUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke() {
        authRepository.logout()
    }
}
'@

Write-File "$root\usecase\auth\ObserveSessionUseCase.kt" @'
package com.sentinel.domain.usecase.auth

import com.sentinel.domain.model.User
import com.sentinel.domain.repository.AuthRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * ObserveSessionUseCase
 *
 * Exposes the currently logged-in user (or null) as a reactive stream.
 * Primary consumer: the Splash screen, which uses this to decide whether
 * to navigate to Home (session active) or Login (no session), and the
 * Settings screen, which displays the current user's profile.
 */
class ObserveSessionUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    operator fun invoke(): Flow<User?> = authRepository.observeLoggedInUser()
}
'@

# ============================================================
# USE CASES - CONTACTS
# ============================================================

Write-File "$root\usecase\contacts\GetContactsUseCase.kt" @'
package com.sentinel.domain.usecase.contacts

import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.repository.ContactRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * GetContactsUseCase
 *
 * Exposes the live list of the user's emergency contacts. Returning a Flow
 * directly (rather than wrapping in Resource) is a deliberate choice:
 * Room's Flow queries never "fail" in the traditional sense (a database
 * read error would throw, not emit an error state), and an empty list is a
 * perfectly valid, non-error UI state (handled by the Contacts screen's
 * empty-state UI).
 */
class GetContactsUseCase @Inject constructor(
    private val contactRepository: ContactRepository
) {
    operator fun invoke(): Flow<List<EmergencyContact>> = contactRepository.observeContacts()
}
'@

Write-File "$root\usecase\contacts\AddContactUseCase.kt" @'
package com.sentinel.domain.usecase.contacts

import com.sentinel.core.Resource
import com.sentinel.core.Validators
import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.repository.ContactRepository
import javax.inject.Inject

/**
 * AddContactUseCase
 *
 * Validates and persists a new emergency contact. Business rule: a contact
 * must have a non-blank name, a plausible phone number, and a non-blank
 * relationship - enforced here so these rules hold regardless of which UI
 * (current Compose screen, or a future import-from-device-contacts feature)
 * triggers contact creation.
 */
class AddContactUseCase @Inject constructor(
    private val contactRepository: ContactRepository
) {
    suspend operator fun invoke(
        name: String,
        phoneNumber: String,
        relationship: String
    ): Resource<Long> {
        if (name.isBlank()) {
            return Resource.Error("Contact name cannot be empty.")
        }
        if (!Validators.isValidPhoneNumber(phoneNumber)) {
            return Resource.Error("Please enter a valid phone number.")
        }
        if (!Validators.isValidRelationship(relationship)) {
            return Resource.Error("Please enter a relationship (e.g., Parent, Friend).")
        }

        return contactRepository.addContact(
            EmergencyContact(
                name = name.trim(),
                phoneNumber = phoneNumber.trim(),
                relationship = relationship.trim()
            )
        )
    }
}
'@

Write-File "$root\usecase\contacts\UpdateContactUseCase.kt" @'
package com.sentinel.domain.usecase.contacts

import com.sentinel.core.Resource
import com.sentinel.core.Validators
import com.sentinel.domain.model.EmergencyContact
import com.sentinel.domain.repository.ContactRepository
import javax.inject.Inject

/**
 * UpdateContactUseCase
 *
 * Validates and persists changes to an existing emergency contact. Requires
 * a valid (non-zero) EmergencyContact.id since this operates on a contact
 * that already exists in Room.
 */
class UpdateContactUseCase @Inject constructor(
    private val contactRepository: ContactRepository
) {
    suspend operator fun invoke(contact: EmergencyContact): Resource<Unit> {
        if (contact.id <= 0L) {
            return Resource.Error("Invalid contact reference.")
        }
        if (contact.name.isBlank()) {
            return Resource.Error("Contact name cannot be empty.")
        }
        if (!Validators.isValidPhoneNumber(contact.phoneNumber)) {
            return Resource.Error("Please enter a valid phone number.")
        }
        if (!Validators.isValidRelationship(contact.relationship)) {
            return Resource.Error("Please enter a relationship (e.g., Parent, Friend).")
        }

        return contactRepository.updateContact(
            contact.copy(
                name = contact.name.trim(),
                phoneNumber = contact.phoneNumber.trim(),
                relationship = contact.relationship.trim()
            )
        )
    }
}
'@

Write-File "$root\usecase\contacts\DeleteContactUseCase.kt" @'
package com.sentinel.domain.usecase.contacts

import com.sentinel.core.Resource
import com.sentinel.domain.repository.ContactRepository
import javax.inject.Inject

/**
 * DeleteContactUseCase
 *
 * Permanently removes an emergency contact. No confirmation logic lives
 * here - the presentation layer (Compose UI) is responsible for prompting
 * the user with a confirmation dialog before invoking this use case.
 */
class DeleteContactUseCase @Inject constructor(
    private val contactRepository: ContactRepository
) {
    suspend operator fun invoke(contactId: Long): Resource<Unit> {
        if (contactId <= 0L) {
            return Resource.Error("Invalid contact reference.")
        }
        return contactRepository.deleteContact(contactId)
    }
}
'@

# ============================================================
# USE CASES - PROTECTION
# ============================================================

Write-File "$root\usecase\protection\ObserveProtectionStatusUseCase.kt" @'
package com.sentinel.domain.usecase.protection

import com.sentinel.domain.repository.ProtectionRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * ObserveProtectionStatusUseCase
 *
 * Exposes the persisted Protection Mode on/off state so the Home screen's
 * toggle reflects the correct state even after process death/restart.
 *
 * NOTE: This reflects only the PERSISTED intent, not necessarily whether
 * ProtectionService is actually alive at this instant. Reconciling the two
 * (e.g., if the OS killed the service unexpectedly) is handled by the Home
 * ViewModel in a later module, not here.
 */
class ObserveProtectionStatusUseCase @Inject constructor(
    private val protectionRepository: ProtectionRepository
) {
    operator fun invoke(): Flow<Boolean> = protectionRepository.observeProtectionStatus()
}
'@

Write-File "$root\usecase\protection\ToggleProtectionModeUseCase.kt" @'
package com.sentinel.domain.usecase.protection

import com.sentinel.domain.repository.ProtectionRepository
import javax.inject.Inject

/**
 * ToggleProtectionModeUseCase
 *
 * Persists the user's intended Protection Mode state (ON/OFF).
 *
 * IMPORTANT: This use case ONLY updates persisted state - it deliberately
 * does NOT start or stop ProtectionService itself, since doing so requires
 * an Android Context, which must not leak into the domain layer. The Home
 * screen's ViewModel calls this use case AND separately issues the actual
 * service start/stop command.
 *
 * TODO(Phase 2): Once crash detection is implemented, consider whether
 *  enabling protection mode should also trigger any one-time sensor
 *  calibration logic here.
 */
class ToggleProtectionModeUseCase @Inject constructor(
    private val protectionRepository: ProtectionRepository
) {
    suspend operator fun invoke(isActive: Boolean) {
        protectionRepository.setProtectionStatus(isActive)
    }
}
'@

Write-Host ""
Write-Host "=========================================" -ForegroundColor Green
Write-Host " Module 3 (domain layer) setup complete!" -ForegroundColor Green
Write-Host " Go to Android Studio and click the sync" -ForegroundColor Green
Write-Host " banner if it appears, then Build > Make" -ForegroundColor Green
Write-Host " Project to verify everything compiles." -ForegroundColor Green
Write-Host "=========================================" -ForegroundColor Green