package com.ruizurraca.healthmanager

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.EdgeToEdge
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen
import com.ruizurraca.healthmanager.feature.dashboard.DashboardUiState
import com.ruizurraca.healthmanager.feature.metrics.calories.CaloriesListScreen
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsListScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityScreen
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityUiState
import com.ruizurraca.healthmanager.feature.onboarding.RationaleScreen
import com.ruizurraca.healthmanager.feature.settings.SettingsScreen
import com.ruizurraca.healthmanager.feature.settings.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/**
 * DESIGN §3.9: `MainActivity` applies no global `safeDrawingPadding`; every screen clears the system
 * bars itself, the standalone rationale included, and a scrolling screen keeps its last item reachable.
 *
 * "Clears them itself" is observable: each screen wraps its content in a node tagged
 * `edge_to_edge.inset`, which is where `windowInsetsPadding` is applied. The failure this catches is the
 * one that shipped before: a screen that relied on the activity and drew its title under the status bar
 * as soon as the activity stopped insetting.
 */
@RunWith(RobolectricTestRunner::class)
class EdgeToEdgeInsetsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(block: @Composable () -> Unit) {
        composeRule.setContent { HmTheme(darkTheme = true, dynamicColor = false) { block() } }
    }

    private fun assertInsetByScreen() {
        composeRule.onNodeWithTag("edge_to_edge.inset").assertExists()
    }

    @Test
    fun `given the shared frame then it declares the safe drawing insets as content insets`() {
        var all: WindowInsets? = null
        var vertical: WindowInsets? = null
        var horizontal: WindowInsets? = null
        var expectedAll: WindowInsets? = null
        var expectedVertical: WindowInsets? = null
        var expectedHorizontal: WindowInsets? = null
        composeRule.setContent {
            HmTheme(dynamicColor = false) {
                all = EdgeToEdge.insets()
                vertical = EdgeToEdge.vertical()
                horizontal = EdgeToEdge.horizontalAndCutout()
                // `WindowInsets.safeDrawing` is itself a composition read, so the expectation is taken
                // here too rather than in the test body.
                expectedAll = WindowInsets.safeDrawing
                expectedVertical = WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical)
                expectedHorizontal =
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal).union(WindowInsets.displayCutout)
            }
        }
        composeRule.waitForIdle()

        // One value for every screen: the status bar, the navigation bar and the cutout, on each side.
        assertEquals(expectedAll, all)
        assertEquals(expectedVertical, vertical)
        assertEquals(expectedHorizontal, horizontal)
    }

    @Test
    fun `given the dashboard then it insets its own content`() {
        render {
            DashboardScreen(
                state = DashboardUiState(),
                onRefresh = {},
                onOpenSettings = {},
                onBannerAction = {},
                hero = {},
                cards = emptyList(),
            )
        }

        assertInsetByScreen()
    }

    @Test
    fun `given a steps list then it insets its own content`() {
        render { StepsListScreen(MetricsUiState.NoData, onBack = {}, onRefresh = {}, onGrant = {}, onOpenDay = {}) }

        assertInsetByScreen()
    }

    @Test
    fun `given a steps detail then it insets its own content`() {
        render { StepsDetailScreen(MetricsUiState.NoData, onBack = {}, onGrant = {}) }

        assertInsetByScreen()
    }

    @Test
    fun `given the calories list then it insets its own content`() {
        render { CaloriesListScreen(MetricsUiState.NoData, onBack = {}, onRefresh = {}, onGrant = {}) }

        assertInsetByScreen()
    }

    @Test
    fun `given the settings screen then it insets its own content`() {
        render { SettingsScreen(state = SettingsUiState(), onSyncNow = {}, onDismissError = {}) }

        assertInsetByScreen()
    }

    @Test
    fun `given onboarding availability then it insets its own content`() {
        render {
            AvailabilityScreen(
                state = AvailabilityUiState(checking = false, availability = HealthAvailability.AVAILABLE),
                onContinue = {},
                onOpenHealthConnect = {},
            )
        }

        assertInsetByScreen()
    }

    @Test
    fun `given the standalone rationale then it insets its own content`() {
        // This one is launched by Health Connect as the permission rationale, outside the NavHost: it
        // was the screen the global padding was really protecting.
        render { RationaleScreen(onContinue = {}, onOpenPrivacyPolicy = {}) }

        assertInsetByScreen()
    }
}
