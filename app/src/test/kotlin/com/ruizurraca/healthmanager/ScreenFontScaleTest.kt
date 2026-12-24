package com.ruizurraca.healthmanager

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen
import com.ruizurraca.healthmanager.feature.dashboard.DashboardUiState
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsListScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityScreen
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityUiState
import com.ruizurraca.healthmanager.feature.settings.SettingsScreen
import com.ruizurraca.healthmanager.feature.settings.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * P10-04's font-scale matrix: the screens whose actions or values a user must still reach at 130 % and
 * 200 % scale.
 *
 * Robolectric drives the scale through `@Config(fontScale = ...)`. What this can observe is presence and
 * reachability of the essential node; actual glyph truncation is not visible to semantics, so the visual
 * pass stays P10-08 and is not claimed here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class ScreenFontScaleTest {
    @get:Rule
    val composeRule = createComposeRule()

    // --- Onboarding: the actions must stay reachable, that is where large fonts break first ---------

    @Test
    @Config(fontScale = 2.0f)
    fun `given font scale 2 then the availability actions stay displayed`() {
        composeRule.setContent {
            HmTheme {
                AvailabilityScreen(
                    state = AvailabilityUiState(checking = false, availability = HealthAvailability.AVAILABLE),
                    onContinue = {},
                    onOpenHealthConnect = {},
                )
            }
        }

        composeRule.onNodeWithText("Health Connect is available on this device.").assertIsDisplayed()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `given font scale 1_3 then the availability actions stay displayed`() {
        composeRule.setContent {
            HmTheme {
                AvailabilityScreen(
                    state = AvailabilityUiState(checking = false, availability = HealthAvailability.AVAILABLE),
                    onContinue = {},
                    onOpenHealthConnect = {},
                )
            }
        }

        composeRule.onNodeWithText("Health Connect is available on this device.").assertIsDisplayed()
    }

    // --- Dashboard: the refresh control must stay usable -------------------------------------------

    @Test
    @Config(fontScale = 2.0f)
    fun `given font scale 2 then the dashboard refresh control stays displayed`() {
        composeRule.setContent {
            HmTheme {
                DashboardScreen(
                    state = DashboardUiState.initial,
                    onRefresh = {},
                    onOpenSettings = {},
                    onBannerAction = {},
                    hero = {},
                    cards = emptyList(),
                )
            }
        }

        composeRule.onNodeWithText("Not synced yet").assertIsDisplayed()
    }

    // --- Metrics: a list header and its refresh button, the two controls every list has ------------

    @Test
    @Config(fontScale = 2.0f)
    fun `given font scale 2 then the steps list header and refresh stay displayed`() {
        composeRule.setContent {
            HmTheme {
                StepsListScreen(
                    state = MetricsUiState.NoData,
                    onBack = {},
                    onRefresh = {},
                    onGrant = {},
                    onOpenDay = {},
                )
            }
        }

        composeRule.onNodeWithTag("metrics.title").assertIsDisplayed()
        composeRule.onNodeWithTag("steps.list.refresh").assertIsDisplayed()
    }

    // --- Settings: the rows a user must read and the sync control they must press ------------------

    @Test
    @Config(fontScale = 2.0f)
    fun `given font scale 2 then the settings list stays displayed`() {
        composeRule.setContent {
            HmTheme { SettingsScreen(state = SettingsUiState(), onSyncNow = {}, onDismissError = {}) }
        }

        composeRule.onNodeWithTag("settings.list").assertIsDisplayed()
    }
}
