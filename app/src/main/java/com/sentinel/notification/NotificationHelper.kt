package com.sentinel.notification

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.sentinel.MainActivity
import com.sentinel.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builds the app's notifications. Posting is left to the caller: the
 * foreground service hands the result to `startForeground`.
 */
@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context,
    private val channelManager: NotificationChannelManager
) {

    /**
     * The persistent "ResQ Protection Active" notification.
     *
     * Ongoing and silent. Tapping it opens the app.
     */
    fun buildProtectionNotification(): Notification {
        // Idempotent; guarantees the channel exists before we use it.
        channelManager.createChannels()

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        return NotificationCompat.Builder(context, NotificationChannelManager.CHANNEL_PROTECTION)
            .setSmallIcon(R.drawable.ic_sentinel_shield)
            .setColor(ContextCompat.getColor(context, R.color.sentinel_deep_blue))
            .setContentTitle("ResQ Protection Active")
            .setContentText("Protection Mode is on. Tap to open ResQ.")
            .setContentIntent(openAppPendingIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private companion object {
        const val REQUEST_OPEN_APP = 1001
    }
}