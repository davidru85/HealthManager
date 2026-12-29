package com.ruizurraca.healthmanager.feature.exercise

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseCardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The Exercise card's state, owned by its type module (ADR-034). `stateIn(WhileSubscribed(5_000))`
 * keeps the last value across a configuration change without holding a collector.
 */
@HiltViewModel
class ExerciseCardViewModel
    @Inject
    constructor(
        observeCard: ObserveExerciseCardUseCase,
        formatters: Formatters,
    ) : ViewModel() {
        /** Whether the current state renders saved rows, for the startup budget (P10-01). */
        val hasCachedContent: Boolean
            get() = state.value.hasCachedContent()

        val state: StateFlow<ExerciseCardUiState> =
            observeCard()
                .map { card -> ExerciseCardMapper(formatters).map(card) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = ExerciseCardUiState.Loading,
                )

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

private fun ExerciseCardUiState.hasCachedContent(): Boolean =
    when (this) {
        is ExerciseCardUiState.Content -> true
        is ExerciseCardUiState.PermissionMissing -> cached != null
        is ExerciseCardUiState.Importing -> content != null
        ExerciseCardUiState.Loading,

        ExerciseCardUiState.NoData,

        ExerciseCardUiState.NotSynced,

        is ExerciseCardUiState.Failed,
        -> false
    }
