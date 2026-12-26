package com.sentinel.sensor

import android.util.Log
import com.sentinel.core.DispatcherProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch

/**
 * Combines accelerometer and gyroscope data into crash events.
 *
 * Detects and publishes potential crashes. ProtectionService observes these
 * events and starts the confirmation countdown.
 */
@Singleton
class CrashDetectionEngine @Inject constructor(
    private val accelerometerReader: AccelerometerReader,
    private val gyroscopeReader: GyroscopeReader,
    private val locationMonitor: LocationMonitor,
    private val dispatcherProvider: DispatcherProvider,
) {
    private val detector = CrashDetectorCore()

    private val eventsInternal = MutableSharedFlow<CrashEvent>(
        extraBufferCapacity = EVENT_BUFFER,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    val events: SharedFlow<CrashEvent> = eventsInternal.asSharedFlow()

    private var scope: CoroutineScope? = null
    private var monitoringJob: Job? = null

    @Synchronized
    fun start() {
        if (scope != null) return

        detector.reset()
        val newScope = CoroutineScope(SupervisorJob() + dispatcherProvider.default)
        scope = newScope

        accelerometerReader.start()
        gyroscopeReader.start()

        val accelerometerInput: Flow<SensorInput> =
            accelerometerReader.samples.map { SensorInput.Accelerometer(it) }
        val gyroscopeInput: Flow<SensorInput> =
            gyroscopeReader.samples.map { SensorInput.Gyroscope(it) }

        monitoringJob = newScope.launch {
            merge(accelerometerInput, gyroscopeInput).collect { input ->
                val signal = when (input) {
                    is SensorInput.Accelerometer -> detector.onAccelerometer(input.sample)
                    is SensorInput.Gyroscope -> detector.onGyroscope(input.sample)
                } ?: return@collect

                val location = locationMonitor.currentLocation()
                Log.w(
                    TAG,
                    "Potential crash: impact=${signal.impactMagnitude}, " +
                        "rotation=${signal.rotationMagnitude}, " +
                        "locationAttached=${location != null}",
                )
                eventsInternal.emit(
                    CrashEvent(
                        timestampMillis = System.currentTimeMillis(),
                        impactMagnitude = signal.impactMagnitude,
                        rotationMagnitude = signal.rotationMagnitude,
                        latitude = location?.latitude,
                        longitude = location?.longitude,
                    ),
                )
            }
        }
        Log.i(TAG, "Crash monitoring started")
    }

    @Synchronized
    fun stop() {
        monitoringJob?.cancel()
        monitoringJob = null
        scope?.cancel()
        scope = null
        accelerometerReader.stop()
        gyroscopeReader.stop()
        detector.reset()
        Log.i(TAG, "Crash monitoring stopped")
    }

    private sealed interface SensorInput {
        data class Accelerometer(val sample: AccelerometerSample) : SensorInput
        data class Gyroscope(val sample: GyroscopeSample) : SensorInput
    }

    private companion object {
        const val TAG = "CrashDetectionEngine"
        const val EVENT_BUFFER = 16
    }
}
