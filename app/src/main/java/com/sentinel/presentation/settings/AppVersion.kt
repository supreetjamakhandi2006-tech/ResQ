package com.sentinel.presentation.settings

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build

/** Reads versionName from the installed package, or "unknown" if absent. */
internal fun readVersionName(context: Context): String {
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.PackageInfoFlags.of(0)
        )
    } else {
        legacyPackageInfo(context)
    }
    return info.versionName ?: "unknown"
}

/** The pre-API-33 overload; isolated so the suppression stays this narrow. */
@Suppress("DEPRECATION")
private fun legacyPackageInfo(context: Context): PackageInfo =
    context.packageManager.getPackageInfo(context.packageName, 0)