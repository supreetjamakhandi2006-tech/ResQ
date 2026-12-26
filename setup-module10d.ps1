$ErrorActionPreference = 'Stop'
$root = if ($PSScriptRoot) { $PSScriptRoot } else { (Get-Location).Path }
$base = Join-Path $root 'app\src\main\java\com\sentinel'
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)

function Write-SourceFile {
    param([string]$RelativePath, [string]$Content)
    $fullPath = Join-Path $base $RelativePath
    $dir = Split-Path $fullPath -Parent
    if (-not (Test-Path $dir)) { New-Item -ItemType Directory -Path $dir -Force | Out-Null }
    [System.IO.File]::WriteAllText($fullPath, ($Content -replace "`r`n", "`n"), $utf8NoBom)
    Write-Host "  wrote $RelativePath"
}

Write-SourceFile 'presentation\auth\register\RegisterScreen.kt' @'
package com.sentinel.presentation.auth.register

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentinel.presentation.components.AuthScreenLayout
import com.sentinel.presentation.components.FormErrorMessage
import com.sentinel.presentation.components.LoadingButton
import com.sentinel.presentation.components.PasswordTextField
import com.sentinel.presentation.components.SentinelTextField

/** Stateful entry point: wires the ViewModel to the stateless [RegisterContent]. */
@Composable
fun RegisterScreen(
    onRegistered: () -> Unit,
    onBackToLoginClick: () -> Unit,
    viewModel: RegisterViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnRegistered by rememberUpdatedState(onRegistered)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                RegisterEvent.Registered -> currentOnRegistered()
            }
        }
    }

    RegisterContent(
        state = state,
        onFullNameChange = viewModel::onFullNameChange,
        onEmailChange = viewModel::onEmailChange,
        onPhoneNumberChange = viewModel::onPhoneNumberChange,
        onPasswordChange = viewModel::onPasswordChange,
        onConfirmPasswordChange = viewModel::onConfirmPasswordChange,
        onRegisterClick = viewModel::onRegisterClick,
        onBackToLoginClick = onBackToLoginClick
    )
}

@Composable
private fun RegisterContent(
    state: RegisterUiState,
    onFullNameChange: (String) -> Unit,
    onEmailChange: (String) -> Unit,
    onPhoneNumberChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onConfirmPasswordChange: (String) -> Unit,
    onRegisterClick: () -> Unit,
    onBackToLoginClick: () -> Unit
) {
    AuthScreenLayout(
        title = "Create account",
        subtitle = "Set up Sentinel so help is never out of reach."
    ) {
        state.formError?.let { FormErrorMessage(it) }

        SentinelTextField(
            value = state.fullName,
            onValueChange = onFullNameChange,
            label = "Full name",
            errorMessage = state.fullNameError,
            enabled = !state.isLoading,
            capitalization = KeyboardCapitalization.Words
        )
        SentinelTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = "Email",
            errorMessage = state.emailError,
            enabled = !state.isLoading,
            keyboardType = KeyboardType.Email
        )
        SentinelTextField(
            value = state.phoneNumber,
            onValueChange = onPhoneNumberChange,
            label = "Phone number",
            errorMessage = state.phoneNumberError,
            enabled = !state.isLoading,
            keyboardType = KeyboardType.Phone
        )
        PasswordTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = "Password",
            errorMessage = state.passwordError,
            enabled = !state.isLoading
        )
        PasswordTextField(
            value = state.confirmPassword,
            onValueChange = onConfirmPasswordChange,
            label = "Confirm password",
            errorMessage = state.confirmPasswordError,
            enabled = !state.isLoading,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { onRegisterClick() })
        )

        LoadingButton(
            text = "Create account",
            onClick = onRegisterClick,
            isLoading = state.isLoading
        )
        TextButton(onClick = onBackToLoginClick, enabled = !state.isLoading) {
            Text("Already have an account? Log in")
        }
    }
}
'@

Write-Host "Module 10d complete. 1 file written." -ForegroundColor Green