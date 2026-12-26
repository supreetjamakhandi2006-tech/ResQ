package com.sentinel.presentation.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sentinel.domain.usecase.auth.ObserveSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

/** Where the splash screen sends the user once the session is known. */
enum class SplashDestination { LOGIN, HOME }

/**
 * Decides the first real screen from the persisted session.
 *
 * [destination] is null while loading, then emits exactly once. The
 * minimum display time stops the splash from flashing past on fast devices.
 */
@HiltViewModel
class SplashViewModel @Inject constructor(
    observeSession: ObserveSessionUseCase
) : ViewModel() {

    val destination: StateFlow<SplashDestination?> = flow<SplashDestination?> {
        val user = observeSession().first()
        delay(MIN_DISPLAY_MILLIS)
        emit(if (user != null) SplashDestination.HOME else SplashDestination.LOGIN)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    private companion object {
        const val MIN_DISPLAY_MILLIS = 1_200L
    }
}