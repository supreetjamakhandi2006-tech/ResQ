package com.sentinel.data.mapper

import com.sentinel.data.local.entity.EmergencyContactEntity
import com.sentinel.domain.model.EmergencyContact

fun EmergencyContactEntity.toDomain(): EmergencyContact = EmergencyContact(
    id = id,
    name = name,
    phoneNumber = phoneNumber,
    relationship = relationship
)

fun EmergencyContact.toEntity(userId: Long): EmergencyContactEntity = EmergencyContactEntity(
    id = id,
    userId = userId,
    name = name,
    phoneNumber = phoneNumber,
    relationship = relationship
)

fun List<EmergencyContactEntity>.toDomain(): List<EmergencyContact> = map { it.toDomain() }