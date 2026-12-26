package com.sentinel.presentation.history

import com.sentinel.domain.model.EmergencyAlert

/** Everything the incident-history screen needs to render. */
data class HistoryUiState(
    val alerts: List<EmergencyAlert> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null
)
