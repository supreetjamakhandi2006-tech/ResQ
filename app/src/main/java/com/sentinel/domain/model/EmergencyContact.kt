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