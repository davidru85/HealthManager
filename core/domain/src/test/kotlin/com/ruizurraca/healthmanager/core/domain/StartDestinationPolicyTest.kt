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
            StartDestinationPolicy.resolve(onboardingCompleted = true),
        )
    }

    @Test
    fun `given onboarding complete but no type permitted then the dashboard anyway`() {
        // P9-07 correction: after unlinking, the retained cards must stay reachable. A dashboard with
        // permission-missing cards is useful; sending the user back to onboarding would hide data
        // they still own. Only an incomplete onboarding goes to the permission step.
        assertEquals(
            StartDestination.DASHBOARD,
            StartDestinationPolicy.resolve(onboardingCompleted = true),
        )
    }

    @Test
    fun `given onboarding incomplete then onboarding even with permissions`() {
        assertEquals(
            StartDestination.ONBOARDING,
            StartDestinationPolicy.resolve(onboardingCompleted = false),
        )
    }

    @Test
    fun `given neither then onboarding`() {
        assertEquals(
            StartDestination.ONBOARDING,
            StartDestinationPolicy.resolve(onboardingCompleted = false),
        )
    }

    @Test
    fun `given every type permitted then the dashboard`() {
        assertEquals(
            StartDestination.DASHBOARD,
            StartDestinationPolicy.resolve(onboardingCompleted = true),
        )
    }
}
