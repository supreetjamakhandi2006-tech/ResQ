package com.sentinel.sensor

import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.util.Log
import com.sentinel.permissions.AppPermission
import com.sentinel.permissions.PermissionManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Owns Android's LocationManager while Protection Mode is running.
 *
 * Updates are requested only when the user has granted location permission,
 * and are always removed again when the service stops. Coordinates are kept
 * in memory only long enough to attach them to a crash incident; they are
 * never written to logcat.
 */
@Singleton
class LocationMonitor @Inject constructor(
    @ApplicationContext context: Context,
    private val permissionManager: PermissionManager,
) {
    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val isTravelingInternal = MutableStateFlow(false)
    val isTraveling: StateFlow<Boolean> = isTravelingInternal.asStateFlow()

    @Volatile
    private var latestLocation: LocationSnapshot? = null

    private val snapshotsByProvider = mutableMapOf<String, LocationSnapshot>()
    private var lastTravelFixTimeMillis: Long? = null
    private var activeClients = 0
    private var receivingUpdates = false

    private val locationListener = object : LocationListener {
        @Synchronized
        override fun onLocationChanged(location: Location) {
            val now = System.currentTimeMillis()
            val snapshot = location.toSnapshot()
            val provider = snapshot.provider ?: LocationManager.GPS_PROVIDER
            if (!LocationPolicy.isUsable(snapshot, now)) {
                Log.w(TAG, "Ignoring unusable location fix")
                return
            }

            snapshotsByProvider[provider] = snapshot
            refreshDerivedState(now)
            Log.i(TAG, "Location fix received (coordinates withheld)")
        }

        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        @Synchronized
        override fun onProviderDisabled(provider: String) {
            snapshotsByProvider.remove(provider)
            refreshDerivedState(System.currentTimeMillis())
        }
    }

    /** Adds one consumer. Location updates are active while any consumer is present. */
    @Synchronized
    fun start() {
        activeClients++
        if (receivingUpdates || locationManager == null) return
        if (!permissionManager.isGranted(AppPermission.LOCATION)) {
            clearState()
            Log.w(TAG, "Location permission not granted; crash alerts will have no coordinates")
            return
        }

        seedLastKnownLocations()
        val gps = registerProvider(LocationManager.GPS_PROVIDER)
        val network = registerProvider(LocationManager.NETWORK_PROVIDER)
        receivingUpdates = gps || network
        if (receivingUpdates) {
            Log.i(TAG, "Location updates started (gps=$gps, network=$network)")
        } else {
            Log.w(TAG, "No usable location provider")
        }
    }

    /** Removes one consumer. Updates stop when the last consumer is gone. */
    @Synchronized
    fun stop() {
        if (activeClients == 0) return
        activeClients--
        if (activeClients > 0) return

        if (receivingUpdates) {
            locationManager?.removeUpdates(locationListener)
            receivingUpdates = false
        }
        clearState()
        Log.i(TAG, "Location updates stopped")
    }

    /** Re-reads permission and provider availability without restarting the service. */
    @Synchronized
    fun refresh() {
        if (activeClients == 0) return
        if (!permissionManager.isGranted(AppPermission.LOCATION)) {
            if (receivingUpdates) {
                locationManager?.removeUpdates(locationListener)
                receivingUpdates = false
            }
            clearState()
            Log.w(TAG, "Location permission revoked; crash alerts will have no coordinates")
            return
        }
        if (receivingUpdates) return

        seedLastKnownLocations()
        val gps = registerProvider(LocationManager.GPS_PROVIDER)
        val network = registerProvider(LocationManager.NETWORK_PROVIDER)
        receivingUpdates = gps || network
        Log.i(TAG, "Location monitoring refreshed (gps=$gps, network=$network)")
    }

    /** Returns a fresh, usable fix, or null when location was unavailable. */
    @Synchronized
    fun currentLocation(): LocationSnapshot? {
        if (!permissionManager.isGranted(AppPermission.LOCATION)) {
            clearState()
            return null
        }
        val now = System.currentTimeMillis()
        val current = latestLocation ?: return null
        if (!LocationPolicy.isUsable(current, now)) {
            clearState()
            return null
        }
        return current
    }

    private fun seedLastKnownLocations() {
        val now = System.currentTimeMillis()
        val candidates = listOfNotNull(
            lastKnownLocation(LocationManager.GPS_PROVIDER),
            lastKnownLocation(LocationManager.NETWORK_PROVIDER),
        )
        snapshotsByProvider.clear()
        candidates.forEach { snapshot ->
            snapshotsByProvider[snapshot.provider ?: LocationManager.GPS_PROVIDER] = snapshot
        }
        refreshDerivedState(now)
    }

    private fun lastKnownLocation(provider: String): LocationSnapshot? = try {
        locationManager?.getLastKnownLocation(provider)?.toSnapshot(provider)
    } catch (_: SecurityException) {
        Log.w(TAG, "Last known location unavailable for $provider")
        null
    }

    private fun refreshDerivedState(nowMillis: Long) {
        val best = LocationPolicy.selectBest(snapshotsByProvider.values, nowMillis)
        latestLocation = best
        if (best == null) {
            lastTravelFixTimeMillis = null
        } else if (LocationPolicy.isTravelSpeed(best, nowMillis)) {
            lastTravelFixTimeMillis = best.fixTimeMillis
        }

        val traveling = LocationPolicy.isTravelFresh(lastTravelFixTimeMillis, nowMillis)
        if (isTravelingInternal.value != traveling) {
            isTravelingInternal.value = traveling
            Log.i(TAG, "Travel state changed: traveling=$traveling")
        }
    }

    private fun clearState() {
        snapshotsByProvider.clear()
        latestLocation = null
        lastTravelFixTimeMillis = null
        isTravelingInternal.value = false
    }

    private fun registerProvider(provider: String): Boolean {
        val manager = locationManager ?: return false
        if (!manager.allProviders.contains(provider) || !manager.isProviderEnabled(provider)) {
            return false
        }
        return try {
            manager.requestLocationUpdates(
                provider,
                MIN_UPDATE_INTERVAL_MS,
                MIN_UPDATE_DISTANCE_M,
                locationListener,
            )
            true
        } catch (_: SecurityException) {
            Log.w(TAG, "Could not register $provider location updates")
            false
        }
    }

    private fun Location.toSnapshot(
        fallbackProvider: String = provider ?: LocationManager.GPS_PROVIDER,
    ) = LocationSnapshot(
        latitude = latitude,
        longitude = longitude,
        fixTimeMillis = time,
        accuracyMeters = if (hasAccuracy()) accuracy else Float.NaN,
        speedMps = if (hasSpeed()) speed else null,
        provider = fallbackProvider,
    )

    private companion object {
        const val TAG = "LocationMonitor"
        const val MIN_UPDATE_INTERVAL_MS = 1_000L
        const val MIN_UPDATE_DISTANCE_M = 0f
    }
}
