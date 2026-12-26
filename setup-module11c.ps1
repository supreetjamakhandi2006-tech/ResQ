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

Write-SourceFile 'service\ProtectionService.kt' @'
package com.sentinel.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.sentinel.notification.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Foreground service that represents Sentinel's Protection Mode.
 *
 * PHASE 1: it ONLY keeps a persistent "Sentinel Protection Active"
 * notification on screen. It reads no sensors, tracks no location and sends
 * nothing.
 *
 * Manifest requirements (already declared):
 *  - foregroundServiceType="specialUse" with the
 *    PROPERTY_SPECIAL_USE_FGS_SUBTYPE value "personal-safety-monitoring".
 *  - FOREGROUND_SERVICE and FOREGROUND_SERVICE_SPECIAL_USE permissions.
 *
 * Start and stop it through [ProtectionServiceController], and only after
 * the notification permission has been checked (Android 13+).
 *
 * TODO(Phase 2): start sensor collection here (SensorManagerHelper,
 *  CrashDetectionEngine, TravelDetector).
 * TODO(Phase 2): add a foreground service type for location if GPS tracking
 *  is introduced; that requires its own permission and manifest entry.
 */
@AndroidEntryPoint
class ProtectionService : Service() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Must be called promptly after startForegroundService(), or Android
        // stops the app. Calling it again on a repeat start is harmless.
        startInForeground()

        // START_STICKY: if the system kills the process, it recreates the
        // service. That only happens while Protection Mode is on, because
        // turning it off stops the service explicitly.
        return START_STICKY
    }

    override fun onDestroy() {
        // TODO(Phase 2): stop sensors and release all resources here.
        super.onDestroy()
    }

    private fun startInForeground() {
        val notification = notificationHelper.buildProtectionNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            // Android 14+ requires the type to match the manifest.
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private companion object {
        const val NOTIFICATION_ID = 2001
    }
}
'@

Write-SourceFile 'service\ProtectionServiceController.kt' @'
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
'@

Write-Host "Module 11c complete. 2 files written." -ForegroundColor Green