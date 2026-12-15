package com.ruizurraca.healthmanager.feature.steps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsCardUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

/**
 * Maps the domain card to the UI state. `stateIn(WhileSubscribed(5_000))` keeps the card's last value
 * across a configuration change without holding a collector when nothing is visible.
 *
 * The mapper is built per emission so a midnight rollover moves "today" without recreating the
 * ViewModel; the date is supplied by a lambda the app wires to the domain clock.
 */
class StepsCardViewModel(
    observeCard: ObserveStepsCardUseCase,
    formatters: Formatters,
    private val mapperToday: () -> LocalDate,
) : ViewModel() {
    val state: StateFlow<StepsCardUiState> =
        observeCard()
            .map { card -> StepsCardMapper(formatters, mapperToday()).map(card) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = StepsCardUiState.Loading,
            )

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
