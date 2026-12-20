package com.ruizurraca.healthmanager.feature.metrics.steps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsDayUseCase
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId

/**
 * The day detail's state. The date comes from the route (`steps/{date}`); a malformed id is not
 * possible here because the route parser rejects it before the screen is built.
 */
class StepsDetailViewModel(
    observeDay: ObserveStepsDayUseCase,
    formatters: Formatters,
    private val date: LocalDate,
    private val clock: Clock,
    private val deviceZone: () -> ZoneId,
) : ViewModel() {
    val state: StateFlow<MetricsUiState<StepsDayContent>> =
        observeDay(date)
            .map { detail ->
                val now = clock.instant().atZone(deviceZone())
                StepsDayMapper(formatters, today = now.toLocalDate(), hourOfNow = now.hour).map(detail)
            }
            // A detail does not carry the phase, so an identical re-emission is the same screen.
            .distinctUntilChanged()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = MetricsUiState.Loading,
            )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
