$rel = "app\src\main\java\com\sentinel\presentation\settings"
New-Item -ItemType Directory -Force -Path $rel | Out-Null
$dir = (Resolve-Path $rel).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)

$version = @'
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
'@
[System.IO.File]::WriteAllText((Join-Path $dir "AppVersion.kt"), $version, $utf8)

$screen = @'
package com.sentinel.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentinel.permissions.AppPermission
import com.sentinel.permissions.openAppSettings
import com.sentinel.permissions.rememberPermissionRequester

/** Stateful entry point: wires the ViewModel, permission prompts and logout navigation. */
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onLoggedOut: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val versionName = remember(context) { readVersionName(context) }

    // Statuses can change in system settings while we are in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissions() }

    val latestOnLoggedOut by rememberUpdatedState(onLoggedOut)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsEvent.LoggedOut -> latestOnLoggedOut()
            }
        }
    }

    val requesters = AppPermission.entries.associateWith { permission ->
        rememberPermissionRequester(permission) { granted ->
            viewModel.onPermissionResult(permission, granted)
        }
    }

    if (state.isLogoutDialogVisible) {
        LogoutDialog(
            onConfirm = viewModel::onLogoutConfirmed,
            onDismiss = viewModel::onLogoutDismissed
        )
    }

    SettingsContent(
        state = state,
        versionName = versionName,
        onNavigateBack = onNavigateBack,
        onGrantPermission = { permission -> requesters.getValue(permission).invoke() },
        onOpenAppSettings = { openAppSettings(context) },
        onLogoutClick = viewModel::onLogoutClick
    )
}

/** Stateless layout. */
@Composable
private fun SettingsContent(
    state: SettingsUiState,
    versionName: String,
    onNavigateBack: () -> Unit,
    onGrantPermission: (AppPermission) -> Unit,
    onOpenAppSettings: () -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onNavigateBack) { Text("Back") }
            Text(text = "Settings", style = MaterialTheme.typography.headlineSmall)
        }
        ProfileSection(user = state.user)
        PermissionsSection(
            items = state.permissions,
            onGrant = onGrantPermission,
            onOpenSettings = onOpenAppSettings
        )
        AboutSection(versionName = versionName)
        OutlinedButton(
            onClick = onLogoutClick,
            enabled = !state.isLoggingOut,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (state.isLoggingOut) "Logging out..." else "Log out") }
    }
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "SettingsScreen.kt"), $screen, $utf8)

Write-Host "Module 13d done: AppVersion, SettingsScreen created." -ForegroundColor Green