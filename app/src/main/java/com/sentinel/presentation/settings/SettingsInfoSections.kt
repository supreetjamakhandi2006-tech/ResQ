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
internal fun AboutCard(modifier: Modifier = Modifier) {
    SettingsSectionCard(title = "About ResQ", modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "When you can't call for help, ResQ calls for you.",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = "ResQ checks for a possible crash and starts a 30-second confirmation. " +
                    "If you do not cancel, it texts your saved emergency contacts and records " +
                    "the outcome here. Review permissions and contacts regularly.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
internal fun ClearHistoryDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Clear incident history?") },
        text = {
            Text(
                "This permanently removes saved incident records and locations on this " +
                    "device. Your contacts and account stay saved."
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Clear") }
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