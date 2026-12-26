package com.sentinel.sensor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationPolicyTest {

    @Test
    fun `fresh accurate fix is usable`() {
        val snapshot = snapshot(fixTime = 10_000L, accuracy = 12f)

        assertTrue(LocationPolicy.isUsable(snapshot, nowMillis = 20_000L))
    }

    @Test
    fun `stale fix is rejected`() {
        val snapshot = snapshot(fixTime = 1_000L, accuracy = 12f)

        assertFalse(LocationPolicy.isUsable(snapshot, nowMillis = 90_000L))
    }

    @Test
    fun `future dated fix beyond skew is rejected`() {
        val snapshot = snapshot(fixTime = 30_000L, accuracy = 12f)

        assertFalse(LocationPolicy.isUsable(snapshot, nowMillis = 10_000L))
    }

    @Test
    fun `low accuracy fix is rejected`() {
        val snapshot = snapshot(fixTime = 10_000L, accuracy = 500f)

        assertFalse(LocationPolicy.isUsable(snapshot, nowMillis = 20_000L))
    }

    @Test
    fun `malformed coordinates are rejected`() {
        assertFalse(LocationPolicy.areCoordinatesUsable(Double.NaN, 72.0))
        assertFalse(LocationPolicy.areCoordinatesUsable(91.0, 72.0))
        assertFalse(LocationPolicy.areCoordinatesUsable(19.0, 181.0))
    }

    @Test
    fun `selector prefers freshest usable fix`() {
        val older = snapshot(fixTime = 15_000L, accuracy = 5f, provider = "gps")
        val newer = snapshot(fixTime = 19_000L, accuracy = 30f, provider = "network")

        assertEquals(
            newer,
            LocationPolicy.selectBest(listOf(older, newer), nowMillis = 20_000L)
        )
    }

    @Test
    fun `selector ignores stale and inaccurate fixes`() {
        val stale = snapshot(fixTime = 1_000L, accuracy = 5f)
        val inaccurate = snapshot(fixTime = 199_000L, accuracy = 500f)

        assertNull(LocationPolicy.selectBest(listOf(stale, inaccurate), nowMillis = 200_000L))
    }

    @Test
    fun `travel speed requires a usable fix`() {
        val snapshot = snapshot(fixTime = 10_000L, accuracy = 12f, speed = 8f)

        assertTrue(LocationPolicy.isTravelSpeed(snapshot, nowMillis = 20_000L))
        assertFalse(LocationPolicy.isTravelSpeed(snapshot, nowMillis = 90_000L))
    }

    @Test
    fun `travel state expires after ttl`() {
        assertTrue(LocationPolicy.isTravelFresh(10_000L, nowMillis = 40_000L))
        assertFalse(LocationPolicy.isTravelFresh(10_000L, nowMillis = 45_000L))
    }

    @Test
    fun `restored location is rejected without capture time`() {
        assertFalse(
            LocationPolicy.isRestoredLocationUsable(
                latitude = 19.0,
                longitude = 72.0,
                capturedAtMillis = null,
                nowMillis = 20_000L,
            )
        )
    }

    @Test
    fun `restored location is rejected when too old`() {
        assertFalse(
            LocationPolicy.isRestoredLocationUsable(
                latitude = 19.0,
                longitude = 72.0,
                capturedAtMillis = 1_000L,
                nowMillis = 500_000L,
            )
        )
    }

    private fun snapshot(
        fixTime: Long,
        accuracy: Float,
        speed: Float? = null,
        provider: String = "gps",
    ) = LocationSnapshot(
        latitude = 19.076,
        longitude = 72.877,
        fixTimeMillis = fixTime,
        accuracyMeters = accuracy,
        speedMps = speed,
        provider = provider,
    )
}
