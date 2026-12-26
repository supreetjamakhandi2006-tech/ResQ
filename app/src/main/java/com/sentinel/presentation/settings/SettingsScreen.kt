package com.sentinel.presentation.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
    val snackbarHostState = remember { SnackbarHostState() }

    // Statuses can change in system settings while we are in the background.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissions() }

    val latestOnLoggedOut by rememberUpdatedState(onLoggedOut)
    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                SettingsEvent.LoggedOut -> latestOnLoggedOut()
                SettingsEvent.HistoryCleared ->
                    snackbarHostState.showSnackbar("Incident history cleared.")
                is SettingsEvent.Message -> snackbarHostState.showSnackbar(event.text)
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

    if (state.isClearHistoryDialogVisible) {
        ClearHistoryDialog(
            onConfirm = viewModel::onClearHistoryConfirmed,
            onDismiss = viewModel::onClearHistoryDismissed
        )
    }

    SettingsContent(
        state = state,
        versionName = versionName,
        onNavigateBack = onNavigateBack,
        onGrantPermission = { permission -> requesters.getValue(permission).invoke() },
        onOpenAppSettings = { openAppSettings(context) },
        onAutoCallToggled = { enabled ->
            viewModel.onAutoCallToggled(enabled)
            val callPermission = state.permissions.firstOrNull {
                it.permission == AppPermission.CALL_PHONE
            }
            if (enabled && callPermission?.isGranted == false) {
                requesters.getValue(AppPermission.CALL_PHONE).invoke()
            }
        },
        onLogoutClick = viewModel::onLogoutClick,
        onClearHistoryClick = viewModel::onClearHistoryClick,
        snackbarHostState = snackbarHostState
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
    onAutoCallToggled: (Boolean) -> Unit,
    onLogoutClick: () -> Unit,
    onClearHistoryClick: () -> Unit,
    snackbarHostState: SnackbarHostState
) {
    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onNavigateBack) { Text("Back") }
            Text(text = "Settings", style = MaterialTheme.typography.headlineSmall)
        }
        AutoCallSection(
            isEnabled = state.isAutoCallEnabled,
            onToggled = onAutoCallToggled
        )
        ProfileSection(user = state.user)
        PermissionsSection(
            items = state.permissions,
            onGrant = onGrantPermission,
            onOpenSettings = onOpenAppSettings
        )
        AboutCard()
        OutlinedButton(
            onClick = onClearHistoryClick,
            enabled = !state.isClearingHistory,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (state.isClearingHistory) "Clearing..." else "Clear incident history") }
        OutlinedButton(
            onClick = onLogoutClick,
            enabled = !state.isLoggingOut,
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (state.isLoggingOut) "Logging out..." else "Log out") }
        }
    }
}
