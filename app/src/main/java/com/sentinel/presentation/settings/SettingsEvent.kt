package com.sentinel.presentation.settings

/** One-shot commands from the Settings ViewModel to its screen. */
sealed interface SettingsEvent {
    /** Logout finished; the screen should navigate to Login. */
    data object LoggedOut : SettingsEvent

    data object HistoryCleared : SettingsEvent

    data class Message(val text: String) : SettingsEvent
}
