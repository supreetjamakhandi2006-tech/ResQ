package com.sentinel.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.sentinel.presentation.settings.SettingsScreen

/** Settings destination, kept out of SentinelNavHost like contactsGraph. */
fun NavGraphBuilder.settingsGraph(navController: NavHostController) {
    composable(Screen.Settings.route) {
        SettingsScreen(
            onNavigateBack = { navController.popBackStack() },
            onLoggedOut = {
                navController.navigate(Screen.Login.route) {
                    // Clear the whole stack so Back cannot return to signed-in screens.
                    popUpTo(navController.graph.id) { inclusive = true }
                }
            }
        )
    }
}