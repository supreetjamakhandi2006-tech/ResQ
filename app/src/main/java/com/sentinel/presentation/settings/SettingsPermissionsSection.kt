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
    AppPermission.SMS -> "SMS"
    AppPermission.CALL_PHONE -> "Phone calls"
}

private fun AppPermission.purpose(): String = when (this) {
    AppPermission.NOTIFICATIONS -> "Required for the emergency confirmation countdown and alerts. " +
        "Protection Mode cannot run without it."
    AppPermission.LOCATION -> "Lets ResQ include your location in an alert when granted."
    AppPermission.SMS -> "Lets ResQ text your emergency contacts after an unconfirmed crash. " +
        "If denied, contacts will not be alerted."
    AppPermission.CALL_PHONE -> "Needed only if you turn on automatic emergency calls. " +
        "Without it, saved contacts can still be texted."
}