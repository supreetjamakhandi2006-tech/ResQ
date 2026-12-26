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

Write-SourceFile 'navigation\SentinelNavHost.kt' @'
package com.sentinel.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.sentinel.presentation.auth.login.LoginScreen
import com.sentinel.presentation.auth.register.RegisterScreen
import com.sentinel.presentation.splash.SplashDestination
import com.sentinel.presentation.splash.SplashScreen

/** Saved-state key: Register tells Login to show the "account created" banner. */
private const val KEY_ACCOUNT_CREATED = "account_created"

/**
 * The app's navigation graph. Each module adds its destinations here.
 *
 * TODO(Module 11): replace the Home placeholder.
 * TODO(Modules 12-13): add Contacts, ContactForm and Settings.
 */
@Composable
fun SentinelNavHost(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController()
) {
    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier
    ) {
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigate = { destination ->
                    val target = when (destination) {
                        SplashDestination.LOGIN -> Screen.Login.route
                        SplashDestination.HOME -> Screen.Home.route
                    }
                    navController.navigate(target) {
                        // Remove the splash so Back never returns to it.
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Login.route) { backStackEntry ->
            val accountCreated by backStackEntry.savedStateHandle
                .getStateFlow(KEY_ACCOUNT_CREATED, false)
                .collectAsStateWithLifecycle()

            LoginScreen(
                showRegisteredMessage = accountCreated,
                onLoggedIn = {
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onCreateAccountClick = {
                    backStackEntry.savedStateHandle[KEY_ACCOUNT_CREATED] = false
                    navController.navigate(Screen.Register.route)
                }
            )
        }

        composable(Screen.Register.route) {
            RegisterScreen(
                onRegistered = {
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(KEY_ACCOUNT_CREATED, true)
                    navController.popBackStack()
                },
                onBackToLoginClick = { navController.popBackStack() }
            )
        }

        composable(Screen.Home.route) {
            PlaceholderScreen(
                title = "Home",
                subtitle = "The real Home screen arrives in Module 11."
            )
        }
    }
}
'@

Write-Host "Module 10e complete. 1 file written." -ForegroundColor Green