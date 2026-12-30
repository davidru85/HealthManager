package com.ruizurraca.healthmanager.feature.exercise.exercise

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ExerciseDetailPhase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveExerciseDetailUseCase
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
import javax.inject.Inject

/** The exercise detail state; the heart-rate card obeys P11-15's empty rule. */
@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class ExerciseDetailViewModel
    @Inject
    constructor(
        private val observeDetail: ObserveExerciseDetailUseCase,
        private val observeHeartRateRange: ObserveHeartRateRangeUseCase,
        private val requestSync: RequestSyncUseCase,
        formatters: Formatters,
        dates: DateFormatters,
        rowLabels: ExerciseDetailRowLabels,
        private val heartRateMapper: HeartRateChartCardMapper,
        private val syncDeps: com.ruizurraca.healthmanager.core.ui.DetailSyncDeps,
        savedState: SavedStateHandle,
    ) : ViewModel() {
        private val sessionId: String = savedState.get<String>("sessionId").orEmpty()

        private val mapper = ExerciseDetailMapper(formatters, dates, rowLabels)

        private val detail = observeDetail(sessionId)

        val state: StateFlow<MetricsUiState<ExerciseDetailUi?>> =
            detail
                .map { d ->
                    if (d.phase == ExerciseDetailPhase.NO_DATA) {
                        null
                    } else {
                        mapper.map(d)
                    }
                }.let { content ->
                    com.ruizurraca.healthmanager.core.ui.detailStateFlow(
                        content = content,
                        typeState = syncDeps.state(com.ruizurraca.healthmanager.core.model.HealthDataType.EXERCISE),
                    )
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = MetricsUiState.Loading,
                )

        /** The session's own interval; absent when nothing was recorded inside it. */
        val heartRate: StateFlow<HeartRateChartCardUi?> =
            detail
                .flatMapLatest { d ->
                    val session = d.session
                    if (session == null) {
                        flowOf(null)
                    } else {
                        observeHeartRateRange(
                            session.start,
                            session.end,
                            session.startOffsetSeconds,
                            session.endOffsetSeconds,
                        ).map { range ->
                            range?.let { heartRateMapper.map(it) }
                        }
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
                    com.ruizurraca.healthmanager.core.model.HealthDataType.EXERCISE,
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
