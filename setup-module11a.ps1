$ErrorActionPreference = 'Stop'
$root = if ($PSScriptRoot) { $PSScriptRoot } else { (Get-Location).Path }
$base = Join-Path $root 'app\src\main\java\com\sentinel'
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

function Write-SourceFile {
    param([string]$RelativePath, [string]$Content)
    $fullPath = Join-Path $base $RelativePath
    $dir = Split-Path $fullPath -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    [System.IO.File]::WriteAllText($fullPath, ($Content -replace "`r`n", "`n"), $utf8NoBom)
    Write-Host "  wrote $RelativePath"
}

Write-SourceFile 'notification\NotificationChannelManager.kt' @'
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
            description = "Shown while Sentinel Protection Mode is running."
            setShowBadge(false)
        }

        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(protectionChannel)

        // TODO(Phase 2): add a high-importance channel for emergency alerts.
    }

    companion object {
        const val CHANNEL_PROTECTION = "protection_status"
    }
}
'@

Write-SourceFile 'notification\NotificationHelper.kt' @'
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
     * The persistent "Sentinel Protection Active" notification.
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
            .setContentTitle("Sentinel Protection Active")
            .setContentText("Protection Mode is on. Tap to open Sentinel.")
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
'@

Write-SourceFile 'notification\EmergencyNotificationManager.kt' @'
package com.sentinel.notification

import javax.inject.Inject
import javax.inject.Singleton

/**
 * STUB. Will own emergency-related notifications in a future phase.
 *
 * PHASE 1: intentionally contains no logic. Nothing in the app calls it,
 * and it sends no notifications or messages to anyone.
 *
 * TODO(Phase 2): show a high-priority "Are you OK?" countdown notification
 *  when an incident is suspected, with Cancel and Send-now actions.
 * TODO(Phase 2): notify the user when alerts were sent to their contacts.
 * TODO(Phase 2): add a high-importance channel in [NotificationChannelManager].
 */
@Singleton
class EmergencyNotificationManager @Inject constructor()
'@

Write-Host "Module 11a complete. 3 files written." -ForegroundColor Green