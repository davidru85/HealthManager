package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsDayUseCase
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * The day detail's state. The date comes from the route through [SavedStateHandle]; a malformed
 * argument is null and the screen renders its header plus `No records`, never a crash.
 */
@HiltViewModel
class StepsDetailViewModel
    @Inject
    constructor(
        observeDay: ObserveStepsDayUseCase,
        formatters: Formatters,
        savedState: SavedStateHandle,
        private val clock: Clock,
        private val deviceZone: @JvmSuppressWildcards () -> ZoneId,
        private val labels: StepsDayLabels,
    ) : ViewModel() {
        private val date: LocalDate? =
            savedState.get<String>(DATE_ARG)?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            }

        val state: StateFlow<MetricsUiState<StepsDayContent>> =
            (
                date?.let { day ->
                    observeDay(day)
                        .map { detail ->
                            val now = clock.instant().atZone(deviceZone())
                            StepsDayMapper(
                                formatters,
                                today = now.toLocalDate(),
                                hourOfNow = now.hour,
                                labels = labels,
                            ).map(detail)
                        }
                        // A detail does not carry the phase, so an identical re-emission is the same screen.
                        .distinctUntilChanged()
                } ?: flowOf(MetricsUiState.NoData)
            ).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = MetricsUiState.Loading,
            )

        private companion object {
            const val DATE_ARG = "date"
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
