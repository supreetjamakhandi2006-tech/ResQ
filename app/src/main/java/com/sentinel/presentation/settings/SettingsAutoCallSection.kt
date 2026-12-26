package com.sentinel.presentation.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

@Composable
internal fun AutoCallSection(
    isEnabled: Boolean,
    onToggled: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    SettingsSectionCard(title = "Automatic emergency calls", modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Call saved contacts",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "Requires Phone permission. Calls are placed only after an unconfirmed crash.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant
                )
            }
            Switch(checked = isEnabled, onCheckedChange = onToggled)
        }
    }
}
