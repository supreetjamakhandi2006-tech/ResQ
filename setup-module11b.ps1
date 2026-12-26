$ErrorActionPreference = 'Stop'
$root = if ($PSScriptRoot) { $PSScriptRoot } else { (Get-Location).Path }
$base = Join-Path $root 'app\src\main\java\com\sentinel'
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

function Write-SourceFile {
    param([string]$RelativePath, [string]$Content)
    $fullPath = Join-Path $base $RelativePath
    $dir = Split-Path $fullPath -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    [System.IO.File]::WriteAllText($fullPath, ($Content -replace "`r`n", "`n"), $utf8NoBom)
    Write-Host "  wrote $RelativePath"
}

Write-SourceFile 'permissions\AppPermission.kt' @'
package com.sentinel.permissions

import android.Manifest
import android.os.Build

/**
 * The runtime permissions Sentinel cares about, with the Android-version
 * rules for each in ONE place.
 *
 * All three are also declared in the manifest. Declaring does not grant:
 * these must still be requested at the moment they are needed, never at
 * app launch.
 */
enum class AppPermission {

    /** POST_NOTIFICATIONS: a runtime permission only on Android 13+ (API 33). */
    NOTIFICATIONS,

    /** Fine or coarse location. Runtime permission on API 23+. */
    LOCATION,

    /**
     * Activity Recognition.
     *
     * Runtime permission only from Android 10 (API 29). On API 23-28 the
     * equivalent Google Play Services permission is a normal permission that
     * is granted automatically at install, so there is nothing to ask.
     */
    ACTIVITY_RECOGNITION;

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

            ACTIVITY_RECOGNITION ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    arrayOf(Manifest.permission.ACTIVITY_RECOGNITION)
                } else {
                    emptyArray()
                }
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
'@

Write-SourceFile 'permissions\PermissionManager.kt' @'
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
'@

Write-SourceFile 'permissions\PermissionRequester.kt' @'
package com.sentinel.permissions

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

/**
 * Returns a function that shows the system permission dialog for
 * [permission] and reports the outcome through [onResult].
 *
 * If no runtime prompt applies on this Android version, [onResult] is called
 * immediately with true. Call the returned function only when the permission
 * is actually needed, never at startup.
 *
 * If the user has permanently denied the permission, Android reports a
 * denial without showing a dialog. Offer [openAppSettings] in that case.
 */
@Composable
fun rememberPermissionRequester(
    permission: AppPermission,
    onResult: (granted: Boolean) -> Unit
): () -> Unit {
    val currentOnResult by rememberUpdatedState(onResult)

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        currentOnResult(permission.isSatisfiedBy(grants))
    }

    return remember(permission, launcher) {
        val request: () -> Unit = {
            val required = permission.runtimePermissions
            if (required.isEmpty()) {
                currentOnResult(true)
            } else {
                launcher.launch(required)
            }
        }
        request
    }
}

/** Opens this app's page in system Settings, where permissions can be changed. */
fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    context.startActivity(intent)
}
'@

Write-Host "Module 11b complete. 3 files written." -ForegroundColor Green