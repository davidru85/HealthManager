package com.ruizurraca.healthmanager.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.domain.navigation.StartDestination
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The start destination is a user-visible decision: the dashboard must not open before permissions
 * exist, and the onboarding must not reappear once they do.
 */
@RunWith(RobolectricTestRunner::class)
class HmAppNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the onboarding start then the onboarding screen is shown`() {
        composeRule.setContent { HmApp(start = StartDestination.ONBOARDING) }

        composeRule.onNodeWithText("Understand your health data").assertIsDisplayed()
    }

    @Test
    fun `given the dashboard start then the dashboard is shown`() {
        composeRule.setContent { HmApp(start = StartDestination.DASHBOARD) }

        composeRule.onNodeWithText("Health Manager").assertIsDisplayed()
    }

    @Test
    fun `given the dashboard then it says it has never synced instead of showing zeros`() {
        composeRule.setContent { HmApp(start = StartDestination.DASHBOARD) }

        // "No data yet" and "0 steps" must never look the same.
        composeRule.onNodeWithText("Not synced yet").assertIsDisplayed()
    }
}
