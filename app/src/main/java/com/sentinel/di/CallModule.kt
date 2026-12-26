package com.sentinel.di

import com.sentinel.data.call.AndroidEmergencyCallSender
import com.sentinel.domain.call.EmergencyCallSender
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CallModule {

    @Binds
    @Singleton
    abstract fun bindEmergencyCallSender(
        impl: AndroidEmergencyCallSender
    ): EmergencyCallSender
}
