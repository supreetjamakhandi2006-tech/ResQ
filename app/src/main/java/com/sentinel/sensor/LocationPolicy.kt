package com.sentinel.sensor

object LocationPolicy {
    const val MAX_FIX_AGE_MS = 60_000L
    const val MAX_FUTURE_SKEW_MS = 5_000L
    const val MAX_ACCURACY_METERS = 100f
    const val TRAVEL_SPEED_MPS = 4f
    const val TRAVEL_TTL_MS = 30_000L
    const val RESTORED_LOCATION_MAX_AGE_MS = 120_000L

    fun isUsable(snapshot: LocationSnapshot, nowMillis: Long): Boolean {
        val age = nowMillis - snapshot.fixTimeMillis
        return areCoordinatesUsable(snapshot.latitude, snapshot.longitude) &&
            snapshot.fixTimeMillis > 0L &&
            age <= MAX_FIX_AGE_MS &&
            age >= -MAX_FUTURE_SKEW_MS &&
            snapshot.accuracyMeters.isFinite() &&
            snapshot.accuracyMeters >= 0f &&
            snapshot.accuracyMeters <= MAX_ACCURACY_METERS
    }

    fun areCoordinatesUsable(latitude: Double?, longitude: Double?): Boolean =
        latitude != null && longitude != null &&
            latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 &&
            longitude in -180.0..180.0

    fun selectBest(candidates: Collection<LocationSnapshot>, nowMillis: Long): LocationSnapshot? =
        candidates.filter { isUsable(it, nowMillis) }
            .sortedWith(
                compareByDescending<LocationSnapshot> { it.fixTimeMillis }
                    .thenBy { it.accuracyMeters }
            )
            .firstOrNull()

    fun isTravelSpeed(snapshot: LocationSnapshot, nowMillis: Long): Boolean {
        val speed = snapshot.speedMps ?: return false
        return isUsable(snapshot, nowMillis) && speed.isFinite() && speed >= TRAVEL_SPEED_MPS
    }

    fun isTravelFresh(lastTravelFixTimeMillis: Long?, nowMillis: Long): Boolean {
        val last = lastTravelFixTimeMillis ?: return false
        val age = nowMillis - last
        return age in 0..TRAVEL_TTL_MS
    }

    fun isRestoredLocationUsable(
        latitude: Double?,
        longitude: Double?,
        capturedAtMillis: Long?,
        nowMillis: Long,
    ): Boolean {
        if (capturedAtMillis == null || !areCoordinatesUsable(latitude, longitude)) return false
        val age = nowMillis - capturedAtMillis
        return age in 0..RESTORED_LOCATION_MAX_AGE_MS
    }
}
