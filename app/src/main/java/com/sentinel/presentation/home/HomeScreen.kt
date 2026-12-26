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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentinel.permissions.AppPermission
import com.sentinel.permissions.openAppSettings
import com.sentinel.permissions.rememberPermissionRequester

/** Stateful entry point: wires the ViewModel, permission prompt and navigation callbacks. */
@Composable
fun HomeScreen(
    onNavigateToContacts: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshPermissions() }

    val requestNotificationPermission = rememberPermissionRequester(
        AppPermission.NOTIFICATIONS,
        viewModel::onNotificationPermissionResult,
    )
    val requestSmsPermission = rememberPermissionRequester(
        AppPermission.SMS,
        viewModel::onSmsPermissionResult,
    )
    val latestNotificationRequest by rememberUpdatedState(requestNotificationPermission)
    val latestSmsRequest by rememberUpdatedState(requestSmsPermission)

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                HomeEvent.RequestNotificationPermission -> latestNotificationRequest()
                HomeEvent.RequestSmsPermission -> latestSmsRequest()
            }
        }
    }

    HomeContent(
        state = state,
        onToggleProtection = viewModel::onProtectionToggled,
        onOpenAppSettings = { openAppSettings(context) },
        onNavigateToContacts = onNavigateToContacts,
        onNavigateToHistory = onNavigateToHistory,
        onNavigateToSettings = onNavigateToSettings,
    )
}

/** Stateless layout, easy to preview and reason about. */
@Composable
private fun HomeContent(
    state: HomeUiState,
    onToggleProtection: (Boolean) -> Unit,
    onOpenAppSettings: () -> Unit,
    onNavigateToContacts: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = state.userFirstName?.let { "Welcome, $it" } ?: "Welcome",
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = "When you can't call for help, ResQ calls for you.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        ProtectionCard(
            isActive = state.isProtectionActive,
            isPermissionDenied = state.isNotificationPermissionDenied,
            isSmsPermissionMissing = state.isSmsPermissionMissing,
            isLocationPermissionMissing = state.isLocationPermissionMissing,
            contactCount = state.contactCount,
            errorMessage = state.errorMessage,
            onToggle = onToggleProtection,
            onOpenSettings = onOpenAppSettings,
        )
        ContactsCard(contactCount = state.contactCount, onManageContacts = onNavigateToContacts)
        HistoryCard(onViewHistory = onNavigateToHistory)
        OutlinedButton(onClick = onNavigateToSettings, modifier = Modifier.fillMaxWidth()) {
            Text("Settings")
        }
    }
}
