package com.sentinel.sensor

import kotlin.math.sqrt

data class AccelerometerSample(
    val x: Float,
    val y: Float,
    val z: Float,
    val timestampNanos: Long
) {
    val magnitude: Float
        get() = sqrt(x * x + y * y + z * z)
}

data class GyroscopeSample(
    val x: Float,
    val y: Float,
    val z: Float,
    val timestampNanos: Long
) {
    val magnitude: Float
        get() = sqrt(x * x + y * y + z * z)
}

data class CrashSignal(
    val impactMagnitude: Float,
    val rotationMagnitude: Float,
    val sensorTimestampNanos: Long
)

data class LocationSnapshot(
    val latitude: Double,
    val longitude: Double,
    val fixTimeMillis: Long = 0L,
    val accuracyMeters: Float = Float.NaN,
    val speedMps: Float? = null,
    val provider: String? = null
)

data class CrashEvent(
    val timestampMillis: Long,
    val impactMagnitude: Float,
    val rotationMagnitude: Float,
    val latitude: Double? = null,
    val longitude: Double? = null
)
