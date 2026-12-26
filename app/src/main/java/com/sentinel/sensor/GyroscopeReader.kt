package com.sentinel.sensor

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.SharedFlow

/**
 * Streams gyroscope readings so crash detection can tell a sudden tumble
 * from an ordinary bump.
 *
 * Devices without a gyroscope are handled gracefully: the flow stays empty
 * and high-impact events can still be detected from the accelerometer.
 */
@Singleton
class GyroscopeReader @Inject constructor(
    private val sensorManagerHelper: SensorManagerHelper
) : SensorReader {

    val samples: SharedFlow<GyroscopeSample> =
        sensorManagerHelper.gyroscopeSamples

    val isAvailable: Boolean
        get() = sensorManagerHelper.hasGyroscope

    override fun start() {
        sensorManagerHelper.startGyroscope()
    }

    override fun stop() {
        sensorManagerHelper.stopGyroscope()
    }
}
