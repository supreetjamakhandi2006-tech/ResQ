package com.sentinel.data.mapper

import com.sentinel.data.local.entity.UserEntity
import com.sentinel.domain.model.User

/**
 * Maps a persisted user to the domain model.
 *
 * Intentionally one-directional: the password hash and salt are dropped here
 * so credentials can never reach the domain or UI layers. Creating a
 * [UserEntity] is the responsibility of the repository, because it requires
 * hashing the password.
 */
fun UserEntity.toDomain(): User = User(
    id = id,
    fullName = fullName,
    email = email,
    phoneNumber = phoneNumber
)