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

Write-SourceFile 'presentation\auth\register\RegisterViewModel.kt' @'
package com.sentinel.presentation.auth.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sentinel.core.Constants
import com.sentinel.core.Resource
import com.sentinel.core.Validators
import com.sentinel.domain.usecase.auth.RegisterUseCase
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

/** Everything the Register screen renders. */
data class RegisterUiState(
    val fullName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val fullNameError: String? = null,
    val emailError: String? = null,
    val phoneNumberError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val formError: String? = null,
    val isLoading: Boolean = false
) {
    val hasFieldErrors: Boolean
        get() = listOf(
            fullNameError, emailError, phoneNumberError, passwordError, confirmPasswordError
        ).any { it != null }
}

/** One-off events (consumed once, never replayed). */
sealed interface RegisterEvent {
    data object Registered : RegisterEvent
}

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val registerUseCase: RegisterUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _events = Channel<RegisterEvent>(Channel.BUFFERED)
    val events: Flow<RegisterEvent> = _events.receiveAsFlow()

    fun onFullNameChange(value: String) {
        _uiState.update { it.copy(fullName = value, fullNameError = null, formError = null) }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, formError = null) }
    }

    fun onPhoneNumberChange(value: String) {
        _uiState.update { it.copy(phoneNumber = value, phoneNumberError = null, formError = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, formError = null) }
    }

    fun onConfirmPasswordChange(value: String) {
        _uiState.update {
            it.copy(confirmPassword = value, confirmPasswordError = null, formError = null)
        }
    }

    fun onRegisterClick() {
        val current = _uiState.value
        if (current.isLoading) return

        // Same Validators the use case uses, so rules live in one place.
        val validated = current.copy(
            fullNameError = if (Validators.isValidFullName(current.fullName)) null
            else "Enter your full name.",
            emailError = if (Validators.isValidEmail(current.email)) null
            else "Enter a valid email address.",
            phoneNumberError = if (Validators.isValidPhoneNumber(current.phoneNumber)) null
            else "Enter a valid phone number.",
            passwordError = if (Validators.isValidPassword(current.password)) null
            else "Use at least ${Constants.MIN_PASSWORD_LENGTH} characters, with letters and numbers.",
            confirmPasswordError = if (Validators.doPasswordsMatch(current.password, current.confirmPassword)) null
            else "Passwords do not match.",
            formError = null
        )
        if (validated.hasFieldErrors) {
            _uiState.value = validated
            return
        }

        _uiState.value = validated.copy(isLoading = true)
        viewModelScope.launch {
            val result = registerUseCase(
                fullName = validated.fullName,
                email = validated.email,
                phoneNumber = validated.phoneNumber,
                password = validated.password,
                confirmPassword = validated.confirmPassword
            )
            when (result) {
                is Resource.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _events.send(RegisterEvent.Registered)
                }
                is Resource.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        formError = result.message ?: "Could not create the account. Please try again."
                    )
                }
                is Resource.Loading -> Unit
            }
        }
    }
}
'@

Write-Host "Module 10c complete. 1 file written." -ForegroundColor Green