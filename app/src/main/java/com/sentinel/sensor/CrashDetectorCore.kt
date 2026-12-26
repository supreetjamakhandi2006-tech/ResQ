package com.sentinel.sensor

import kotlin.math.max

/**
 * Rule-based crash detector independent of Android APIs.
 *
 * A normal impact above [impactThreshold] starts a short suspicion window.
 * The event is confirmed by significant rotation within that window, or
 * immediately by an impact above [highImpactThreshold]. A cooldown prevents
 * duplicate events from the same incident.
 */
class CrashDetectorCore(
    private val impactThreshold: Float = DEFAULT_IMPACT_THRESHOLD,
    private val highImpactThreshold: Float = DEFAULT_HIGH_IMPACT_THRESHOLD,
    private val rotationThreshold: Float = DEFAULT_ROTATION_THRESHOLD,
    private val confirmationWindowNanos: Long = DEFAULT_CONFIRMATION_WINDOW_NANOS,
    private val cooldownNanos: Long = DEFAULT_COOLDOWN_NANOS
) {
    private var suspectedSinceNanos: Long? = null
    private var suspectedImpactMagnitude = 0f
    private var suspectedRotationMagnitude = 0f
    private var lastCrashNanos: Long? = null

    @Synchronized
    fun onAccelerometer(sample: AccelerometerSample): CrashSignal? {
        val now = sample.timestampNanos
        expireSuspicionIfNeeded(now)
        if (isCoolingDown(now)) return null

        val magnitude = sample.magnitude
        if (magnitude >= highImpactThreshold) {
            return confirm(now, magnitude, suspectedRotationMagnitude)
        }
        if (magnitude >= impactThreshold) {
            suspectedSinceNanos = now
            suspectedImpactMagnitude = max(suspectedImpactMagnitude, magnitude)
            suspectedRotationMagnitude = 0f
        }
        return null
    }

    @Synchronized
    fun onGyroscope(sample: GyroscopeSample): CrashSignal? {
        val now = sample.timestampNanos
        val suspectedAt = suspectedSinceNanos ?: return null
        if (isCoolingDown(now) || now - suspectedAt > confirmationWindowNanos) {
            clearSuspicion()
            return null
        }

        val rotation = sample.magnitude
        if (rotation < rotationThreshold) return null

        suspectedRotationMagnitude = max(suspectedRotationMagnitude, rotation)
        return confirm(now, suspectedImpactMagnitude, suspectedRotationMagnitude)
    }

    @Synchronized
    fun reset() {
        clearSuspicion()
        lastCrashNanos = null
    }

    private fun expireSuspicionIfNeeded(now: Long) {
        val suspectedAt = suspectedSinceNanos ?: return
        if (now - suspectedAt > confirmationWindowNanos) clearSuspicion()
    }

    private fun isCoolingDown(now: Long): Boolean {
        val lastCrash = lastCrashNanos ?: return false
        return now - lastCrash < cooldownNanos
    }

    private fun confirm(now: Long, impact: Float, rotation: Float): CrashSignal {
        lastCrashNanos = now
        clearSuspicion()
        return CrashSignal(
            impactMagnitude = impact,
            rotationMagnitude = rotation,
            sensorTimestampNanos = now
        )
    }

    private fun clearSuspicion() {
        suspectedSinceNanos = null
        suspectedImpactMagnitude = 0f
        suspectedRotationMagnitude = 0f
    }

    private companion object {
        const val DEFAULT_IMPACT_THRESHOLD = 30f
        const val DEFAULT_HIGH_IMPACT_THRESHOLD = 50f
        const val DEFAULT_ROTATION_THRESHOLD = 2.5f
        const val DEFAULT_CONFIRMATION_WINDOW_NANOS = 1_500_000_000L
        const val DEFAULT_COOLDOWN_NANOS = 15_000_000_000L
    }
}
