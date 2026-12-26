$navDir = (Resolve-Path "app\src\main\java\com\sentinel\navigation").Path
$target = Join-Path $navDir "SentinelNavHost.kt"
New-Item -ItemType Directory -Force -Path "backup" | Out-Null
Copy-Item $target "backup\SentinelNavHost.kt.module13.bak" -Force
$utf8 = New-Object System.Text.UTF8Encoding($false)

$nav = @'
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
import com.sentinel.presentation.home.HomeScreen
import com.sentinel.presentation.splash.SplashDestination
import com.sentinel.presentation.splash.SplashScreen

/** Saved-state key: Register tells Login to show the "account created" banner. */
private const val KEY_ACCOUNT_CREATED = "account_created"

/**
 * The app's navigation graph. Feature graphs (contacts, settings) live in
 * their own files and are attached here.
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
            HomeScreen(
                onNavigateToContacts = { navController.navigate(Screen.Contacts.route) },
                onNavigateToSettings = { navController.navigate(Screen.Settings.route) }
            )
        }

        contactsGraph(navController)
        settingsGraph(navController)
    }
}
'@
[System.IO.File]::WriteAllText($target, $nav, $utf8)

$placeholder = Join-Path $navDir "PlaceholderScreen.kt"
if (Test-Path $placeholder) {
    Move-Item $placeholder "backup\PlaceholderScreen.kt.bak" -Force
    Write-Host "Removed temporary PlaceholderScreen.kt (copy in backup)." -ForegroundColor Yellow
}

Write-Host "Module 13f done: Settings wired in." -ForegroundColor Green