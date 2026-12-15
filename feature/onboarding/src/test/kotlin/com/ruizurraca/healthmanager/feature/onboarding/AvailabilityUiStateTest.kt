package com.ruizurraca.healthmanager.feature.onboarding

import com.ruizurraca.healthmanager.core.model.HealthAvailability
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Whether the user may continue is the whole purpose of this screen, so it is pinned case by case. */
class AvailabilityUiStateTest {
    @Test
    fun `given checking then the user cannot continue and no message is shown`() {
        val state = AvailabilityUiState(checking = true, availability = null)

        assertFalse(state.canContinue)
        // A conclusion before the query finishes would flash "unavailable" at every launch.
        assertFalse(state.blocksWithMessage)
    }

    @Test
    fun `given available then the user can continue`() {
        val state = AvailabilityUiState(checking = false, availability = HealthAvailability.AVAILABLE)

        assertTrue(state.canContinue)
        assertFalse(state.blocksWithMessage)
    }

    @Test
    fun `given update required then the user cannot continue and sees a message`() {
        val state = AvailabilityUiState(checking = false, availability = HealthAvailability.UPDATE_REQUIRED)

        assertFalse(state.canContinue)
        assertTrue(state.blocksWithMessage)
    }

    @Test
    fun `given unavailable then the user cannot continue and sees a message`() {
        val state = AvailabilityUiState(checking = false, availability = HealthAvailability.UNAVAILABLE)

        assertFalse(state.canContinue)
        assertTrue(state.blocksWithMessage)
    }

    @Test
    fun `given an unchecked state then nothing is claimed`() {
        val state = AvailabilityUiState()

        assertEquals(true, state.checking)
        assertFalse(state.canContinue)
    }
}
