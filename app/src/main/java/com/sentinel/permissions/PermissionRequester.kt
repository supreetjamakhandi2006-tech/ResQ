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