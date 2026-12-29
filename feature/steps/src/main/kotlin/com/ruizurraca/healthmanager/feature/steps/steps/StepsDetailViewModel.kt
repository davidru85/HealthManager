package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveStepsDayUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.ui.requestManualSync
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
        private val observeTypeState: com.ruizurraca.healthmanager.core.domain.usecase.ObserveTypeStateUseCase,
        private val requestSync: com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase,
    ) : ViewModel() {
        private val date: LocalDate? =
            savedState.get<String>(DATE_ARG)?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            }

        val state: StateFlow<MetricsUiState<StepsDayContent>> =
            (
                date?.let { day ->
                    // P16-26: the detail's content and the type's state become one honest state, so
                    // "no records" is never shown for a type that never synced or that failed.
                    com.ruizurraca.healthmanager.core.ui
                        .detailStateFlow(
                            content =
                                observeDay(day).map { detail ->
                                    val now = clock.instant().atZone(deviceZone())
                                    val mapped =
                                        StepsDayMapper(
                                            formatters,
                                            today = now.toLocalDate(),
                                            hourOfNow = now.hour,
                                            labels = labels,
                                        ).map(detail)
                                    com.ruizurraca.healthmanager.core.ui
                                        .contentOrNull(mapped)
                                },
                            typeState = observeTypeState(HealthDataType.STEPS),
                        ).distinctUntilChanged()
                } ?: flowOf(MetricsUiState.NoData)
            ).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = MetricsUiState.Loading,
            )

        fun refresh() {
            requestManualSync(requestSync)
        }

        private companion object {
            const val DATE_ARG = "date"
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
