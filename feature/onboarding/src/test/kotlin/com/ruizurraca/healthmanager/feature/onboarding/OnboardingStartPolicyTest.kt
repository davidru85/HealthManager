package com.ruizurraca.healthmanager.feature.onboarding

import org.junit.Test
import kotlin.test.assertEquals

/**
 * The upgrade path: a user with everything already granted must not be walked through the permission
 * screens again, and a user with nothing must be.
 */
class OnboardingStartPolicyTest {
    private val all = 6

    @Test
    fun `given available with every type granted then the rationale`() {
        assertEquals(OnboardingStep.RATIONALE, OnboardingStartPolicy.resolve(true, all, all))
    }

    @Test
    fun `given update required with every type granted then availability`() {
        // A usable Health Connect is a precondition regardless of what was granted before.
        assertEquals(OnboardingStep.AVAILABILITY, OnboardingStartPolicy.resolve(false, all, all))
    }

    @Test
    fun `given available with nothing granted then permissions`() {
        assertEquals(OnboardingStep.PERMISSIONS, OnboardingStartPolicy.resolve(true, 0, all))
    }

    @Test
    fun `given available with a partial grant then permissions`() {
        assertEquals(OnboardingStep.PERMISSIONS, OnboardingStartPolicy.resolve(true, 3, all))
    }

    @Test
    fun `given available and five of six then permissions`() {
        assertEquals(OnboardingStep.PERMISSIONS, OnboardingStartPolicy.resolve(true, 5, all))
    }
}
