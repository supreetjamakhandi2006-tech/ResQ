package com.sentinel.presentation.history

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentinel.domain.model.AlertStatus
import com.sentinel.domain.model.EmergencyAlert
import com.sentinel.presentation.components.FormErrorMessage
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/** Stateful entry point for the local incident history. */
@Composable
fun HistoryScreen(
    onNavigateBack: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HistoryContent(state = state, onNavigateBack = onNavigateBack)
}

/** Stateless layout. */
@Composable
private fun HistoryContent(
    state: HistoryUiState,
    onNavigateBack: () -> Unit
) {
    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onNavigateBack) { Text("Back") }
                Text(text = "Incident History", style = MaterialTheme.typography.headlineSmall)
            }

            state.errorMessage?.let { FormErrorMessage(message = it) }
            when {
                state.isLoading -> Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
                state.alerts.isEmpty() -> EmptyHistoryState(modifier = Modifier.weight(1f))
                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = state.alerts, key = { it.id }) { alert ->
                        HistoryItem(alert = alert)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyHistoryState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
                    text = "No incidents yet. If ResQ detects a possible crash, the outcome " +
                "will appear here.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HistoryItem(alert: EmergencyAlert) {
    val context = LocalContext.current
    val statusColor = when (alert.status) {
        AlertStatus.PENDING -> MaterialTheme.colorScheme.tertiary
        AlertStatus.SENT -> MaterialTheme.colorScheme.primary
        AlertStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
        AlertStatus.FAILED -> MaterialTheme.colorScheme.error
    }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatTimestamp(alert.timestamp),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = alert.status.label(),
                    style = MaterialTheme.typography.labelLarge,
                    color = statusColor
                )
            }
            Text(
                text = alert.note ?: "No additional details.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val latitude = alert.latitude
            val longitude = alert.longitude
            if (latitude != null && longitude != null) {
                Text(
                    text = "Location: ${formatCoordinates(latitude, longitude)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                TextButton(
                    onClick = {
                        val url = mapsUrl(latitude, longitude)
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        } catch (_: ActivityNotFoundException) {
                            Unit
                        }
                    }
                ) {
                    Text("Open full location in maps")
                }
            }
        }
    }
}

private fun AlertStatus.label(): String = when (this) {
    AlertStatus.PENDING -> "Countdown active"
    AlertStatus.SENT -> "Alert sent"
    AlertStatus.CANCELLED -> "Cancelled"
    AlertStatus.FAILED -> "Not sent"
}

private fun formatTimestamp(timestamp: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        .format(Date(timestamp))

private fun formatCoordinates(latitude: Double, longitude: Double): String =
    String.format(Locale.US, "%.2f, %.2f", latitude, longitude)

private fun mapsUrl(latitude: Double, longitude: Double): String =
    String.format(Locale.US, "https://maps.google.com/?q=%.6f,%.6f", latitude, longitude)
