package com.ruizurraca.healthmanager.feature.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveSleepCardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The Sleep card's state, owned by its type module (ADR-034). `stateIn(WhileSubscribed(5_000))`
 * keeps the last value across a configuration change without holding a collector.
 */
@HiltViewModel
class SleepCardViewModel
    @Inject
    constructor(
        observeCard: ObserveSleepCardUseCase,
        formatters: Formatters,
    ) : ViewModel() {
        /** Whether the current state renders saved rows, for the startup budget (P10-01). */
        val hasCachedContent: Boolean
            get() = state.value.hasCachedContent()

        val state: StateFlow<SleepCardUiState> =
            observeCard()
                .map { card -> SleepCardMapper(formatters).map(card) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = SleepCardUiState.Loading,
                )

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

private fun SleepCardUiState.hasCachedContent(): Boolean =
    when (this) {
        is SleepCardUiState.Content -> true
        is SleepCardUiState.PermissionMissing -> cached != null
        is SleepCardUiState.Importing -> content != null
        SleepCardUiState.Loading,

        SleepCardUiState.NoData,

        SleepCardUiState.NotSynced,

        is SleepCardUiState.Failed,
        -> false
    }
