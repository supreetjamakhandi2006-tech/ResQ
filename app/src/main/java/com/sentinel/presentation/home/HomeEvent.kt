package com.sentinel.presentation.home

/**
 * One-shot commands from the ViewModel to the Home screen.
 * Permission prompts need an Activity, so the UI layer must launch them.
 */
sealed interface HomeEvent {
    data object RequestNotificationPermission : HomeEvent
    data object RequestSmsPermission : HomeEvent
}