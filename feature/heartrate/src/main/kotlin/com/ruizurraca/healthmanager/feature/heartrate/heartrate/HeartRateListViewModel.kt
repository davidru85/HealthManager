package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveHeartRateListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.ui.hasCachedContent
import com.ruizurraca.healthmanager.core.ui.requestManualSync
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** The heart-rate list state. */
@HiltViewModel
class HeartRateListViewModel
    @Inject
    constructor(
        private val loadOlderDeps: com.ruizurraca.healthmanager.core.ui.LoadOlderDeps,
        observeList: ObserveHeartRateListUseCase,
        private val requestSync: RequestSyncUseCase,
        formatters: Formatters,
        dates: DateFormatters,
        labels: HeartRateListLabels,
    ) : ViewModel() {
        private val mapper = HeartRateListMapper(formatters, dates, labels)

        val state: StateFlow<MetricsUiState<List<HeartRateListRow>>> =
            observeList()
                .map { card ->
                    val days = card.content
                    if (days == null) {
                        return@map com.ruizurraca.healthmanager.core.ui.metricsStateFor(
                            null,
                            card.phase,
                            card.lastError,
                        )
                    }
                    val rows = mapper.rows(days)
                    com.ruizurraca.healthmanager.core.ui
                        .metricsStateFor(rows, card.phase, card.lastError)
                }.stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = MetricsUiState.Loading,
                )

        /**
         * True while a sync runs **and** this type's cache is not recent: with a Room-backed result
         * refreshed under seven days ago the header shows no progress line (P17-01).
         */
        val running: StateFlow<Boolean> =
            loadOlderDeps
                .running(HealthDataType.HEART_RATE, state.map { it.hasCachedContent })
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = false,
                )

        /** P16-24: this type's own age, with the dashboard's words and 24-hour warning. */
        val freshness: StateFlow<com.ruizurraca.healthmanager.core.domain.Freshness?> =
            loadOlderDeps
                .freshness(com.ruizurraca.healthmanager.core.model.HealthDataType.HEART_RATE)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = null,
                )

        /** ADR-030: how far this type's full-history import has got, so the list can say so. */
        val importProgress: StateFlow<com.ruizurraca.healthmanager.core.model.ImportProgress?> =
            observeList()
                .map { it.importProgress }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = null,
                )

        /** ADR-032: whether the footer offers the next depth, asks for access, spins, or is absent. */
        val loadOlder: StateFlow<com.ruizurraca.healthmanager.core.model.LoadOlderState> =
            loadOlderDeps
                .observe(HealthDataType.HEART_RATE)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN,
                )

        fun onLoadOlder() {
            loadOlderDeps.load(HealthDataType.HEART_RATE)
        }

        fun onAccessResult() {
            loadOlderDeps.accessResult(HealthDataType.HEART_RATE)
        }

        fun refresh() {
            requestManualSync(requestSync)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
