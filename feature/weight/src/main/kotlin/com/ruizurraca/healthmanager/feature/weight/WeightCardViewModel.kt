package com.ruizurraca.healthmanager.feature.weight

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveTodayUseCase
import com.ruizurraca.healthmanager.core.domain.usecase.ObserveWeightCardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The weight card's state, owned by its type module (ADR-034). It is the one card that needs the
 * unit system and the day: the override comes from settings, the region is what "system default"
 * means (without it a US reader saw kilograms), and "today" comes from the domain clock.
 */
@HiltViewModel
class WeightCardViewModel
    @Inject
    constructor(
        observeCard: ObserveWeightCardUseCase,
        observeToday: ObserveTodayUseCase,
        formatters: Formatters,
        units: UnitSystemResolver,
        localeProvider: LocaleProvider,
        settings: SettingsRepository,
    ) : ViewModel() {
        /** Whether the current state renders saved rows, for the startup budget (P10-01). */
        val hasCachedContent: Boolean
            get() = state.value.hasCachedContent()

        val state: StateFlow<WeightCardUiState> =
            combine(observeCard(), observeToday(), settings.settings) { card, day, appSettings ->
                WeightCardMapper(
                    formatters = formatters,
                    units = units,
                    unitsOverride = appSettings.unitsOverride,
                    region = localeProvider.region(),
                    today = day,
                ).map(card)
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = WeightCardUiState.Loading,
            )

        private companion object {
            const val STOP_TIMEOUT_MS = 5_000L
        }
    }

private fun WeightCardUiState.hasCachedContent(): Boolean =
    when (this) {
        is WeightCardUiState.Content -> true
        is WeightCardUiState.PermissionMissing -> cached != null
        is WeightCardUiState.Importing -> content != null
        WeightCardUiState.Loading,

        WeightCardUiState.NoData,

        WeightCardUiState.NotSynced,

        is WeightCardUiState.Failed,
        -> false
    }
