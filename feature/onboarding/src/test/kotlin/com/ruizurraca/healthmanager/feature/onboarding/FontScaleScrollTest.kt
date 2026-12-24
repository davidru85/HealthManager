package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * At a 200 % font scale the action buttons sat below the viewport with no way to reach them: the root
 * column did not scroll. Each screen must be scrollable, so a control can always be brought into view.
 */
@RunWith(RobolectricTestRunner::class)
class FontScaleScrollTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun content(block: @androidx.compose.runtime.Composable () -> Unit) {
        composeRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                LocalDensity provides Density(density = 1f, fontScale = 2f),
            ) {
                HmTheme { block() }
            }
        }
    }

    @Test
    fun `given font scale two then the rationale action is reachable by scrolling`() {
        content { RationaleScreen(onContinue = {}, onOpenPrivacyPolicy = {}) }

        composeRule.onNodeWithText("Continue").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `given font scale two then the availability action is reachable`() {
        content {
            AvailabilityScreen(
                state = AvailabilityUiState(checking = false, availability = HealthAvailability.AVAILABLE),
                onContinue = {},
                onOpenHealthConnect = {},
            )
        }

        composeRule.onNodeWithText("Continue").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `given font scale two then the background finish button is reachable`() {
        content {
            BackgroundStepScreen(
                state =
                    BackgroundStepUiState.derive(
                        BackgroundStepUiState.Input(
                            true,
                            false,
                            true,
                            false,
                            BackgroundDecision.UNDECIDED,
                            false,
                            false,
                        ),
                    ),
                onAllowBackground = {},
                onSkipBackground = {},
                onAllowHistory = {},
                onFinish = {},
                onBack = {},
            )
        }

        composeRule.onNodeWithText("Finish").performScrollTo().assertIsDisplayed()
    }
}
