package com.ruizurraca.healthmanager.feature.heartrate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateCardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The HeartRate card's state, owned by its type module (ADR-034). `stateIn(WhileSubscribed(5_000))`
 * keeps the last value across a configuration change without holding a collector.
 */
@HiltViewModel
class HeartRateCardViewModel
    @Inject
    constructor(
        observeCard: ObserveHeartRateCardUseCase,
        formatters: Formatters,
    ) : ViewModel() {
        /** Whether the current state renders saved rows, for the startup budget (P10-01). */
        val hasCachedContent: Boolean
            get() = state.value.hasCachedContent()

        val state: StateFlow<HeartRateCardUiState> =
            observeCard()
                .map { card -> HeartRateCardMapper(formatters).map(card) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = HeartRateCardUiState.Loading,
                )

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

private fun HeartRateCardUiState.hasCachedContent(): Boolean =
    when (this) {
        is HeartRateCardUiState.Content -> true
        is HeartRateCardUiState.PermissionMissing -> cached != null
        is HeartRateCardUiState.Importing -> content != null
        HeartRateCardUiState.Loading,

        HeartRateCardUiState.NoData,

        HeartRateCardUiState.NotSynced,

        is HeartRateCardUiState.Failed,
        -> false
    }
