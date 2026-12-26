package com.sentinel.service

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Starts and stops [ProtectionService].
 *
 * Exists so ViewModels can control the service without holding an Android
 * Context. Both calls are idempotent.
 *
 * Callers must check the notification permission BEFORE [start].
 */
@Singleton
class ProtectionServiceController @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun start() {
        // Picks startForegroundService on API 26+, startService below it.
        ContextCompat.startForegroundService(context, serviceIntent())
    }

    fun stop() {
        context.stopService(serviceIntent())
    }

    private fun serviceIntent() = Intent(context, ProtectionService::class.java)
}