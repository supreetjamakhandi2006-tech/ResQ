$rel = "app\src\main\java\com\sentinel\presentation\contacts"
New-Item -ItemType Directory -Force -Path $rel | Out-Null
$dir = (Resolve-Path $rel).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)

$components = @'
package com.sentinel.presentation.contacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sentinel.domain.model.EmergencyContact

/** One saved contact with Edit and Delete actions. */
@Composable
internal fun ContactItem(
    contact: EmergencyContact,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(start = 20.dp, top = 16.dp, end = 8.dp, bottom = 8.dp)) {
            Text(text = contact.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = contact.relationship,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.semantics { contentDescription = "Edit ${contact.name}" }
                ) { Text("Edit") }
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.semantics { contentDescription = "Delete ${contact.name}" }
                ) { Text("Delete") }
            }
        }
    }
}

/** Confirmation prompt shown before a contact is permanently removed. */
@Composable
internal fun DeleteContactDialog(
    contact: EmergencyContact,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete contact?") },
        text = {
            Text("${contact.name} will be removed from your emergency contacts. This cannot be undone.")
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) { Text("Delete") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

/** Shown when the user has not saved any contacts yet. */
@Composable
internal fun ContactsEmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        Text(text = "No emergency contacts yet", style = MaterialTheme.typography.titleMedium)
        Text(
            text = "Add people Sentinel can reach when you need help.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "ContactsComponents.kt"), $components, $utf8)

$screen = @'
package com.sentinel.presentation.contacts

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
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentinel.domain.model.EmergencyContact

/** Stateful entry point: wires the ViewModel, the delete dialog and error snackbar. */
@Composable
fun ContactsScreen(
    onNavigateBack: () -> Unit,
    onAddContact: () -> Unit,
    onEditContact: (Long) -> Unit,
    viewModel: ContactsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.errorMessage) {
        state.errorMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.onErrorShown()
        }
    }

    state.contactPendingDelete?.let { contact ->
        DeleteContactDialog(
            contact = contact,
            onConfirm = viewModel::onDeleteConfirmed,
            onDismiss = viewModel::onDeleteDismissed
        )
    }

    ContactsContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onAddContact = onAddContact,
        onEditContact = onEditContact,
        onDeleteContact = viewModel::onDeleteRequested
    )
}

/** Stateless layout. */
@Composable
private fun ContactsContent(
    state: ContactsUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onAddContact: () -> Unit,
    onEditContact: (Long) -> Unit,
    onDeleteContact: (EmergencyContact) -> Unit
) {
    Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onNavigateBack) { Text("Back") }
                Text(text = "Emergency Contacts", style = MaterialTheme.typography.headlineSmall)
            }

            when {
                state.isLoading -> Box(modifier = Modifier.weight(1f))
                state.contacts.isEmpty() -> ContactsEmptyState(modifier = Modifier.weight(1f))
                else -> LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(items = state.contacts, key = { it.id }) { contact ->
                        ContactItem(
                            contact = contact,
                            onEdit = { onEditContact(contact.id) },
                            onDelete = { onDeleteContact(contact) }
                        )
                    }
                }
            }

            Button(
                onClick = onAddContact,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) { Text("Add contact") }
        }
    }
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "ContactsScreen.kt"), $screen, $utf8)

Write-Host "Module 12b done: ContactsComponents, ContactsScreen created." -ForegroundColor Green