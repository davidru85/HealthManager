package com.ruizurraca.healthmanager.feature.onboarding

/** The onboarding steps, in order. The name is the navigation state, not a stored setting. */
enum class OnboardingStep { RATIONALE, AVAILABILITY, PERMISSIONS, BACKGROUND }

/**
 * Where a launch starts. On an upgrade from v1 most permissions are already granted, so making the user
 * walk through them again would be a regression dressed as onboarding.
 *
 * The rules from the spec: an unusable Health Connect starts at availability; if all six types are
 * already granted the rationale is enough (it is the step that explains what the app will do); a
 * partial or empty grant starts at the permission step.
 */
object OnboardingStartPolicy {
    fun resolve(
        available: Boolean,
        grantedTypeCount: Int,
        totalTypes: Int,
    ): OnboardingStep =
        when {
            !available -> OnboardingStep.AVAILABILITY
            grantedTypeCount >= totalTypes -> OnboardingStep.RATIONALE
            else -> OnboardingStep.PERMISSIONS
        }
}
