package com.ruizurraca.healthmanager.core.domain

import com.ruizurraca.healthmanager.core.domain.navigation.StartDestination
import com.ruizurraca.healthmanager.core.domain.navigation.StartDestinationPolicy
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The start destination is the first impression and the first decision: getting it wrong either
 * shows an empty dashboard before permissions exist or re-asks for consent that was already given.
 */
class StartDestinationPolicyTest {
    @Test
    fun `given onboarding complete and one type permitted then the dashboard`() {
        assertEquals(
            StartDestination.DASHBOARD,
            StartDestinationPolicy.resolve(onboardingCompleted = true, permittedTypeCount = 1),
        )
    }

    @Test
    fun `given onboarding complete but no type permitted then onboarding`() {
        // A dashboard with nothing it may read is a dead end; the permission step is the only action.
        assertEquals(
            StartDestination.ONBOARDING,
            StartDestinationPolicy.resolve(onboardingCompleted = true, permittedTypeCount = 0),
        )
    }

    @Test
    fun `given onboarding incomplete then onboarding even with permissions`() {
        assertEquals(
            StartDestination.ONBOARDING,
            StartDestinationPolicy.resolve(onboardingCompleted = false, permittedTypeCount = 6),
        )
    }

    @Test
    fun `given neither then onboarding`() {
        assertEquals(
            StartDestination.ONBOARDING,
            StartDestinationPolicy.resolve(onboardingCompleted = false, permittedTypeCount = 0),
        )
    }

    @Test
    fun `given every type permitted then the dashboard`() {
        assertEquals(
            StartDestination.DASHBOARD,
            StartDestinationPolicy.resolve(onboardingCompleted = true, permittedTypeCount = 6),
        )
    }
}
