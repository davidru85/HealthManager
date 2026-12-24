package com.ruizurraca.healthmanager.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityScreen
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityUiState
import com.ruizurraca.healthmanager.feature.onboarding.RationaleScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The screens the graph points at, rendered without the route: the route's own Hilt wiring is covered
 * by HiltGraphTest, and asserting it here would test Hilt rather than the navigation decision.
 */
@RunWith(RobolectricTestRunner::class)
class HmAppNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the onboarding start then the rationale is the first screen`() {
        composeRule.setContent { HmTheme { RationaleScreen(onContinue = { }, onOpenPrivacyPolicy = { }) } }

        composeRule.onNodeWithText("Your data stays yours").assertIsDisplayed()
    }

    @Test
    fun `given the availability step then it reports what it found`() {
        composeRule.setContent {
            HmTheme {
                AvailabilityScreen(
                    state = AvailabilityUiState(checking = false, availability = HealthAvailability.AVAILABLE),
                    onContinue = { },
                    onOpenHealthConnect = { },
                )
            }
        }

        composeRule.onNodeWithText("Health Connect is available on this device.").assertIsDisplayed()
    }

    @Test
    fun `given the dashboard then it says it has never synced instead of showing zeros`() {
        composeRule.setContent {
            HmTheme {
                DashboardScreen(
                    state = com.ruizurraca.healthmanager.feature.dashboard.DashboardUiState.initial,
                    onRefresh = {},
                    onOpenSettings = {},
                    onBannerAction = {},
                    hero = {},
                    cards = emptyList(),
                )
            }
        }

        // "No data yet" and "0 steps" must never look the same.
        composeRule.onNodeWithText("Not synced yet").assertIsDisplayed()
    }
}
