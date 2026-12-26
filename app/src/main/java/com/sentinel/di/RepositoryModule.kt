package com.sentinel.di

import com.sentinel.data.repository.AuthRepositoryImpl
import com.sentinel.data.repository.AlertSyncRepositoryImpl
import com.sentinel.data.repository.AutoCallSettingsRepositoryImpl
import com.sentinel.data.repository.ContactRepositoryImpl
import com.sentinel.data.repository.EmergencyAlertRepositoryImpl
import com.sentinel.data.repository.ProtectionRepositoryImpl
import com.sentinel.domain.repository.AuthRepository
import com.sentinel.domain.repository.AlertSyncRepository
import com.sentinel.domain.repository.AutoCallSettingsRepository
import com.sentinel.domain.repository.ContactRepository
import com.sentinel.domain.repository.EmergencyAlertRepository
import com.sentinel.domain.repository.ProtectionRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Binds each domain repository interface to its implementation.
 *
 * This is the ONLY place that decides which implementation the app uses.
 * To move to a FastAPI backend, change the binding here; use cases,
 * ViewModels and screens need no changes.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(impl: AuthRepositoryImpl): AuthRepository

    @Binds
    @Singleton
    abstract fun bindContactRepository(impl: ContactRepositoryImpl): ContactRepository

    @Binds
    @Singleton
    abstract fun bindProtectionRepository(impl: ProtectionRepositoryImpl): ProtectionRepository

    @Binds
    @Singleton
    abstract fun bindEmergencyAlertRepository(
        impl: EmergencyAlertRepositoryImpl
    ): EmergencyAlertRepository

    @Binds
    @Singleton
    abstract fun bindAlertSyncRepository(
        impl: AlertSyncRepositoryImpl
    ): AlertSyncRepository

    @Binds
    @Singleton
    abstract fun bindAutoCallSettingsRepository(
        impl: AutoCallSettingsRepositoryImpl
    ): AutoCallSettingsRepository
}