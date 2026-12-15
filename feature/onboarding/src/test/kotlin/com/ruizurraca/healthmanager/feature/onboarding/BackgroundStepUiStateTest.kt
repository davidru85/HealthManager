package com.ruizurraca.healthmanager.feature.onboarding

import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Each rule is asserted from the perspective of what the user can do: an undecided available feature
 * must block Finish, an unavailable one must not, and a denial must never block it.
 */
class BackgroundStepUiStateTest {
    private fun derive(
        backgroundAvailable: Boolean = true,
        backgroundGranted: Boolean = false,
        historyAvailable: Boolean = true,
        historyGranted: Boolean = false,
        decision: BackgroundDecision = BackgroundDecision.UNDECIDED,
        requestInFlight: Boolean = false,
        finishing: Boolean = false,
    ) = BackgroundStepUiState.derive(
        BackgroundStepUiState.Input(
            backgroundFeatureAvailable = backgroundAvailable,
            backgroundGranted = backgroundGranted,
            historyFeatureAvailable = historyAvailable,
            historyGranted = historyGranted,
            decision = decision,
            requestInFlight = requestInFlight,
            finishing = finishing,
        ),
    )

    @Test
    fun `given background available and undecided then finish is disabled`() {
        val state = derive()

        assertTrue(state.backgroundVisible)
        assertFalse(state.finishEnabled)
    }

    @Test
    fun `given background granted then finish is enabled`() {
        val state = derive(backgroundGranted = true)

        assertEquals(BackgroundDecision.GRANTED, state.backgroundStatus)
        assertTrue(state.finishEnabled)
    }

    @Test
    fun `given background skipped then finish is enabled and the notification rationale appears`() {
        val state = derive(decision = BackgroundDecision.SKIPPED)

        assertEquals(BackgroundDecision.SKIPPED, state.backgroundStatus)
        assertTrue(state.finishEnabled)
        assertTrue(state.notificationRationaleVisible)
    }

    @Test
    fun `given background granted then no notification rationale is offered`() {
        val state = derive(backgroundGranted = true)

        assertFalse(state.notificationRationaleVisible)
    }

    @Test
    fun `given background unavailable then the card is hidden and finish is enabled`() {
        val state = derive(backgroundAvailable = false)

        // Asking for a feature the device does not have is noise, and it must not block the flow.
        assertFalse(state.backgroundVisible)
        assertEquals(BackgroundDecision.SKIPPED, state.backgroundStatus)
        assertTrue(state.finishEnabled)
        assertFalse(state.notificationRationaleVisible)
    }

    @Test
    fun `given history unavailable then its card is hidden`() {
        val state = derive(backgroundGranted = true, historyAvailable = false)

        assertFalse(state.historyVisible)
    }

    @Test
    fun `given history granted then the card shows it as granted`() {
        val state = derive(backgroundGranted = true, historyGranted = true)

        assertTrue(state.historyVisible)
        assertTrue(state.historyGranted)
    }

    @Test
    fun `given a request in flight then finish is disabled even when decided`() {
        val state = derive(backgroundGranted = true, requestInFlight = true)

        assertFalse(state.finishEnabled)
    }

    @Test
    fun `given finishing then finish is disabled to avoid a double submit`() {
        val state = derive(backgroundGranted = true, finishing = true)

        assertFalse(state.finishEnabled)
    }
}
