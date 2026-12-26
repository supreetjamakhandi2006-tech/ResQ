package com.sentinel.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.sentinel.data.local.dao.EmergencyAlertDao
import com.sentinel.data.local.dao.EmergencyContactDao
import com.sentinel.data.local.dao.UserDao
import com.sentinel.data.local.entity.EmergencyAlertEntity
import com.sentinel.data.local.entity.EmergencyContactEntity
import com.sentinel.data.local.entity.UserEntity

/**
 * Single Room database for Sentinel.
 *
 * The instance is created and scoped as a singleton by Hilt (see the `di`
 * package); never construct it manually.
 *
 * Schema versioning:
 *  - Any change to an entity requires bumping [version] and supplying a
 *    `Migration`. Do NOT use destructive migration: users' contacts and
 *    accounts must survive app updates.
 *  - Exported schema JSON lives in `app/schemas`; keep it in version control
 *    so migrations can be verified.
 */
@Database(
    entities = [
        UserEntity::class,
        EmergencyContactEntity::class,
        EmergencyAlertEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class SentinelDatabase : RoomDatabase() {

    abstract fun userDao(): UserDao

    abstract fun emergencyContactDao(): EmergencyContactDao

    abstract fun emergencyAlertDao(): EmergencyAlertDao

    companion object {
        const val DATABASE_NAME = "sentinel.db"
    }
}