$rel = "app\src\main\java\com\sentinel\presentation\contacts"
New-Item -ItemType Directory -Force -Path $rel | Out-Null
$dir = (Resolve-Path $rel).Path
$utf8 = New-Object System.Text.UTF8Encoding($false)

$screen = @'
package com.sentinel.presentation.contacts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentinel.presentation.components.FormErrorMessage
import com.sentinel.presentation.components.LoadingButton
import com.sentinel.presentation.components.SentinelTextField

/** Stateful entry point: wires the ViewModel and closes the screen after a save. */
@Composable
fun ContactFormScreen(
    onNavigateBack: () -> Unit,
    onSaved: () -> Unit,
    viewModel: ContactFormViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                ContactFormEvent.Saved -> onSaved()
            }
        }
    }

    ContactFormContent(
        state = state,
        onNavigateBack = onNavigateBack,
        onNameChange = viewModel::onNameChange,
        onPhoneChange = viewModel::onPhoneChange,
        onRelationshipChange = viewModel::onRelationshipChange,
        onSave = viewModel::onSaveClick
    )
}

/** Stateless layout. */
@Composable
private fun ContactFormContent(
    state: ContactFormUiState,
    onNavigateBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onRelationshipChange: (String) -> Unit,
    onSave: () -> Unit
) {
    val loadError = state.loadErrorMessage
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onNavigateBack) { Text("Back") }
            Text(
                text = if (state.isEditMode) "Edit contact" else "Add contact",
                style = MaterialTheme.typography.headlineSmall
            )
        }
        when {
            state.isLoading -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) { CircularProgressIndicator() }

            loadError != null -> FormErrorMessage(message = loadError)

            else -> ContactFormFields(
                state = state,
                onNameChange = onNameChange,
                onPhoneChange = onPhoneChange,
                onRelationshipChange = onRelationshipChange,
                onSave = onSave
            )
        }
    }
}

@Composable
private fun ContactFormFields(
    state: ContactFormUiState,
    onNameChange: (String) -> Unit,
    onPhoneChange: (String) -> Unit,
    onRelationshipChange: (String) -> Unit,
    onSave: () -> Unit
) {
    SentinelTextField(
        value = state.name,
        onValueChange = onNameChange,
        label = "Full name",
        errorMessage = state.nameError,
        enabled = !state.isSaving,
        capitalization = KeyboardCapitalization.Words
    )
    SentinelTextField(
        value = state.phoneNumber,
        onValueChange = onPhoneChange,
        label = "Phone number",
        errorMessage = state.phoneError,
        enabled = !state.isSaving,
        keyboardType = KeyboardType.Phone
    )
    SentinelTextField(
        value = state.relationship,
        onValueChange = onRelationshipChange,
        label = "Relationship (e.g., Parent, Friend)",
        errorMessage = state.relationshipError,
        enabled = !state.isSaving,
        capitalization = KeyboardCapitalization.Words,
        imeAction = ImeAction.Done,
        keyboardActions = KeyboardActions(onDone = { onSave() })
    )
    state.formError?.let { FormErrorMessage(message = it) }
    LoadingButton(
        text = if (state.isEditMode) "Save changes" else "Save contact",
        onClick = onSave,
        isLoading = state.isSaving
    )
}
'@
[System.IO.File]::WriteAllText((Join-Path $dir "ContactFormScreen.kt"), $screen, $utf8)

Write-Host "Module 12e done: ContactFormScreen created." -ForegroundColor Green