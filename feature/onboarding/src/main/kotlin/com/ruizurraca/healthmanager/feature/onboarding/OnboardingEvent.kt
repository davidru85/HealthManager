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

    data object Complete : OnboardingEvent
}
