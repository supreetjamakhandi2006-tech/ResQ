package com.sentinel.sensor

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.SharedFlow

/**
 * Streams accelerometer readings to the crash-detection engine.
 *
 * The sensor is registered through [SensorManagerHelper] and only while
 * Protection Mode is running.
 */
@Singleton
class AccelerometerReader @Inject constructor(
    private val sensorManagerHelper: SensorManagerHelper
) : SensorReader {

    val samples: SharedFlow<AccelerometerSample> =
        sensorManagerHelper.accelerometerSamples

    val isAvailable: Boolean
        get() = sensorManagerHelper.hasAccelerometer

    override fun start() {
        sensorManagerHelper.startAccelerometer()
    }

    override fun stop() {
        sensorManagerHelper.stopAccelerometer()
    }
}
