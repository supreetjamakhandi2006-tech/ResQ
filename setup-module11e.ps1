$rel = "app\src\main\java\com\sentinel\presentation\home"
New-Item -ItemType Directory -Force -Path $rel | Out-Null
$dir = (Resolve-Path $rel).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)

$cards = @'
package com.sentinel.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Protection Mode status and ON/OFF switch, with permission and error feedback. */
@Composable
internal fun ProtectionCard(
    isActive: Boolean,
    isPermissionDenied: Boolean,
    errorMessage: String?,
    onToggle: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) colors.primaryContainer else colors.surfaceVariant,
            contentColor = if (isActive) colors.onPrimaryContainer else colors.onSurfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Protection Mode", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = if (isActive) "Active - Sentinel is running" else "Inactive",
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
                    text = "Sentinel needs notification permission to run Protection Mode. " +
                        "Enable it in app settings, then try again.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.error
                )
                TextButton(onClick = onOpenSettings) { Text("Open settings") }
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
            Text("Emergency Contacts", style = MaterialTheme.typography.titleMedium)
            Text(
                text = when (contactCount) {
                    0 -> "No contacts yet. Add someone Sentinel can reach."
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
'@
[System.IO.File]::WriteAllText((Join-Path $dir "HomeCards.kt"), $cards, $utf8)

$screen = @'
package com.sentinel.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentinel.permissions.AppPermission
import com.sentinel.permissions.openAppSettings
import com.sentinel.permissions.rememberPermissionRequester

/** Stateful entry point: wires the ViewModel, permission prompt and navigation callbacks. */
@Composable
fun HomeScreen(
    onNavigateToContacts: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val requestNotificationPermission = rememberPermissionRequester(
        AppPermission.NOTIFICATIONS,
        viewModel::onNotificationPermissionResult
    )
    val latestRequest by rememberUpdatedState(requestNotificationPermission)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                HomeEvent.RequestNotificationPermission -> latestRequest()
            }
        }
    }

    HomeContent(
        state = state,
        onToggleProtection = viewModel::onProtectionToggled,
        onOpenAppSettings = { openAppSettings(context) },
        onNavigateToContacts = onNavigateToContacts,
        onNavigateToSettings = onNavigateToSettings
    )
}

/** Stateless layout, easy to preview and reason about. */
@Composable
private fun HomeContent(
    state: HomeUiState,
    onToggleProtection: (Boolean) -> Unit,
    onOpenAppSettings: () -> Unit,
    onNavigateToContacts: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = state.userFirstName?.let { "Welcome, $it" } ?: "Welcome",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "When you can't call for help, Sentinel calls for you.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        ProtectionCard(
            isActive = state.isProtectionActive,
            isPermissionDenied = state.isNotificationPermissionDenied,
            errorMessage = state.errorMessage,
            onToggle = onToggleProtection,
            onOpenSettings = onOpenAppSettings
        )
        ContactsCard(contactCount = state.contactCount, onManageContacts = onNavigateToContacts)
        OutlinedButton(onClick = onNavigateToSettings, modifier = Modifier.fillMaxWidth()) {
            Text("Settings")
        }
    }
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "HomeScreen.kt"), $screen, $utf8)

Write-Host "Module 11e done: HomeCards, HomeScreen created." -ForegroundColor Green