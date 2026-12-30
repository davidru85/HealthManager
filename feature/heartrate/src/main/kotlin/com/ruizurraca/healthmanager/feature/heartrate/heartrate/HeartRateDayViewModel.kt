package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateDayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateRangeUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardMapper
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardUi
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.ui.hasCachedContent
import com.ruizurraca.healthmanager.core.ui.requestManualSync
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.format.DateTimeParseException
import javax.inject.Inject

/** The day detail state; the chart is P11-15's card and is absent when the day has no points. */
@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class HeartRateDayViewModel
    @Inject
    constructor(
        private val observeDay: ObserveHeartRateDayUseCase,
        private val observeRange: ObserveHeartRateRangeUseCase,
        private val requestSync: RequestSyncUseCase,
        formatters: Formatters,
        dates: DateFormatters,
        labels: HeartRateListLabels,
        private val heartRateMapper: com.ruizurraca.healthmanager.core.ui.HeartRateChartCardMapper,
        savedState: SavedStateHandle,
        private val syncDeps: com.ruizurraca.healthmanager.core.ui.DetailSyncDeps,
    ) : ViewModel() {
        /** A malformed date is null, and the screen renders its header plus No records. */
        private val date: LocalDate? =
            savedState.get<String>("date")?.let {
                try {
                    LocalDate.parse(it)
                } catch (_: DateTimeParseException) {
                    null
                }
            }

        private val mapper = HeartRateDayMapper(formatters, dates, labels)

        private val day =
            date?.let { observeDay(it) } ?: flowOf(null)

        val state: StateFlow<MetricsUiState<HeartRateDayUi>> =
            com.ruizurraca.healthmanager.core.ui
                .detailStateFlow(
                    // A day with neither a summary nor a range is empty: the phase then decides
                    // whether the honest line is "no readings", "not synced" or "failed".
                    content =
                        day.map { value ->
                            value?.takeIf { it.summary != null || it.range != null }?.let { mapper.map(it) }
                        },
                    typeState = syncDeps.state(com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE),
                ).stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = MetricsUiState.Loading,
                )

        val heartRate: StateFlow<HeartRateChartCardUi?> =
            day
                .flatMapLatest { value ->
                    val range = value?.range
                    if (range == null) {
                        flowOf(null)
                    } else {
                        observeRange(range.start, range.end).map { r -> r?.let { heartRateMapper.map(it) } }
                    }
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = null,
                )

        /**
         * P17-02: the shared progress line. Automatic runs stay silent over a recent cache (P17-01);
         * a sync the user started from this screen's refresh or retry always shows it.
         */
        val progress: StateFlow<Boolean> =
            syncDeps
                .running(
                    com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE,
                    state.map { it.hasCachedContent },
                ).stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = false,
                )

        fun refresh() {
            requestManualSync(requestSync)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
