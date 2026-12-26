package com.sentinel.di

import android.content.Context
import androidx.room.Room
import com.sentinel.data.local.dao.EmergencyAlertDao
import com.sentinel.data.local.dao.EmergencyContactDao
import com.sentinel.data.local.dao.UserDao
import com.sentinel.data.local.database.MIGRATION_1_2
import com.sentinel.data.local.database.SentinelDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Provides the Room database and its DAOs.
 *
 * Deliberately NO fallbackToDestructiveMigration(): a schema change without
 * a proper Migration must fail loudly instead of deleting user data.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSentinelDatabase(
        @ApplicationContext context: Context
    ): SentinelDatabase = Room.databaseBuilder(
        context,
        SentinelDatabase::class.java,
        SentinelDatabase.DATABASE_NAME
    )
        .addMigrations(MIGRATION_1_2)
        .build()

    @Provides
    fun provideUserDao(database: SentinelDatabase): UserDao = database.userDao()

    @Provides
    fun provideEmergencyContactDao(database: SentinelDatabase): EmergencyContactDao =
        database.emergencyContactDao()

    @Provides
    fun provideEmergencyAlertDao(database: SentinelDatabase): EmergencyAlertDao =
        database.emergencyAlertDao()
}