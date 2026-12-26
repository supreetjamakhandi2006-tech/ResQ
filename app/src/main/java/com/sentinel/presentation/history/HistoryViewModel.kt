package com.sentinel.presentation.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sentinel.domain.usecase.alerts.ObserveEmergencyAlertsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** Exposes the signed-in user's live incident history. */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    observeAlerts: ObserveEmergencyAlertsUseCase
) : ViewModel() {

    val uiState: StateFlow<HistoryUiState> = observeAlerts()
        .map { alerts -> HistoryUiState(alerts = alerts, isLoading = false) }
        .catch { emit(HistoryUiState(isLoading = false, errorMessage = LOAD_ERROR_MESSAGE)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = HistoryUiState()
        )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val LOAD_ERROR_MESSAGE = "Could not load incident history."
    }
}
