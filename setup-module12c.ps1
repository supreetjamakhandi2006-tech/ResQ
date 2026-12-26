$navDir = (Resolve-Path "app\src\main\java\com\sentinel\navigation").Path
$target = Join-Path $navDir "SentinelNavHost.kt"
New-Item -ItemType Directory -Force -Path "backup" | Out-Null
Copy-Item $target "backup\SentinelNavHost.kt.module12.bak" -Force
$utf8 = New-Object System.Text.UTF8Encoding($false)

$contactsNav = @'
package com.sentinel.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.sentinel.presentation.contacts.ContactsScreen

/**
 * Emergency-contact destinations, kept out of SentinelNavHost so the main
 * graph does not grow with every feature.
 *
 * TODO(Module 12 next step): replace the form placeholder with ContactFormScreen.
 */
fun NavGraphBuilder.contactsGraph(navController: NavHostController) {
    composable(Screen.Contacts.route) {
        ContactsScreen(
            onNavigateBack = { navController.popBackStack() },
            onAddContact = { navController.navigate(Screen.ContactForm.createRoute()) },
            onEditContact = { contactId ->
                navController.navigate(Screen.ContactForm.createRoute(contactId))
            }
        )
    }

    composable(
        route = Screen.ContactForm.route,
        arguments = listOf(
            navArgument(Screen.ARG_CONTACT_ID) {
                type = NavType.LongType
                // -1 means "add a new contact"; real ids start at 1.
                defaultValue = -1L
            }
        )
    ) {
        PlaceholderScreen(
            title = "Contact form",
            subtitle = "The add/edit form arrives in the next step.",
            actionLabel = "Back",
            onAction = { navController.popBackStack() }
        )
    }
}
'@
[System.IO.File]::WriteAllText((Join-Path $navDir "ContactsNavigation.kt"), $contactsNav, $utf8)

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
 * The app's navigation graph. Each module adds its destinations here.
 *
 * TODO(Module 13): replace the Settings placeholder.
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

        composable(Screen.Settings.route) {
            PlaceholderScreen(
                title = "Settings",
                subtitle = "The real Settings screen arrives in Module 13.",
                actionLabel = "Back",
                onAction = { navController.popBackStack() }
            )
        }
    }
}
'@
[System.IO.File]::WriteAllText($target, $nav, $utf8)

Write-Host "Module 12c done: contacts routes wired. Backup: backup\SentinelNavHost.kt.module12.bak" -ForegroundColor Green