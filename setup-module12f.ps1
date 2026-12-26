$navDir = (Resolve-Path "app\src\main\java\com\sentinel\navigation").Path
$target = Join-Path $navDir "ContactsNavigation.kt"
New-Item -ItemType Directory -Force -Path "backup" | Out-Null
Copy-Item $target "backup\ContactsNavigation.kt.bak" -Force
$utf8 = New-Object System.Text.UTF8Encoding($false)

$contactsNav = @'
package com.sentinel.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.sentinel.presentation.contacts.ContactFormScreen
import com.sentinel.presentation.contacts.ContactsScreen

/**
 * Emergency-contact destinations, kept out of SentinelNavHost so the main
 * graph does not grow with every feature.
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
        ContactFormScreen(
            onNavigateBack = { navController.popBackStack() },
            onSaved = { navController.popBackStack() }
        )
    }
}
'@
[System.IO.File]::WriteAllText($target, $contactsNav, $utf8)

Write-Host "Module 12f done: form wired into navigation." -ForegroundColor Green