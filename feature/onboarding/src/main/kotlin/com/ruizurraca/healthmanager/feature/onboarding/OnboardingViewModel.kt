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

        private val _backgroundDecision = MutableStateFlow(BackgroundDecision.UNDECIDED)
        val backgroundDecision: StateFlow<BackgroundDecision> = _backgroundDecision.asStateFlow()

        private val _permissions = MutableStateFlow(PermissionUiState())
        val permissions: StateFlow<PermissionUiState> = _permissions.asStateFlow()

        private val _step = MutableStateFlow(OnboardingStep.RATIONALE)
        val step: StateFlow<OnboardingStep> = _step.asStateFlow()

        /**
         * True once the completion has been written. The route navigates on this and not on the tap:
         * navigating destroys the ViewModel, so doing it first cancelled the write (QA-019). P7-126
         * specifies the same order — complete, then emit `Finished`.
         */
        private val _finished = MutableStateFlow(false)
        val finished: StateFlow<Boolean> = _finished.asStateFlow()

        /**
         * The last snapshot the repository gave us. The background step draws its cards from this and
         * nothing ever supplied it before, so both cards were permanently hidden.
         */
        private val _permissionState = MutableStateFlow<com.ruizurraca.healthmanager.core.model.PermissionState?>(null)
        val permissionState: StateFlow<com.ruizurraca.healthmanager.core.model.PermissionState?> =
            _permissionState.asStateFlow()

        private var initialized = false

        /**
         * How many dialogs in a row came back with nothing granted. P7-02: the settings shortcut is
         * offered after the second, because until then re-asking is what works; any grant resets it.
         */
        private var consecutiveEmptyResults = 0

        /**
         * Set by the first [complete]. The Finish button stays enabled until navigation happens, so a
         * second press is a real possibility and used to record the completion twice.
         */
        private var completionRequested = false

        /**
         * Decides where to start, once. Idempotent on purpose: a recomposition must not jump the user
         * forward or backward mid-flow.
         */
        fun initialize() {
            if (initialized) return
            initialized = true
            viewModelScope.launch {
                // A device without a usable Health Connect service throws here. Without this guard the
                // launch dies and the screen keeps whatever it had: the user sees a step that can
                // never finish, with no message. The exception is reported as "unavailable" instead.
                val availability =
                    runCatching { healthAccess.availability() }
                        .getOrDefault(com.ruizurraca.healthmanager.core.model.HealthAvailability.UNAVAILABLE)
                _availability.value = AvailabilityUiState(checking = false, availability = availability)
                val state = runCatching { healthAccess.permissionState() }.getOrNull()
                _permissionState.value = state
                _permissions.value =
                    if (state == null) {
                        PermissionUiState()
                    } else {
                        OnboardingMappers.permissions(state)
                    }
                _step.value =
                    OnboardingStartPolicy.resolve(
                        available =
                            availability ==
                                com.ruizurraca.healthmanager.core.model.HealthAvailability.AVAILABLE,
                        grantedTypeCount = state?.grantedTypes?.size ?: 0,
                        totalTypes = com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER.size,
                    )
            }
        }

        fun goTo(step: OnboardingStep) {
            _step.value = step
        }

        fun on(event: OnboardingEvent) {
            when (event) {
                OnboardingEvent.CheckAvailability -> checkAvailability()
                OnboardingEvent.RequestPermissions -> requestPermissions()
                OnboardingEvent.PermissionRequestStarted ->
                    _permissions.value =
                        _permissions.value.copy(requestInFlight = true)
                is OnboardingEvent.PermissionsReturned -> onPermissionsReturned()
                is OnboardingEvent.BackgroundDecided -> _backgroundDecision.value = event.decision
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
                val state = healthAccess.permissionState()
                _permissionState.value = state
                _permissions.value =
                    OnboardingMappers.permissions(state).copy(requestInFlight = false)
            }
        }

        /**
         * After the system dialog: re-read the real snapshot rather than trusting the returned set,
         * because Health Connect is the authority on what is held. A grant moves the flow forward; an
         * empty one shows the denial message, and the settings shortcut appears only once re-asking
         * has stopped working.
         */
        private fun onPermissionsReturned() {
            viewModelScope.launch {
                runCatching { healthAccess.refreshPermissionState() }
                val state = runCatching { healthAccess.permissionState() }.getOrNull()
                _permissionState.value = state
                if (state == null) {
                    _permissions.value = PermissionUiState()
                    return@launch
                }
                // `afterPrompt` is the only mapper that can set `showDeniedMessage` and the settings
                // shortcut; the plain one made a denial indistinguishable from "not asked yet".
                val prompt = OnboardingMappers.afterPrompt(state, systemWillAskAgain = true)
                if (prompt.canContinue) {
                    // Any grant resets the streak: the user is no longer stuck on the same dialog.
                    consecutiveEmptyResults = 0
                    _permissions.value = prompt
                    _step.value = OnboardingStep.BACKGROUND
                } else {
                    consecutiveEmptyResults += 1
                    // QA-023: this path used to pass `systemWillAskAgain = false`, so the shortcut
                    // appeared on the very first denial. P7-02 wants two consecutive empty results.
                    _permissions.value =
                        OnboardingMappers.afterPrompt(
                            state,
                            systemWillAskAgain = consecutiveEmptyResults < EMPTY_RESULTS_BEFORE_SETTINGS,
                        )
                }
            }
        }

        /** The Health Connect permission set to ask for; resolved by the repository, not guessed. */
        fun permissionsToRequest(): Set<String> =
            healthAccess.permissionsToRequest(
                com.ruizurraca.healthmanager.core.model.HealthPermissionRequest(
                    // Only what is still missing; background has its own step and request (P7).
                    types =
                        com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER
                            .toSet() - _permissionState.value?.grantedTypes.orEmpty(),
                    includeBackground = false,
                    includeOptional = true,
                ),
            )

        /** The background step's own request: the background read, without the data types again. */
        fun backgroundPermissions(): Set<String> =
            healthAccess.permissionsToRequest(
                com.ruizurraca.healthmanager.core.model.HealthPermissionRequest(
                    types = emptySet(),
                    includeBackground = true,
                    includeOptional = false,
                ),
            )

        /** The history request: without it an import is capped at 30 days. */
        fun historyPermissions(): Set<String> =
            healthAccess.permissionsToRequest(
                com.ruizurraca.healthmanager.core.model.HealthPermissionRequest(
                    types = emptySet(),
                    includeHistory = true,
                    includeOptional = false,
                ),
            )

        private fun complete() {
            if (completionRequested) return
            completionRequested = true
            viewModelScope.launch {
                // Background read is optional: refusing it changes the schedule, not the user's progress,
                // so it never blocks completion.
                settings.setOnboardingCompleted(true)
                // Published only after the write returned: the route navigates on this flag, so the
                // cancel-on-destroy that follows cannot drop the completion (QA-019).
                _finished.value = true
            }
        }

        private companion object {
            /** P7-02: re-asking works until it does not; the second empty result is the signal. */
            const val EMPTY_RESULTS_BEFORE_SETTINGS = 2
        }
    }
