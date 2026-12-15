package com.ruizurraca.healthmanager.feature.onboarding

import com.ruizurraca.healthmanager.core.model.PermissionState

/** What the screen reports to its ViewModel; a sealed set so a new event is a compile error. */
sealed interface OnboardingEvent {
    data object CheckAvailability : OnboardingEvent

    data object RequestPermissions : OnboardingEvent

    data class PermissionResult(
        val state: PermissionState,
        val systemWillAskAgain: Boolean,
    ) : OnboardingEvent

    data object PermissionRequestStarted : OnboardingEvent

    /** The system dialog returned the permissions it actually granted. */
    data class PermissionsReturned(
        val granted: Set<String>,
    ) : OnboardingEvent

    /** The user chose to skip or grant the background permission; the step records the choice. */
    data class BackgroundDecided(
        val decision: BackgroundDecision,
    ) : OnboardingEvent

    data object Complete : OnboardingEvent
}
