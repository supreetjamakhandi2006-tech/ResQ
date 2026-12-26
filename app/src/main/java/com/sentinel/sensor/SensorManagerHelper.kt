package com.sentinel.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Single place that talks to Android's SensorManager.
 *
 * Listeners are registered only while Protection Mode is running and are
 * always unregistered again, so the app does not drain the battery in the
 * background.
 */
@Singleton
class SensorManagerHelper @Inject constructor(
    @ApplicationContext context: Context,
) {
    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val accelerometer =
        sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope =
        sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    val hasAccelerometer: Boolean = accelerometer != null
    val hasGyroscope: Boolean = gyroscope != null

    private val accelerometerSamplesInternal = MutableSharedFlow<AccelerometerSample>(
        extraBufferCapacity = SAMPLE_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val accelerometerSamples: SharedFlow<AccelerometerSample> =
        accelerometerSamplesInternal.asSharedFlow()

    private val gyroscopeSamplesInternal = MutableSharedFlow<GyroscopeSample>(
        extraBufferCapacity = SAMPLE_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val gyroscopeSamples: SharedFlow<GyroscopeSample> =
        gyroscopeSamplesInternal.asSharedFlow()

    private val accelerometerListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.values.size < 3) return
            accelerometerSamplesInternal.tryEmit(
                AccelerometerSample(
                    x = event.values[0],
                    y = event.values[1],
                    z = event.values[2],
                    timestampNanos = event.timestamp,
                ),
            )
            recordAccelerometerSample(event.values[0], event.values[1], event.values[2])
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val gyroscopeListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.values.size < 3) return
            gyroscopeSamplesInternal.tryEmit(
                GyroscopeSample(
                    x = event.values[0],
                    y = event.values[1],
                    z = event.values[2],
                    timestampNanos = event.timestamp,
                ),
            )
            recordGyroscopeSample(event.values[0], event.values[1], event.values[2])
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private var accelerometerRegistered = false
    private var gyroscopeRegistered = false
    private var accelerometerSampleCount = 0L
    private var gyroscopeSampleCount = 0L

    @Synchronized
    fun startAccelerometer(): Boolean {
        if (accelerometerRegistered) return true
        val manager = sensorManager
        if (manager == null) {
            Log.w(TAG, "SensorManager unavailable; accelerometer not registered")
            return false
        }
        val sensor = accelerometer
        if (sensor == null) {
            Log.w(TAG, "No accelerometer; crash monitoring will skip it")
            return false
        }
        accelerometerRegistered = manager.registerListener(
            accelerometerListener,
            sensor,
            SensorManager.SENSOR_DELAY_GAME,
        )
        if (accelerometerRegistered) accelerometerSampleCount = 0L
        Log.i(TAG, "Accelerometer registered=$accelerometerRegistered")
        return accelerometerRegistered
    }

    @Synchronized
    fun stopAccelerometer() {
        if (!accelerometerRegistered) return
        sensorManager?.unregisterListener(accelerometerListener)
        accelerometerRegistered = false
        Log.i(TAG, "Accelerometer unregistered")
    }

    @Synchronized
    fun startGyroscope(): Boolean {
        if (gyroscopeRegistered) return true
        val manager = sensorManager
        if (manager == null) {
            Log.w(TAG, "SensorManager unavailable; gyroscope not registered")
            return false
        }
        val sensor = gyroscope
        if (sensor == null) {
            Log.w(TAG, "No gyroscope; high-impact fallback still available")
            return false
        }
        gyroscopeRegistered = manager.registerListener(
            gyroscopeListener,
            sensor,
            SensorManager.SENSOR_DELAY_GAME,
        )
        if (gyroscopeRegistered) gyroscopeSampleCount = 0L
        Log.i(TAG, "Gyroscope registered=$gyroscopeRegistered")
        return gyroscopeRegistered
    }

    @Synchronized
    fun stopGyroscope() {
        if (!gyroscopeRegistered) return
        sensorManager?.unregisterListener(gyroscopeListener)
        gyroscopeRegistered = false
        Log.i(TAG, "Gyroscope unregistered")
    }

    private fun recordAccelerometerSample(x: Float, y: Float, z: Float) {
        val count = ++accelerometerSampleCount
        if ((count % SAMPLE_LOG_INTERVAL) == 0L) {
            val magnitude = sqrt(x * x + y * y + z * z)
            Log.i(TAG, "Accelerometer samples=$count, latestMagnitude=$magnitude")
        }
    }

    private fun recordGyroscopeSample(x: Float, y: Float, z: Float) {
        val count = ++gyroscopeSampleCount
        if ((count % SAMPLE_LOG_INTERVAL) == 0L) {
            val magnitude = sqrt(x * x + y * y + z * z)
            Log.i(TAG, "Gyroscope samples=$count, latestMagnitude=$magnitude")
        }
    }

    private companion object {
        const val TAG = "SensorManagerHelper"
        const val SAMPLE_BUFFER = 64
        const val SAMPLE_LOG_INTERVAL = 200L
    }
}
