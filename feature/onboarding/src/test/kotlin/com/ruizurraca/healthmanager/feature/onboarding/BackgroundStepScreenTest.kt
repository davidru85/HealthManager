package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/** What the user can do on this screen, case by case: that is the whole contract. */
@RunWith(RobolectricTestRunner::class)
class BackgroundStepScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(
        state: BackgroundStepUiState,
        onAllowBackground: () -> Unit = {},
        onSkip: () -> Unit = {},
        onFinish: () -> Unit = {},
    ) {
        composeRule.setContent {
            HmTheme {
                BackgroundStepScreen(
                    state = state,
                    onAllowBackground = onAllowBackground,
                    onSkipBackground = onSkip,
                    onAllowHistory = { },
                    onFinish = onFinish,
                    onBack = { },
                )
            }
        }
    }

    @Test
    fun `given undecided then finish is disabled and both choices are offered`() {
        render(
            BackgroundStepUiState.derive(
                BackgroundStepUiState.Input(true, false, true, false, BackgroundDecision.UNDECIDED, false, false),
            ),
        )

        composeRule.onNodeWithText("Finish").assertIsNotEnabled()
        composeRule.onNodeWithText("Allow background read").assertIsDisplayed()
        composeRule.onNodeWithText("Not now").assertIsDisplayed()
    }

    @Test
    fun `given a skip then finish is enabled and the reminder rationale is shown`() {
        render(
            BackgroundStepUiState.derive(
                BackgroundStepUiState.Input(true, false, true, false, BackgroundDecision.SKIPPED, false, false),
            ),
        )

        composeRule.onNodeWithText("Finish").assertIsEnabled()
        val rationale =
            "HealthManager can remind you if your data has not synced for a while. " +
                "It never shows health values in a notification."
        composeRule.onNodeWithText(rationale).assertIsDisplayed()
    }

    @Test
    fun `given background unavailable then the card is absent`() {
        render(
            BackgroundStepUiState.derive(
                BackgroundStepUiState.Input(false, false, true, false, BackgroundDecision.UNDECIDED, false, false),
            ),
        )

        composeRule.onNodeWithText("Allow background read").assertDoesNotExist()
        composeRule.onNodeWithText("Finish").assertIsEnabled()
    }

    @Test
    fun `given a granted background then the allowed state is shown`() {
        render(
            BackgroundStepUiState.derive(
                BackgroundStepUiState.Input(true, true, true, false, BackgroundDecision.UNDECIDED, false, false),
            ),
        )

        composeRule.onNodeWithText("Background read allowed").assertIsDisplayed()
    }

    @Test
    fun `given history available and not granted then its action is offered`() {
        render(
            BackgroundStepUiState.derive(
                BackgroundStepUiState.Input(true, true, true, false, BackgroundDecision.GRANTED, false, false),
            ),
        )

        composeRule.onNodeWithText("Allow history access").assertIsDisplayed()
    }

    @Test
    fun `given finish enabled then pressing it reports once`() {
        val finished = AtomicInteger()
        render(
            BackgroundStepUiState.derive(
                BackgroundStepUiState.Input(true, true, true, false, BackgroundDecision.GRANTED, false, false),
            ),
            onFinish = { finished.incrementAndGet() },
        )

        composeRule.onNodeWithText("Finish").performClick()

        assertEquals(1, finished.get())
    }
}
