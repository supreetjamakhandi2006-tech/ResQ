package com.sentinel.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import com.sentinel.notification.EmergencyCountdownManager
import com.sentinel.permissions.AppPermission
import com.sentinel.permissions.PermissionManager
import com.sentinel.notification.NotificationHelper
import com.sentinel.sensor.CrashDetectionEngine
import com.sentinel.sensor.LocationMonitor
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

/**
 * Foreground service that represents Sentinel's Protection Mode.
 *
 * Keeps a persistent "Sentinel Protection Active" notification, runs
 * accelerometer/gyroscope crash monitoring, and starts the confirmation
 * countdown when a possible crash is detected. Once the countdown expires,
 * the alert is texted to every saved emergency contact and recorded in the
 * incident history. Location is captured while this service runs, but only
 * if the user has granted location permission.
 *
 * Manifest requirements (already declared):
 *  - foregroundServiceType="specialUse|location" with the
 *    PROPERTY_SPECIAL_USE_FGS_SUBTYPE value "personal-safety-monitoring".
 *  - FOREGROUND_SERVICE, FOREGROUND_SERVICE_SPECIAL_USE and
 *    FOREGROUND_SERVICE_LOCATION permissions.
 *
 * Start and stop it through [ProtectionServiceController], and only after
 * the notification permission has been checked (Android 13+).
 *
 * The location foreground service type is declared in the manifest and is
 * passed to startForeground() on Android 14+ only while location permission
 * is granted, so monitoring still works when the user denies location.
 */
@AndroidEntryPoint
class ProtectionService : Service() {

    @Inject
    lateinit var notificationHelper: NotificationHelper

    @Inject
    lateinit var crashDetectionEngine: CrashDetectionEngine

    @Inject
    lateinit var emergencyCountdownManager: EmergencyCountdownManager

    @Inject
    lateinit var locationMonitor: LocationMonitor

    @Inject
    lateinit var permissionManager: PermissionManager

    private var crashEventsScope: CoroutineScope? = null
    private var crashEventsJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        locationMonitor.start()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Must be called promptly after startForegroundService(), or Android
        // stops the app. Calling it again on a repeat start is harmless.
        startInForeground()

        locationMonitor.refresh()
        observeCrashEvents()
        crashDetectionEngine.start()

        // START_STICKY: if the system kills the process, it recreates the
        // service. That only happens while Protection Mode is on, because
        // turning it off stops the service explicitly.
        return START_STICKY
    }

    override fun onDestroy() {
        crashEventsJob?.cancel()
        crashEventsJob = null
        crashEventsScope?.cancel()
        crashEventsScope = null
        crashDetectionEngine.stop()
        locationMonitor.stop()
        super.onDestroy()
    }

    private fun observeCrashEvents() {
        if (crashEventsJob?.isActive == true) return

        val newScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        crashEventsScope = newScope
        crashEventsJob = newScope.launch {
            crashDetectionEngine.events.collect { event ->
                Log.w(
                    TAG,
                    "Confirmed crash event (impact=${event.impactMagnitude}, " +
                        "rotation=${event.rotationMagnitude}, " +
                        "locationAttached=${event.latitude != null}); starting countdown"
                )
                emergencyCountdownManager.startCountdown(
                    latitude = event.latitude,
                    longitude = event.longitude,
                    locationCapturedAtMillis = event.timestampMillis,
                )
            }
        }
    }

    private fun startInForeground() {
        val notification = notificationHelper.buildProtectionNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            if (permissionManager.isGranted(AppPermission.LOCATION)) {
                type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION
            }
            startForeground(NOTIFICATION_ID, notification, type)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private companion object {
        const val NOTIFICATION_ID = 2001
        const val TAG = "ProtectionService"
    }
}