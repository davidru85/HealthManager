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
        private val healthAccess: HealthAccessRepository,
    ) : ViewModel() {
        val start: StateFlow<StartDestination?> =
            flow {
                val completed =
                    runCatching { settings.settings.first().onboardingCompleted }.getOrDefault(false)
                // A failure reading permissions must not leave the app on a blank frame forever; with
                // no known grants the onboarding is the only useful screen, and it can retry.
                val granted =
                    runCatching { healthAccess.permissionState().grantedTypes.size }.getOrDefault(0)
                emit(StartDestinationPolicy.resolve(completed, granted))
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    }
