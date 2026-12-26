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
import androidx.compose.material3.CircularProgressIndicator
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
                state.isLoading -> Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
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