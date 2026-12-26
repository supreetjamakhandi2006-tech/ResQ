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

Write-SourceFile 'navigation\Screen.kt' @'
package com.sentinel.navigation

/**
 * Every navigation destination in the app. Routes live here and nowhere
 * else, so no screen hard-codes a route string.
 */
sealed class Screen(val route: String) {

    data object Splash : Screen("splash")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object Home : Screen("home")
    data object Contacts : Screen("contacts")
    data object Settings : Screen("settings")

    /**
     * Add / edit contact form. The contact id is an optional query
     * argument: absent means "add a new contact".
     */
    data object ContactForm : Screen("contact_form?$ARG_CONTACT_ID={$ARG_CONTACT_ID}") {

        fun createRoute(contactId: Long? = null): String =
            if (contactId == null) BASE_ROUTE else "$BASE_ROUTE?$ARG_CONTACT_ID=$contactId"
    }

    companion object {
        const val ARG_CONTACT_ID = "contactId"
        private const val BASE_ROUTE = "contact_form"
    }
}
'@

Write-SourceFile 'presentation\splash\SplashViewModel.kt' @'
package com.sentinel.presentation.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sentinel.domain.usecase.auth.ObserveSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** Where the splash screen sends the user once the session is known. */
enum class SplashDestination { LOGIN, HOME }

/**
 * Decides the first real screen from the persisted session.
 *
 * [destination] is null while loading, then emits exactly once. The
 * minimum display time stops the splash from flashing past on fast devices.
 */
@HiltViewModel
class SplashViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase
) : ViewModel() {

    val destination: StateFlow<SplashDestination?> = flow<SplashDestination?> {
        val user = observeSession().first()
        delay(MIN_DISPLAY_MILLIS)
        emit(if (user != null) SplashDestination.HOME else SplashDestination.LOGIN)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    private companion object {
        const val MIN_DISPLAY_MILLIS = 1_200L
    }
}
'@

Write-SourceFile 'presentation\splash\SplashScreen.kt' @'
package com.sentinel.presentation.splash

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.sentinel.R

/** Fixed brand blue: the splash looks the same in light and dark mode. */
private val SplashBackground = Color(0xFF0D47A1)

/**
 * Entry screen. Navigates away once [SplashViewModel] knows the session.
 * This Compose splash behaves identically on every API level, unlike the
 * OS splash which barely renders below API 31.
 */
@Composable
fun SplashScreen(
    onNavigate: (SplashDestination) -> Unit,
    viewModel: SplashViewModel = hiltViewModel()
) {
    val destination by viewModel.destination.collectAsState()
    val currentOnNavigate by rememberUpdatedState(onNavigate)

    LaunchedEffect(destination) {
        destination?.let { currentOnNavigate(it) }
    }

    SplashContent()
}

@Composable
private fun SplashContent() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashBackground)
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_sentinel_shield),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(96.dp)
        )
        Spacer(Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            color = Color.White
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
            textAlign = TextAlign.Center
        )
    }
}
'@

Write-Host "Module 9a complete. 3 files written." -ForegroundColor Green