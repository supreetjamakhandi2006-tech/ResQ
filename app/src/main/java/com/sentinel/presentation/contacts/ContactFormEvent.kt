package com.sentinel.presentation.contacts

/** One-shot commands from the form ViewModel to its screen. */
sealed interface ContactFormEvent {
    /** The contact was saved; the screen should close. */
    data object Saved : ContactFormEvent
}