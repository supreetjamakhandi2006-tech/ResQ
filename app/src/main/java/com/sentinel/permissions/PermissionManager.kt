package com.sentinel.permissions

import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Answers "do we currently hold this permission?" for any [AppPermission].
 *
 * It only CHECKS. Showing the system dialog needs an Activity, so requesting
 * is done in the UI with `rememberPermissionRequester`.
 */
@Singleton
class PermissionManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun isGranted(permission: AppPermission): Boolean {
        val grants = permission.runtimePermissions.associateWith { name ->
            ContextCompat.checkSelfPermission(context, name) == PackageManager.PERMISSION_GRANTED
        }
        return permission.isSatisfiedBy(grants)
    }
}