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

Write-SourceFile 'presentation\auth\login\LoginViewModel.kt' @'
package com.sentinel.presentation.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sentinel.core.Resource
import com.sentinel.core.Validators
import com.sentinel.domain.usecase.auth.LoginUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Everything the Login screen renders. */
data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val formError: String? = null,
    val isLoading: Boolean = false
)

/** One-off events (consumed once, never replayed). */
sealed interface LoginEvent {
    data object LoggedIn : LoginEvent
}

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, formError = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, formError = null) }
    }

    fun onLoginClick() {
        val current = _uiState.value
        if (current.isLoading) return

        val validated = current.copy(
            emailError = if (Validators.isValidEmail(current.email)) null else "Enter a valid email address.",
            passwordError = if (current.password.isNotBlank()) null else "Enter your password.",
            formError = null
        )
        if (validated.emailError != null || validated.passwordError != null) {
            _uiState.value = validated
            return
        }

        _uiState.value = validated.copy(isLoading = true)
        viewModelScope.launch {
            when (val result = loginUseCase(validated.email, validated.password)) {
                is Resource.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _events.send(LoginEvent.LoggedIn)
                }
                is Resource.Error -> _uiState.update {
                    it.copy(isLoading = false, formError = result.message ?: "Login failed. Please try again.")
                }
                is Resource.Loading -> Unit
            }
        }
    }
}
'@

Write-SourceFile 'presentation\auth\login\LoginScreen.kt' @'
package com.sentinel.presentation.auth.login

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sentinel.presentation.components.AuthScreenLayout
import com.sentinel.presentation.components.FormErrorMessage
import com.sentinel.presentation.components.LoadingButton
import com.sentinel.presentation.components.PasswordTextField
import com.sentinel.presentation.components.SentinelTextField

/** Stateful entry point: wires the ViewModel to the stateless [LoginContent]. */
@Composable
fun LoginScreen(
    onLoggedIn: () -> Unit,
    onCreateAccountClick: () -> Unit,
    showRegisteredMessage: Boolean,
    viewModel: LoginViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnLoggedIn by rememberUpdatedState(onLoggedIn)

    LaunchedEffect(Unit) {
        viewModel.events.collect { event ->
            when (event) {
                LoginEvent.LoggedIn -> currentOnLoggedIn()
            }
        }
    }

    LoginContent(
        state = state,
        showRegisteredMessage = showRegisteredMessage,
        onEmailChange = viewModel::onEmailChange,
        onPasswordChange = viewModel::onPasswordChange,
        onLoginClick = viewModel::onLoginClick,
        onCreateAccountClick = onCreateAccountClick
    )
}

@Composable
private fun LoginContent(
    state: LoginUiState,
    showRegisteredMessage: Boolean,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onLoginClick: () -> Unit,
    onCreateAccountClick: () -> Unit
) {
    var showForgotNotice by rememberSaveable { mutableStateOf(false) }

    AuthScreenLayout(
        title = "Welcome back",
        subtitle = "Log in to continue protecting yourself."
    ) {
        if (showRegisteredMessage) {
            SuccessMessage("Account created. Please log in.")
        }
        state.formError?.let { FormErrorMessage(it) }

        SentinelTextField(
            value = state.email,
            onValueChange = onEmailChange,
            label = "Email",
            errorMessage = state.emailError,
            enabled = !state.isLoading,
            keyboardType = KeyboardType.Email
        )
        PasswordTextField(
            value = state.password,
            onValueChange = onPasswordChange,
            label = "Password",
            errorMessage = state.passwordError,
            enabled = !state.isLoading,
            imeAction = ImeAction.Done,
            keyboardActions = KeyboardActions(onDone = { onLoginClick() })
        )

        LoadingButton(text = "Log in", onClick = onLoginClick, isLoading = state.isLoading)

        TextButton(onClick = { showForgotNotice = true }) {
            Text("Forgot password?")
        }
        if (showForgotNotice) {
            Text(
                text = "Password reset is not available yet. It will arrive in a future update.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }

        OutlinedButton(
            onClick = onCreateAccountClick,
            enabled = !state.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text("Create account")
        }
    }
}

/** Green confirmation banner, the success counterpart of FormErrorMessage. */
@Composable
private fun SuccessMessage(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}
'@

Write-Host "Module 10b complete. 2 files written." -ForegroundColor Green