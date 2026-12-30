package com.ruizurraca.healthmanager.navigation

import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen
import com.ruizurraca.healthmanager.feature.dashboard.DashboardUiState
import com.ruizurraca.healthmanager.feature.settings.SettingsScreen
import com.ruizurraca.healthmanager.feature.settings.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * DESIGN §14.8: a transition belongs to a **route pair**, so the assertion is made on a real `NavHost`
 * with the real screens and the four transitions `HmApp` hands it. A pair that slides starts its
 * destination offset on the axis; a pair that cross-fades leaves it where the layout puts it from the
 * first frame. Reading the title's x mid-transition is what tells the two apart, and the main clock is
 * driven by hand because a spring never finishes on a fixed frame.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class NavTransitionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun graph(): NavHostController {
        lateinit var nav: NavHostController
        composeRule.setContent {
            val controller = rememberNavController()
            nav = controller
            HmTheme {
                val transitions = HmNavTransitions(motion = MaterialTheme.motionScheme, offsetPx = 30)
                NavHost(
                    navController = controller,
                    startDestination = Routes.DASHBOARD,
                    enterTransition = {
                        transitions.enter(navPattern(initialState.destination.route, targetState.destination.route))
                    },
                    exitTransition = {
                        transitions.exit(navPattern(initialState.destination.route, targetState.destination.route))
                    },
                    popEnterTransition = {
                        transitions.popEnter(navPattern(initialState.destination.route, targetState.destination.route))
                    },
                    popExitTransition = {
                        transitions.popExit(navPattern(initialState.destination.route, targetState.destination.route))
                    },
                ) {
                    composable(Routes.DASHBOARD) {
                        DashboardScreen(
                            state = DashboardUiState.initial,
                            onRefresh = {},
                            onOpenSettings = { controller.openSingleTop(Routes.SETTINGS) },
                            onBannerAction = {},
                            // The hero is the container transform's source; here a stand-in that opens steps.
                            hero = {
                                Text(
                                    text = "card",
                                    modifier =
                                        Modifier
                                            .testTag(
                                                "dashboard.card",
                                            ).clickable { nav.openSingleTop(Routes.STEPS) },
                                )
                            },
                            cards = emptyList(),
                        )
                    }
                    composable(Routes.SETTINGS) {
                        SettingsScreen(
                            state = SettingsUiState(),
                            onSyncNow = {},
                            onDismissError = {},
                            onBack = { controller.popBackStack() },
                        )
                    }
                    composable(Routes.STEPS) {
                        Text(text = "Steps", modifier = Modifier.testTag("steps.title"))
                    }
                }
            }
        }
        return nav
    }

    @Test
    fun `given dashboard to settings then both screens cross-fade and back returns`() {
        val nav = graph()
        val before =
            composeRule
                .onNodeWithTag("dashboard.title")
                .fetchSemanticsNode()
                .boundsInRoot.left

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("dashboard.settings_button").performClick()
        composeRule.mainClock.advanceTimeBy(48)
        val entering =
            composeRule
                .onNodeWithTag("settings.title")
                .fetchSemanticsNode()
                .boundsInRoot.left
        assertEquals(1, composeRule.onAllNodesWithTag("dashboard.title").fetchSemanticsNodes().size)

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val resting =
            composeRule
                .onNodeWithTag("settings.title")
                .fetchSemanticsNode()
                .boundsInRoot.left
        assertTrue(entering > resting, "the shared axis must slide in: mid-transition $entering, at rest $resting")
        assertEquals(0, composeRule.onAllNodesWithTag("dashboard.title").fetchSemanticsNodes().size)

        composeRule.onNodeWithTag("settings.back").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("dashboard.title").assertExists()
        assertEquals(
            before,
            composeRule
                .onNodeWithTag("dashboard.title")
                .fetchSemanticsNode()
                .boundsInRoot.left,
        )
    }

    /**
     * DESIGN §14.8: dashboard → steps is a container pair, so it cross-fades rather than sliding. The
     * destination title must sit where the layout puts it even on the first animated frame.
     */
    @Test
    fun `given dashboard to steps then the pair cross-fades instead of sliding`() {
        graph()

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithTag("dashboard.card").performClick()
        composeRule.mainClock.advanceTimeBy(32)
        val midLeft =
            composeRule
                .onNodeWithTag("steps.title")
                .fetchSemanticsNode()
                .boundsInRoot.left

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val resting =
            composeRule
                .onNodeWithTag("steps.title")
                .fetchSemanticsNode()
                .boundsInRoot.left

        assertEquals(resting, midLeft, "a container pair must cross-fade, not slide")
    }
}
