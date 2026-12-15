package com.ruizurraca.healthmanager.core.domain.navigation

/** Where the app opens. */
enum class StartDestination { ONBOARDING, DASHBOARD }

/**
 * The one rule that decides the start destination (docs/DESIGN.md §4): the dashboard needs both a
 * completed onboarding **and** at least one permitted type. A dashboard that may read nothing is a
 * dead end, so in that case the permission step is the only useful screen.
 */
object StartDestinationPolicy {
    fun resolve(
        onboardingCompleted: Boolean,
        permittedTypeCount: Int,
    ): StartDestination =
        if (onboardingCompleted && permittedTypeCount > 0) StartDestination.DASHBOARD else StartDestination.ONBOARDING
}
