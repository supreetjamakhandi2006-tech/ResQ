$rel = "app\src\main\java\com\sentinel\sensor"
New-Item -ItemType Directory -Force -Path $rel | Out-Null
$dir = (Resolve-Path $rel).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)

$reader = @'
package com.sentinel.sensor

/**
 * Common lifecycle for any hardware sensor source, so the detection engines
 * can start and stop their inputs without knowing which sensor they are.
 */
interface SensorReader {
    /** Begin delivering readings. */
    fun start()

    /** Stop delivering readings and release resources. */
    fun stop()
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "SensorReader.kt"), $reader, $utf8)

$helper = @'
package com.sentinel.sensor

import javax.inject.Inject
import javax.inject.Singleton

/**
 * SensorManagerHelper
 *
 * Single place that talks to Android's SensorManager, so the individual
 * readers never touch framework sensor APIs directly.
 *
 * PHASE 1: stub. Nothing reads any sensor yet.
 *
 * TODO(Phase 2): inject @ApplicationContext and obtain SensorManager.
 * TODO(Phase 2): report which sensors the device actually has.
 * TODO(Phase 2): register and unregister listeners with a chosen sampling rate.
 */
@Singleton
class SensorManagerHelper @Inject constructor() {

    /** TODO(Phase 2): register sensor listeners. */
    fun registerListeners() {}

    /** TODO(Phase 2): unregister every listener so the battery is not drained. */
    fun unregisterListeners() {}
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "SensorManagerHelper.kt"), $helper, $utf8)

$accel = @'
package com.sentinel.sensor

import javax.inject.Inject
import javax.inject.Singleton

/**
 * AccelerometerReader
 *
 * Will stream acceleration readings to the crash-detection engine.
 *
 * PHASE 1: stub. It does not read the accelerometer.
 *
 * TODO(Phase 2): register through SensorManagerHelper and expose readings
 *  as a Flow of (x, y, z) samples.
 * TODO(Phase 2): choose a sampling rate that balances accuracy and battery.
 */
@Singleton
class AccelerometerReader @Inject constructor() : SensorReader {

    override fun start() {
        // TODO(Phase 2): begin accelerometer updates.
    }

    override fun stop() {
        // TODO(Phase 2): stop accelerometer updates.
    }
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "AccelerometerReader.kt"), $accel, $utf8)

$gyro = @'
package com.sentinel.sensor

import javax.inject.Inject
import javax.inject.Singleton

/**
 * GyroscopeReader
 *
 * Will stream rotation readings so crash detection can tell a sudden
 * tumble from an ordinary bump.
 *
 * PHASE 1: stub. It does not read the gyroscope.
 *
 * TODO(Phase 2): register through SensorManagerHelper and expose readings
 *  as a Flow of angular-velocity samples.
 * TODO(Phase 2): handle devices without a gyroscope gracefully.
 */
@Singleton
class GyroscopeReader @Inject constructor() : SensorReader {

    override fun start() {
        // TODO(Phase 2): begin gyroscope updates.
    }

    override fun stop() {
        // TODO(Phase 2): stop gyroscope updates.
    }
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "GyroscopeReader.kt"), $gyro, $utf8)

$crash = @'
package com.sentinel.sensor

import javax.inject.Inject
import javax.inject.Singleton

/**
 * CrashDetectionEngine
 *
 * Will combine accelerometer and gyroscope data to recognise a likely
 * vehicle crash and then trigger the emergency flow.
 *
 * PHASE 1: stub. It detects nothing and triggers nothing.
 *
 * TODO(Phase 2): define impact thresholds and a short confirmation window.
 * TODO(Phase 2): add a cancel countdown so false alarms never reach contacts.
 * TODO(Phase 2): hand a confirmed event to EmergencyNotificationManager.
 * TODO(Phase 2): run it from ProtectionService while Protection Mode is ON.
 */
@Singleton
class CrashDetectionEngine @Inject constructor() {

    /** TODO(Phase 2): start listening to the sensor readers. */
    fun start() {}

    /** TODO(Phase 2): stop listening and discard any pending analysis. */
    fun stop() {}
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "CrashDetectionEngine.kt"), $crash, $utf8)

$travel = @'
package com.sentinel.sensor

import javax.inject.Inject
import javax.inject.Singleton

/**
 * TravelDetector
 *
 * Will notice when the user is travelling (for example driving), so crash
 * detection can be sensitive only when it matters.
 *
 * PHASE 1: stub. No location or activity data is collected.
 *
 * TODO(Phase 2): use Activity Recognition and/or location, only after the
 *  user has granted AppPermission.ACTIVITY_RECOGNITION or LOCATION.
 * TODO(Phase 2): if GPS is used in the foreground service, add the
 *  "location" foregroundServiceType and its permission to the manifest.
 */
@Singleton
class TravelDetector @Inject constructor() {

    /** TODO(Phase 2): begin travel detection. */
    fun start() {}

    /** TODO(Phase 2): stop travel detection. */
    fun stop() {}
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "TravelDetector.kt"), $travel, $utf8)

Write-Host "Module 13a done: 6 sensor stub files created." -ForegroundColor Green