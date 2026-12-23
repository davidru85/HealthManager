package com.ruizurraca.healthmanager.navigation

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.PrivacyPolicyLink
import com.ruizurraca.healthmanager.core.model.PermissionState
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHealthAccessRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityUiState
import com.ruizurraca.healthmanager.feature.onboarding.BackgroundDecision
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingStep
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingViewModel
import com.ruizurraca.healthmanager.feature.onboarding.PermissionUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.assertEquals

/**
 * The background step's buttons reach the route's callbacks, and that is where "Not now" used to end
 * the flow: it launched the notification dialog and finished, so the history grant offered
 * nowhere else in onboarding could never be reached. The screen is pinned on its own elsewhere; this
 * drives the route's own step content, because the defect was in the callback, not in the button.
 */
@RunWith(RobolectricTestRunner::class)
class OnboardingNotNowTest {
    private val dispatcher = StandardTestDispatcher()

    @get:Rule
    val composeRule = createComposeRule()

    private val viewModel by lazy {
        OnboardingViewModel(
            healthAccess = FakeHealthAccessRepository(),
            settings = FakeSettingsRepository(),
        )
    }

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `given the background step when not now is pressed then onboarding is not finished`() {
        val finished = AtomicInteger()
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
                            context = ApplicationProvider.getApplicationContext(),
                        ),
                    actions =
                        OnboardingActions(
                            viewModel = viewModel,
                            // No system dialog exists in a JVM; the launcher is the only thing a test omits.
                            launcher = null,
                            onFinished = { finished.incrementAndGet() },
                            requestNotificationsAndFinish = { finished.incrementAndGet() },
                        ),
                    privacyLink =
                        object : PrivacyPolicyLink {
                            override val url: String = "https://example.invalid/privacy"
                        },
                )
            }
        }

        composeRule.onNodeWithTag("background.not_now_button").performClick()
        composeRule.waitForIdle()

        // The step stays and nothing ended the flow.
        composeRule.onNodeWithText("Allow history access").assertExists()
        assertEquals(0, finished.get())
    }
}
