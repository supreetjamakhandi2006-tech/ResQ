package com.sentinel.presentation.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.sentinel.R

/** Protection Mode status and ON/OFF switch, with permission and error feedback. */
@Composable
internal fun ProtectionCard(
    isActive: Boolean,
    isPermissionDenied: Boolean,
    isSmsPermissionMissing: Boolean,
    isLocationPermissionMissing: Boolean,
    contactCount: Int,
    errorMessage: String?,
    onToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val isLimited = isPermissionDenied ||
        isSmsPermissionMissing ||
        isLocationPermissionMissing ||
        errorMessage != null ||
        (isActive && contactCount == 0)
    val containerColor = when {
        isActive && isLimited -> colors.errorContainer
        isActive -> colors.primaryContainer
        else -> colors.surfaceVariant
    }
    val contentColor = when {
        isActive && isLimited -> colors.onErrorContainer
        isActive -> colors.onPrimaryContainer
        else -> colors.onSurfaceVariant
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor
        )
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(
                painter = painterResource(R.drawable.resq_graphic_sos_beacon),
                contentDescription = "SOS beacon illustration",
                modifier = Modifier.fillMaxWidth().height(140.dp),
                contentScale = ContentScale.Fit
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Protection Mode", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = when {
                            !isActive -> "Inactive"
                            isLimited -> "Active (limited)"
                            else -> "Protection is on"
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                Switch(
                    checked = isActive,
                    onCheckedChange = onToggle,
                    modifier = Modifier.semantics { contentDescription = "Protection Mode switch" }
                )
            }
            if (isPermissionDenied) {
                Text(
                    text = "ResQ needs notification permission to run Protection Mode. " +
                        "Enable it in app settings, then try again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error
                )
                TextButton(onClick = onOpenSettings) { Text("Open settings") }
            }
            if (isSmsPermissionMissing) {
                Text(
                    text = "SMS permission is off. Emergency contacts will not be alerted " +
                        "if a crash is confirmed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error
                )
                TextButton(onClick = onOpenSettings) { Text("Enable SMS alerts") }
            }
            if (isLocationPermissionMissing) {
                Text(
                    text = "Location permission is off. Alerts will not include where you are.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error
                )
                TextButton(onClick = onOpenSettings) { Text("Enable location") }
            }
            if (isActive && contactCount == 0) {
                Text(
                    text = "No emergency contacts saved. Alerts cannot be delivered yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error
                )
            }
            if (errorMessage != null) {
                Text(text = errorMessage, style = MaterialTheme.typography.bodySmall, color = colors.error)
            }
        }
    }
}

/** Live emergency-contact count with a shortcut to the contacts screen. */
@Composable
internal fun ContactsCard(
    contactCount: Int,
    onManageContacts: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(
                painter = painterResource(R.drawable.resq_graphic_safe_check_in),
                contentDescription = "Safe check-in illustration",
                modifier = Modifier.fillMaxWidth().height(140.dp),
                contentScale = ContentScale.Fit
            )
            Text("Emergency Contacts", style = MaterialTheme.typography.titleMedium)
            Text(
                text = when (contactCount) {
                    0 -> "No contacts yet. Add someone ResQ can reach."
                    1 -> "1 contact saved"
                    else -> "$contactCount contacts saved"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onManageContacts) {
                Text(if (contactCount == 0) "Add contacts" else "Manage contacts")
            }
        }
    }
}

/** Shortcut to the local incident history. */
@Composable
internal fun HistoryCard(
    onViewHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Image(
                painter = painterResource(R.drawable.resq_graphic_first_aid_pulse),
                contentDescription = "First aid pulse illustration",
                modifier = Modifier.fillMaxWidth().height(140.dp),
                contentScale = ContentScale.Fit
            )
            Text("Incident History", style = MaterialTheme.typography.titleMedium)
            Text(
                text = "Review past crash alerts and whether your contacts were reached.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(onClick = onViewHistory) { Text("View history") }
        }
    }
}