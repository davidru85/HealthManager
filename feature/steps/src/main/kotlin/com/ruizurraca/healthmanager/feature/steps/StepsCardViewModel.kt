package com.ruizurraca.healthmanager.feature.steps

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsCardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

/**
 * The steps card's state, owned by its type module (ADR-034). `stateIn(WhileSubscribed(5_000))`
 * keeps the card's last value across a configuration change without holding a collector when
 * nothing is visible; the mapper is built per emission so a midnight rollover moves "today".
 */
@HiltViewModel
class StepsCardViewModel
    @Inject
    constructor(
        observeCard: ObserveStepsCardUseCase,
        formatters: Formatters,
        private val mapperToday: () -> LocalDate,
    ) : ViewModel() {
        /** Whether the current state renders saved rows, for the startup budget (P10-01). */
        val hasCachedContent: Boolean
            get() = state.value.hasCachedContent()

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

private fun StepsCardUiState.hasCachedContent(): Boolean =
    when (this) {
        is StepsCardUiState.Content -> true
        is StepsCardUiState.PermissionMissing -> cached != null
        is StepsCardUiState.Importing -> content != null
        StepsCardUiState.Loading,

        StepsCardUiState.NoData,

        StepsCardUiState.NotSynced,

        is StepsCardUiState.Failed,
        -> false
    }
