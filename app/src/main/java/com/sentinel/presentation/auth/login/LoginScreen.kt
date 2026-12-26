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