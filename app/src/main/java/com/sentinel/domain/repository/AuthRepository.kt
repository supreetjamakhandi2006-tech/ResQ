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