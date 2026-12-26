package com.sentinel.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Owns every notification channel the app uses.
 *
 * Channels exist only on Android 8.0 (API 26) and above. On API 23-25 there
 * is nothing to create, so [createChannels] returns immediately.
 *
 * Creating an existing channel is a no-op, so this is safe to call as often
 * as needed. Channel settings can only be changed by the user after first
 * creation, so choose importance levels carefully.
 */
@Singleton
class NotificationChannelManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val protectionChannel = NotificationChannel(
            CHANNEL_PROTECTION,
            "Protection status",
            // LOW: always visible, but silent. A persistent status
            // notification must never make a sound.
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Shown while ResQ Protection Mode is running."
            setShowBadge(false)
        }

        val emergencyChannel = NotificationChannel(
            CHANNEL_EMERGENCY,
            "Emergency alerts",
            // HIGH: the confirmation countdown must be visible immediately
            // and may sound/vibrate. It is never used for routine updates.
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Possible crash confirmations and emergency notifications."
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 500L, 250L, 500L)
            setShowBadge(true)
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(protectionChannel)
        manager.createNotificationChannel(emergencyChannel)
    }

    companion object {
        const val CHANNEL_PROTECTION = "protection_status"
        const val CHANNEL_EMERGENCY = "emergency_alerts"
    }
}