package com.ruizurraca.healthmanager.feature.onboarding

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.PermissionState
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The mapping is where "how many permissions are enough" is decided, so it is asserted directly. */
class OnboardingMappersTest {
    private fun state(vararg granted: HealthDataType) =
        PermissionState(
            grantedTypes = granted.toSet(),
            backgroundGranted = true,
            historyGranted = true,
            backgroundFeatureAvailable = true,
            historyFeatureAvailable = true,
        )

    @Test
    fun `given two granted types then both rows are ticked and the user can continue`() {
        val ui = OnboardingMappers.permissions(state(HealthDataType.STEPS, HealthDataType.SLEEP))

        assertTrue(ui.canContinue)
        assertEquals(2, ui.rows.count { it.granted })
    }

    @Test
    fun `given no granted type then the user cannot continue`() {
        val ui = OnboardingMappers.permissions(state())

        assertFalse(ui.canContinue)
    }

    @Test
    fun `given an empty grant after the prompt then the message appears`() {
        val ui = OnboardingMappers.afterPrompt(state(), systemWillAskAgain = true)

        assertTrue(ui.showDeniedMessage)
        assertFalse(ui.showSettingsButton)
    }

    @Test
    fun `given the system will not ask again then the settings button appears`() {
        val ui = OnboardingMappers.afterPrompt(state(), systemWillAskAgain = false)

        assertTrue(ui.showSettingsButton)
    }

    @Test
    fun `given a partial grant after the prompt then nothing is treated as a denial`() {
        val ui = OnboardingMappers.afterPrompt(state(HealthDataType.WEIGHT), systemWillAskAgain = true)

        assertTrue(ui.canContinue)
        assertFalse(ui.showDeniedMessage)
        assertFalse(ui.showSettingsButton)
    }
}
