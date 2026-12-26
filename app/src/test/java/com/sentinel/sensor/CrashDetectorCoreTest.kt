package com.sentinel.sensor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CrashDetectorCoreTest {

    private val detector = CrashDetectorCore()

    @Test
    fun `stationary phone does not trigger`() {
        repeat(12) { i ->
            val t = i * 100_000_000L
            assertNull(detector.onAccelerometer(accelerometer(9.8f, t)))
            assertNull(detector.onGyroscope(gyroscope(0f, t)))
        }
    }

    @Test
    fun `walking does not trigger`() {
        repeat(30) { i ->
            val t = i * 100_000_000L
            val magnitude = if (i % 2 == 0) 12.8f else 6.8f
            val rotation = if (i % 2 == 0) 1f else -1f
            assertNull(detector.onAccelerometer(accelerometer(magnitude, t)))
            assertNull(detector.onGyroscope(gyroscope(rotation, t + 10_000_000L)))
        }
    }

    @Test
    fun `impact plus rotation triggers`() {
        assertNull(detector.onAccelerometer(accelerometer(35f, 1_000_000_000L)))
        val signal = detector.onGyroscope(gyroscope(3f, 1_100_000_000L))
        assertNotNull(signal)
        assertEquals(35f, signal!!.impactMagnitude, 0.01f)
        assertEquals(3f, signal.rotationMagnitude, 0.01f)
    }

    @Test
    fun `rotation before impact does not trigger`() {
        assertNull(detector.onGyroscope(gyroscope(5f, 500_000_000L)))
        assertNull(detector.onAccelerometer(accelerometer(35f, 1_100_000_000L)))
    }

    @Test
    fun `very high impact triggers without rotation`() {
        val signal = detector.onAccelerometer(accelerometer(55f, 1_000_000_000L))
        assertNotNull(signal)
        assertEquals(55f, signal!!.impactMagnitude, 0.01f)
        assertEquals(0f, signal.rotationMagnitude, 0.01f)
    }

    @Test
    fun `rotation outside confirmation window does not trigger`() {
        assertNull(detector.onAccelerometer(accelerometer(35f, 1_000_000_000L)))
        assertNull(detector.onGyroscope(gyroscope(3f, 3_000_000_000L)))
    }

    @Test
    fun `cooldown prevents duplicates`() {
        assertNotNull(detector.onAccelerometer(accelerometer(55f, 1_000_000_000L)))
        assertNull(detector.onAccelerometer(accelerometer(55f, 5_000_000_000L)))
        assertNotNull(detector.onAccelerometer(accelerometer(55f, 20_000_000_000L)))
    }

    @Test
    fun `reset clears state`() {
        assertNull(detector.onAccelerometer(accelerometer(35f, 1_000_000_000L)))
        detector.reset()
        assertNull(detector.onGyroscope(gyroscope(3f, 1_100_000_000L)))
    }

    @Test
    fun `normal car movement with vibration does not trigger`() {
        repeat(50) { i ->
            val t = i * 100_000_000L
            val vibration = if (i % 2 == 0) 1.8f else -1.4f
            assertNull(detector.onAccelerometer(accelerometer(9.8f + vibration, t)))
            assertNull(detector.onGyroscope(gyroscope(0.4f, t + 10_000_000L)))
        }
    }

    @Test
    fun `braking and hard turning without impact do not trigger`() {
        val accelerations = listOf(9.8f, 14f, 18f, 16f, 12f, 9.8f)
        val rotations = listOf(0.5f, 1.2f, 2.8f, 3.4f, 1.5f, 0.4f)

        accelerations.forEachIndexed { i, magnitude ->
            val t = i * 100_000_000L
            assertNull(detector.onAccelerometer(accelerometer(magnitude, t)))
            assertNull(detector.onGyroscope(gyroscope(rotations[i], t + 20_000_000L)))
        }
    }

    @Test
    fun `road bumps below impact threshold do not trigger`() {
        val bumps = listOf(9.8f, 24f, 29.9f, 22f, 9.8f)

        bumps.forEachIndexed { i, magnitude ->
            val t = i * 80_000_000L
            assertNull(detector.onAccelerometer(accelerometer(magnitude, t)))
            assertNull(detector.onGyroscope(gyroscope(2.9f, t + 15_000_000L)))
        }
    }

    @Test
    fun `picking up and rotating phone without impact does not trigger`() {
        assertNull(detector.onAccelerometer(accelerometer(9.8f, 1_000_000_000L)))
        assertNull(detector.onGyroscope(gyroscope(3.2f, 1_050_000_000L)))
        assertNull(detector.onAccelerometer(accelerometer(16f, 1_100_000_000L)))
        assertNull(detector.onGyroscope(gyroscope(4f, 1_150_000_000L)))
        assertNull(detector.onAccelerometer(accelerometer(12f, 1_200_000_000L)))
    }

    @Test
    fun `exact thresholds confirm a possible crash`() {
        assertNull(detector.onAccelerometer(accelerometer(30f, 1_000_000_000L)))
        val signal = detector.onGyroscope(gyroscope(2.5f, 1_050_000_000L))

        assertNotNull(signal)
        assertEquals(30f, signal!!.impactMagnitude, 0.01f)
        assertEquals(2.5f, signal.rotationMagnitude, 0.01f)
    }

    @Test
    fun `rotation at exact confirmation window boundary is accepted`() {
        assertNull(detector.onAccelerometer(accelerometer(35f, 1_000_000_000L)))
        assertNotNull(detector.onGyroscope(gyroscope(3f, 2_500_000_000L)))
    }

    @Test
    fun `new event at exact cooldown boundary is accepted`() {
        assertNotNull(detector.onAccelerometer(accelerometer(55f, 1_000_000_000L)))
        assertNull(detector.onAccelerometer(accelerometer(55f, 15_000_000_000L)))
        assertNotNull(detector.onAccelerometer(accelerometer(55f, 16_000_000_000L)))
    }

    @Test
    fun `repeated moderate impacts keep the larger impact magnitude`() {
        assertNull(detector.onAccelerometer(accelerometer(35f, 1_000_000_000L)))
        assertNull(detector.onAccelerometer(accelerometer(40f, 1_200_000_000L)))
        val signal = detector.onGyroscope(gyroscope(3f, 1_300_000_000L))

        assertNotNull(signal)
        assertEquals(40f, signal!!.impactMagnitude, 0.01f)
    }

    private fun accelerometer(magnitude: Float, timestampNanos: Long) =
        AccelerometerSample(x = 0f, y = magnitude, z = 0f, timestampNanos = timestampNanos)

    private fun gyroscope(yRotation: Float, timestampNanos: Long) =
        GyroscopeSample(x = 0f, y = yRotation, z = 0f, timestampNanos = timestampNanos)
}
