package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.PermissionState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/**
 * "Not now" used to end the flow: it launched the notification dialog and finished, so the history
 * grant could never be reached. This drives the step content, because the defect was in the callback.
 */
@RunWith(RobolectricTestRunner::class)
class OnboardingNotNowTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the background step when not now is pressed then onboarding is not finished`() {
        val events = mutableListOf<OnboardingEvent>()
        var notificationRequests = 0
        composeRule.setContent {
            HmTheme {
                OnboardingStepContent(
                    state =
                        OnboardingStepState(
                            step = OnboardingStep.BACKGROUND,
                            availability = AvailabilityUiState(checking = false, availability = null),
                            permissions = PermissionUiState(),
                            permissionState =
                                PermissionState(
                                    grantedTypes = emptySet(),
                                    backgroundGranted = false,
                                    historyGranted = false,
                                    backgroundFeatureAvailable = true,
                                    historyFeatureAvailable = true,
                                ),
                            backgroundDecision = BackgroundDecision.UNDECIDED,
                        ),
                    actions = OnboardingActions({}, { events += it }, { emptySet() }, { emptySet() }, { emptySet() }),
                    platform = OnboardingPlatformActions({}, { notificationRequests++ }, {}, {}, {}),
                )
            }
        }

        composeRule.onNodeWithTag("background.not_now_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Allow history access").assertExists()
        assertEquals(listOf<OnboardingEvent>(OnboardingEvent.BackgroundDecided(BackgroundDecision.SKIPPED)), events)
        assertEquals(0, notificationRequests)
    }
}
