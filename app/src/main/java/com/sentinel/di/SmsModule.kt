package com.sentinel.di

import com.sentinel.data.sms.AndroidEmergencySmsSender
import com.sentinel.domain.sms.EmergencySmsSender
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class SmsModule {

    @Binds
    @Singleton
    abstract fun bindEmergencySmsSender(
        impl: AndroidEmergencySmsSender
    ): EmergencySmsSender
}
