package com.ruizurraca.healthmanager.feature.calories

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveCaloriesCardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The Calories card's state, owned by its type module (ADR-034). `stateIn(WhileSubscribed(5_000))`
 * keeps the last value across a configuration change without holding a collector.
 */
@HiltViewModel
class CaloriesCardViewModel
    @Inject
    constructor(
        observeCard: ObserveCaloriesCardUseCase,
        formatters: Formatters,
    ) : ViewModel() {
        /** Whether the current state renders saved rows, for the startup budget (P10-01). */
        val hasCachedContent: Boolean
            get() = state.value.hasCachedContent()

        val state: StateFlow<CaloriesCardUiState> =
            observeCard()
                .map { card -> CaloriesCardMapper(formatters).map(card) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = CaloriesCardUiState.Loading,
                )

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

private fun CaloriesCardUiState.hasCachedContent(): Boolean =
    when (this) {
        is CaloriesCardUiState.Content -> true
        is CaloriesCardUiState.PermissionMissing -> cached != null
        is CaloriesCardUiState.Importing -> content != null
        CaloriesCardUiState.Loading,

        CaloriesCardUiState.NoData,

        CaloriesCardUiState.NotSynced,

        is CaloriesCardUiState.Failed,
        -> false
    }
