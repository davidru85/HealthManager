package com.ruizurraca.healthmanager.core.domain.navigation

/** Where the app opens. */
enum class StartDestination { ONBOARDING, DASHBOARD }

/**
 * The one rule that decides the start destination (docs/DESIGN.md §4, corrected by P9-07).
 *
 * Completed onboarding always opens the dashboard, **even with zero grants**. Permission snapshots
 * load asynchronously, and after an unlink the granted set is empty while the cached rows are not:
 * gating on a permission count would hide data the user still owns and send them back through
 * onboarding. The dashboard already renders permission-missing cards with their retention answer.
 *
 * An incomplete onboarding still goes to the permission step, which is where a first run starts.
 * A wipe resets `onboardingCompleted`, so it lands there too.
 */
object StartDestinationPolicy {
    /**
     * The permission count is deliberately not a parameter: it used to gate the dashboard, and
     * keeping it would invite the same bug back.
     */
    fun resolve(onboardingCompleted: Boolean): StartDestination =
        if (onboardingCompleted) StartDestination.DASHBOARD else StartDestination.ONBOARDING
}
