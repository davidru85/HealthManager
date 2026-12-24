package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/** What the user is told, and what they can do about it, for each availability. */
@RunWith(RobolectricTestRunner::class)
class AvailabilityScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(
        state: AvailabilityUiState,
        onContinue: () -> Unit = {},
        onOpen: () -> Unit = {},
    ) {
        composeRule.setContent {
            HmTheme {
                AvailabilityScreen(state = state, onContinue = onContinue, onOpenHealthConnect = onOpen)
            }
        }
    }

    @Test
    fun `given available then continue is shown and works`() {
        val continued =
            java.util.concurrent.atomic
                .AtomicInteger()
        composeRule.setContent {
            HmTheme {
                AvailabilityScreen(
                    state = AvailabilityUiState(checking = false, availability = HealthAvailability.AVAILABLE),
                    onContinue = { continued.incrementAndGet() },
                    onOpenHealthConnect = { },
                )
            }
        }

        composeRule.onNodeWithText("Continue").assertHasClickAction().performClick()

        assertEquals(1, continued.get())
    }

    @Test
    fun `given unavailable then the message and the Health Connect action are shown`() {
        render(AvailabilityUiState(checking = false, availability = HealthAvailability.UNAVAILABLE))

        composeRule
            .onNodeWithText("Health Connect is not available on this device.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Open Health Connect").assertIsDisplayed()
    }

    @Test
    fun `given update required then the update message is shown`() {
        render(AvailabilityUiState(checking = false, availability = HealthAvailability.UPDATE_REQUIRED))

        composeRule
            .onNodeWithText("Health Connect needs an update before HealthManager can read from it.")
            .assertIsDisplayed()
    }

    @Test
    fun `given checking then no conclusion and no action is offered`() {
        render(AvailabilityUiState(checking = true))

        composeRule.onNodeWithText("Continue").assertDoesNotExist()
        composeRule.onNodeWithText("Open Health Connect").assertDoesNotExist()
    }
}
