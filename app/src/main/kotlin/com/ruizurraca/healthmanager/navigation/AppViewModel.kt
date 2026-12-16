package com.ruizurraca.healthmanager.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.navigation.StartDestination
import com.ruizurraca.healthmanager.core.domain.navigation.StartDestinationPolicy
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * The start destination, resolved from what the device actually holds.
 *
 * `null` while unresolved, so the screen can hold a blank frame instead of flashing the onboarding to
 * a user who already completed it — the defect this replaces showed onboarding on every launch
 * because the policy was imported and never called.
 */
@HiltViewModel
class AppViewModel
    @Inject
    constructor(
        private val settings: SettingsRepository,
    ) : ViewModel() {
        val start: StateFlow<StartDestination?> =
            flow {
                val completed =
                    runCatching { settings.settings.first().onboardingCompleted }.getOrDefault(false)
                // The permission snapshot no longer decides the destination (P9-07): a completed
                // onboarding opens the dashboard even with zero grants, so retained data stays
                // reachable after an unlink.
                emit(StartDestinationPolicy.resolve(completed))
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }
