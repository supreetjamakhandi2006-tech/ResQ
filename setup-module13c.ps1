$rel = "app\src\main\java\com\sentinel\presentation\settings"
New-Item -ItemType Directory -Force -Path $rel | Out-Null
$dir = (Resolve-Path $rel).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)

$info = @'
package com.sentinel.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sentinel.domain.model.User

/** Shared card chrome so every Settings section looks the same. */
@Composable
internal fun SettingsSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

/** Read-only account details of the logged-in user. */
@Composable
internal fun ProfileSection(user: User?, modifier: Modifier = Modifier) {
    SettingsSectionCard(title = "Profile", modifier = modifier) {
        if (user == null) {
            Text("Profile unavailable", style = MaterialTheme.typography.bodyMedium)
        } else {
            LabeledValue("Full name", user.fullName)
            LabeledValue("Email", user.email)
            LabeledValue("Phone", user.phoneNumber)
        }
    }
}

/** App identity, version and the Phase 1 scope note. */
@Composable
internal fun AboutSection(versionName: String, modifier: Modifier = Modifier) {
    SettingsSectionCard(title = "About Sentinel", modifier = modifier) {
        LabeledValue("Version", versionName)
        Text(
            text = "When you can't call for help, Sentinel calls for you.",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "Phase 1 foundation: crash detection, location tracking and " +
                "emergency alerts are not active yet.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Confirmation shown before the session is cleared. */
@Composable
internal fun LogoutDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log out?") },
        text = {
            Text(
                "Protection Mode will be turned off. Your contacts and account " +
                    "stay saved on this device."
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Log out") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun LabeledValue(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "SettingsInfoSections.kt"), $info, $utf8)

$perm = @'
package com.sentinel.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sentinel.permissions.AppPermission

/**
 * Status of each permission. Nothing is requested automatically: the user
 * taps Grant, and after a refusal the row points to system settings instead.
 */
@Composable
internal fun PermissionsSection(
    items: List<PermissionItem>,
    onGrant: (AppPermission) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    SettingsSectionCard(title = "Permissions", modifier = modifier) {
        items.forEach { item ->
            PermissionRow(item = item, onGrant = onGrant, onOpenSettings = onOpenSettings)
        }
    }
}

@Composable
private fun PermissionRow(
    item: PermissionItem,
    onGrant: (AppPermission) -> Unit,
    onOpenSettings: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.permission.title(), style = MaterialTheme.typography.bodyLarge)
            Text(
                text = item.permission.purpose(),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
            Text(
                text = if (item.isGranted) "Granted" else "Not granted",
                style = MaterialTheme.typography.labelMedium,
                color = if (item.isGranted) colors.primary else colors.error,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        if (!item.isGranted) {
            TextButton(onClick = { if (item.wasDenied) onOpenSettings() else onGrant(item.permission) }) {
                Text(if (item.wasDenied) "Open settings" else "Grant")
            }
        }
    }
}

private fun AppPermission.title(): String = when (this) {
    AppPermission.NOTIFICATIONS -> "Notifications"
    AppPermission.LOCATION -> "Location"
    AppPermission.ACTIVITY_RECOGNITION -> "Activity recognition"
}

private fun AppPermission.purpose(): String = when (this) {
    AppPermission.NOTIFICATIONS -> "Shows the Protection Mode status notification."
    AppPermission.LOCATION -> "Will let Sentinel share where you are in an emergency."
    AppPermission.ACTIVITY_RECOGNITION -> "Will help Sentinel tell when you are travelling."
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "SettingsPermissionsSection.kt"), $perm, $utf8)

Write-Host "Module 13c done: SettingsInfoSections, SettingsPermissionsSection created." -ForegroundColor Green