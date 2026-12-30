package com.ruizurraca.healthmanager.feature.weight.weight

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.DateFormatters
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightListUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.ui.hasCachedContent
import com.ruizurraca.healthmanager.core.ui.requestManualSync
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** The weight list state; the unit system is resolved from settings, the rows and stats follow it. */
@HiltViewModel
class WeightListViewModel
    @Inject
    constructor(
        private val loadOlderDeps: com.ruizurraca.healthmanager.core.ui.LoadOlderDeps,
        observeList: ObserveWeightListUseCase,
        private val requestSync: RequestSyncUseCase,
        private val formatters: Formatters,
        private val dates: DateFormatters,
        private val unitSystem: UnitSystemResolver,
        private val localeProvider: com.ruizurraca.healthmanager.core.domain.format.LocaleProvider,
        private val settings: SettingsRepository,
        private val labels: WeightStatLabels,
    ) : ViewModel() {
        private val mapper = WeightListMapper(formatters, dates, labels)

        val state: StateFlow<MetricsUiState<WeightListUi>> =
            combine(observeList(), settings.settings) { card, appSettings ->
                val system = unitSystem.resolve(appSettings.unitsOverride, localeProvider.region())
                val entries = card.content
                if (entries == null) {
                    return@combine com.ruizurraca.healthmanager.core.ui.metricsStateFor(
                        null,
                        card.phase,
                        card.lastError,
                    )
                }
                val ui = mapper.map(entries, system)
                com.ruizurraca.healthmanager.core.ui
                    .metricsStateFor(ui, card.phase, card.lastError)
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
                .running(HealthDataType.WEIGHT, state.map { it.hasCachedContent })
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = false,
                )

        /** P16-24: this type's own age, with the dashboard's words and 24-hour warning. */
        val freshness: StateFlow<com.ruizurraca.healthmanager.core.domain.Freshness?> =
            loadOlderDeps
                .freshness(com.ruizurraca.healthmanager.core.model.HealthDataType.WEIGHT)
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
                .observe(HealthDataType.WEIGHT)
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                    initialValue = com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN,
                )

        fun onLoadOlder() {
            loadOlderDeps.load(HealthDataType.WEIGHT)
        }

        fun onAccessResult() {
            loadOlderDeps.accessResult(HealthDataType.WEIGHT)
        }

        fun refresh() {
            requestManualSync(requestSync)
        }

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }
