package com.ruizurraca.healthmanager.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Keeps the three onboarding steps' decisions in one place. It does not request permissions itself:
 * the system dialog belongs to the Activity, so the ViewModel emits state and accepts results. That
 * keeps the whole flow testable without an Android runtime.
 */
@dagger.hilt.android.lifecycle.HiltViewModel
class OnboardingViewModel
    @javax.inject.Inject
    constructor(
        private val healthAccess: HealthAccessRepository,
        private val settings: SettingsRepository,
    ) : ViewModel() {
        private val _availability = MutableStateFlow(AvailabilityUiState())
        val availability: StateFlow<AvailabilityUiState> = _availability.asStateFlow()

        private val _permissions = MutableStateFlow(PermissionUiState())
        val permissions: StateFlow<PermissionUiState> = _permissions.asStateFlow()

        fun on(event: OnboardingEvent) {
            when (event) {
                OnboardingEvent.CheckAvailability -> checkAvailability()
                OnboardingEvent.RequestPermissions -> requestPermissions()
                OnboardingEvent.PermissionRequestStarted ->
                    _permissions.value =
                        _permissions.value.copy(requestInFlight = true)
                is OnboardingEvent.PermissionResult ->
                    _permissions.value = OnboardingMappers.afterPrompt(event.state, event.systemWillAskAgain)
                OnboardingEvent.Complete -> complete()
            }
        }

        private fun checkAvailability() {
            _availability.value = AvailabilityUiState(checking = true)
            viewModelScope.launch {
                val availability = healthAccess.availability()
                _availability.value = AvailabilityUiState(checking = false, availability = availability)
            }
        }

        private fun requestPermissions() {
            viewModelScope.launch {
                // Refresh the snapshot so the rows reflect what the system actually holds, not a cache.
                healthAccess.refreshPermissionState()
                _permissions.value =
                    OnboardingMappers.permissions(healthAccess.permissionState()).copy(requestInFlight = false)
            }
        }

        private fun complete() {
            viewModelScope.launch {
                // Background read is optional: refusing it changes the schedule, not the user's progress,
                // so it never blocks completion.
                settings.setOnboardingCompleted(true)
            }
        }
    }
