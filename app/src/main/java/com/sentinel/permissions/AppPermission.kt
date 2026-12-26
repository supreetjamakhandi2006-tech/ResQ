package com.sentinel.permissions

import android.Manifest
import android.os.Build

/**
 * The runtime permissions Sentinel cares about, with the Android-version
 * rules for each in ONE place.
 *
 * All are also declared in the manifest. Declaring does not grant:
 * these must still be requested at the moment they are needed, never at
 * app launch.
 */
enum class AppPermission {

    /** POST_NOTIFICATIONS: a runtime permission only on Android 13+ (API 33). */
    NOTIFICATIONS,

    /** Fine or coarse location. Runtime permission on API 23+. */
    LOCATION,

    /**
     * SEND_SMS: required for real delivery after an unconfirmed crash.
     * Runtime permission on API 23+.
     */
    SMS,

    CALL_PHONE;

    /**
     * Manifest permission strings that must be requested at runtime on this
     * device. Empty when no runtime prompt applies (older Android versions).
     */
    val runtimePermissions: Array<String>
        get() = when (this) {
            NOTIFICATIONS ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    emptyArray()
                }

            LOCATION -> arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )

            SMS -> arrayOf(Manifest.permission.SEND_SMS)

            CALL_PHONE -> arrayOf(Manifest.permission.CALL_PHONE)
        }

    /**
     * Whether the given grant results satisfy this permission.
     *
     * Location needs only ONE of fine/coarse (Android 12+ lets users choose
     * approximate); every other permission needs all of its strings.
     * Both [com.sentinel.permissions.PermissionManager] and the Compose
     * request helper use this, so the rule lives in a single place.
     */
    fun isSatisfiedBy(grants: Map<String, Boolean>): Boolean {
        val required = runtimePermissions
        if (required.isEmpty()) return true
        return when (this) {
            LOCATION -> required.any { grants[it] == true }
            else -> required.all { grants[it] == true }
        }
    }
}