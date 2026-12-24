package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/**
 * DESIGN §6.1: **one filled button per screen**, the actions reachable at 200 % font scale, and a
 * granted type marked with `ic_check` as well as with text. On `main` the availability screen offered
 * two filled buttons at once, the permission screen offered `Allow access` and `Continue` together,
 * the background step offered three, and a grant was a bare check character that a screen reader read
 * as "tick" rather than as a state.
 *
 * Every filled (primary) button carries the tag `onboarding.primary`, so "one per screen" is countable.
 */
@RunWith(RobolectricTestRunner::class)
class OnboardingActionsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun ComposeContentTestRule.primaryButtons(): Int =
        onAllNodesWithTag("onboarding.primary").fetchSemanticsNodes().size

    private fun render(block: @Composable () -> Unit) {
        composeRule.setContent { HmTheme(darkTheme = true, dynamicColor = false) { block() } }
    }

    private fun renderAtDoubleScale(block: @Composable () -> Unit) {
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                CompositionLocalProvider(LocalDensity provides Density(density = 1f, fontScale = 2f)) { block() }
            }
        }
    }

    @Test
    fun `given the availability screen then it has exactly one filled button`() {
        render {
            AvailabilityScreen(
                state = AvailabilityUiState(checking = false, availability = HealthAvailability.AVAILABLE),
                onContinue = {},
                onOpenHealthConnect = {},
            )
        }

        assertEquals(1, composeRule.primaryButtons())
    }

    @Test
    fun `given the availability update case then the one filled button updates`() {
        render {
            AvailabilityScreen(
                state = AvailabilityUiState(checking = false, availability = HealthAvailability.UPDATE_REQUIRED),
                onContinue = {},
                onOpenHealthConnect = {},
            )
        }

        composeRule.onNodeWithTag("onboarding.primary").assertIsDisplayed()
        assertEquals(1, composeRule.primaryButtons())
    }

    @Test
    fun `given a partial grant then only one filled button is drawn`() {
        render {
            PermissionScreen(
                state = partialGrant(),
                onRequest = {},
                onContinue = {},
                onOpenSettings = {},
            )
        }

        // `Allow access` and `Continue` were both filled at the same time; §6.1 asks for one.
        assertEquals(1, composeRule.primaryButtons())
    }

    @Test
    fun `given every type granted then the one filled button continues`() {
        render {
            PermissionScreen(
                state = fullGrant(),
                onRequest = {},
                onContinue = {},
                onOpenSettings = {},
            )
        }

        assertEquals(1, composeRule.primaryButtons())
        composeRule.onNodeWithTag("onboarding.primary").assertIsDisplayed()
    }

    @Test
    fun `given a granted type then the check icon is drawn next to its status`() {
        render {
            PermissionScreen(
                state = partialGrant(),
                onRequest = {},
                onContinue = {},
                onOpenSettings = {},
            )
        }

        composeRule.onNodeWithTag("onboarding.granted_icon.STEPS").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding.granted_icon.SLEEP").assertDoesNotExist()
    }

    @Test
    fun `given the rationale screen then it has exactly one filled button`() {
        render { RationaleScreen(onContinue = {}, onOpenPrivacyPolicy = {}) }

        assertEquals(1, composeRule.primaryButtons())
    }

    @Test
    fun `given the background step then the two options are cards and finish is the filled button`() {
        render {
            BackgroundStepScreen(
                state = undecided(),
                onAllowBackground = {},
                onSkipBackground = {},
                onAllowHistory = {},
                onFinish = {},
                onBack = {},
            )
        }

        assertEquals(1, composeRule.primaryButtons())
        // The content scrolls, so the second card sits below the first on a short window.
        composeRule.onNodeWithTag("onboarding.background.card").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding.history.card").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `given font scale two then the permission screen's filled button is reachable`() {
        renderAtDoubleScale {
            PermissionScreen(
                state = partialGrant(),
                onRequest = {},
                onContinue = {},
                onOpenSettings = {},
            )
        }

        composeRule.onNodeWithTag("onboarding.primary").performScrollTo().assertIsDisplayed()
    }

    private fun partialGrant() =
        PermissionUiState(
            rows =
                listOf(
                    PermissionRow(HealthDataType.STEPS, true),
                    PermissionRow(HealthDataType.SLEEP, false),
                ),
            canContinue = true,
        )

    private fun fullGrant() =
        PermissionUiState(
            rows =
                listOf(
                    PermissionRow(HealthDataType.STEPS, true),
                    PermissionRow(HealthDataType.SLEEP, true),
                ),
            canContinue = true,
        )

    private fun undecided() =
        BackgroundStepUiState.derive(
            BackgroundStepUiState.Input(true, false, true, false, BackgroundDecision.UNDECIDED, false, false),
        )

    @Test
    fun `given a type then its permission row leads with a badge in its own accent`() {
        render {
            PermissionScreen(
                state =
                    PermissionUiState(
                        rows =
                            listOf(
                                PermissionRow(HealthDataType.STEPS, true),
                                PermissionRow(HealthDataType.SLEEP, false),
                            ),
                        canContinue = true,
                    ),
                onRequest = {},
                onContinue = {},
                onOpenSettings = {},
            )
        }

        // DESIGN §6.1 and §3.3: the row's badge is the type's own accent, and the mapping is exhaustive.
        assertEquals(com.ruizurraca.healthmanager.core.designsystem.AccentKey.STEPS, typeAccent(HealthDataType.STEPS))
        assertEquals(com.ruizurraca.healthmanager.core.designsystem.AccentKey.SLEEP, typeAccent(HealthDataType.SLEEP))
        composeRule.onNodeWithTag("onboarding.granted_icon.STEPS", useUnmergedTree = true).assertExists()
    }
}
