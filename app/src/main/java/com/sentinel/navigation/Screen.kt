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
    data object History : Screen("history")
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