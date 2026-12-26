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