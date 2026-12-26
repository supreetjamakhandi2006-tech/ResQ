package com.sentinel.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.sentinel.presentation.history.HistoryScreen

/** Incident-history destination, kept out of SentinelNavHost like contactsGraph. */
fun NavGraphBuilder.historyGraph(navController: NavHostController) {
    composable(Screen.History.route) {
        HistoryScreen(onNavigateBack = { navController.popBackStack() })
    }
}
