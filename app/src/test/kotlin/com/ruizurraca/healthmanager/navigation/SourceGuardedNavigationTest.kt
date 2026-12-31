package com.ruizurraca.healthmanager.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * FIX-029: while a screen leaves on Back it is still drawn above the dashboard and still receives
 * touches. A tap meant for a dashboard card landed on an invisible list row and opened its detail.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SourceGuardedNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var rowTaps = 0

    private fun graph(): NavHostController {
        lateinit var nav: NavHostController
        composeRule.setContent {
            val controller = rememberNavController()
            nav = controller
            HmTheme {
                Surface(Modifier.fillMaxSize()) {
                    SharedTransitionLayout {
                        CompositionLocalProvider(LocalSharedTransitionScope provides this) { Host(controller) }
                    }
                }
            }
        }
        return nav
    }

    /** The same four transitions `HmApp` hands to its `NavHost`. */
    @Composable
    private fun Host(controller: NavHostController) {
        val transitions = HmNavTransitions(motion = MaterialTheme.motionScheme, offsetPx = 60)
        NavHost(
            navController = controller,
            startDestination = Routes.DASHBOARD,
            enterTransition = { transitions.enter(pattern()) },
            exitTransition = { transitions.exit(pattern()) },
            popEnterTransition = { transitions.popEnter(pattern()) },
            popExitTransition = { transitions.popExit(pattern()) },
        ) {
            composable(Routes.DASHBOARD) { Dashboard(controller, this) }
            composable(Routes.STEPS) { StepsList(controller, this) }
            composable(Routes.STEPS_DAY) { Text("day") }
            composable(Routes.EXERCISE) { Text("exercises") }
        }
    }

    private fun AnimatedContentTransitionScope<NavBackStackEntry>.pattern(): NavPattern =
        navPattern(initialState.destination.route, targetState.destination.route)

    @Composable
    private fun Modifier.stepsContainer(visibility: AnimatedVisibilityScope): Modifier =
        hmSharedContainer(
            key = SharedContainerKey.Metric(HealthDataType.STEPS),
            visibility = visibility,
            shape = MaterialTheme.shapes.large,
            spec = MaterialTheme.motionScheme.slowSpatialSpec(),
        )

    @Composable
    private fun Dashboard(
        controller: NavHostController,
        visibility: AnimatedVisibilityScope,
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .stepsContainer(visibility)
                    .fillMaxWidth()
                    .height(150.dp)
                    .testTag("card.steps")
                    .clickable { controller.openFrom(Routes.DASHBOARD, Routes.STEPS) },
            ) { Text("steps") }
            Spacer(Modifier.height(300.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .testTag("card.exercise")
                    .clickable { controller.openFrom(Routes.DASHBOARD, Routes.EXERCISE) },
            ) { Text("exercise") }
        }
    }

    @Composable
    private fun StepsList(
        controller: NavHostController,
        visibility: AnimatedVisibilityScope,
    ) {
        Box(Modifier.stepsContainer(visibility)) {
            Column(Modifier.fillMaxSize().testTag("steps.list")) {
                repeat(ROWS) {
                    Box(
                        Modifier.fillMaxWidth().height(60.dp).clickable {
                            rowTaps++
                            controller.openFrom(Routes.STEPS, Routes.STEPS_DAY)
                        },
                    ) { Text("row") }
                }
            }
        }
    }

    private fun openStepsAndStartBack(nav: NavHostController) {
        composeRule.onNodeWithTag("card.steps").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { nav.popBackStack() }
    }

    @Test
    fun `given a list leaving on back when its invisible row is tapped then no detail opens`() {
        val nav = graph()
        openStepsAndStartBack(nav)
        composeRule.mainClock.advanceTimeBy(MID_TRANSITION_MS)

        // A raw touch on the root, at the height of the exercise card: hit testing decides who gets it.
        composeRule.onRoot().performTouchInput { click(percentOffset(x = 0.5f, y = 0.56f)) }
        composeRule.mainClock.advanceTimeBy(FRAME_MS)

        assertEquals(1, rowTaps, "the tap must reach the leaving list, or this test proves nothing")
        assertEquals(Routes.DASHBOARD, nav.currentBackStackEntry?.destination?.route)
    }

    @Test
    fun `given the dashboard when two cards are tapped at once then only the first opens`() {
        val nav = graph()
        composeRule.waitForIdle()

        composeRule.runOnUiThread {
            nav.openFrom(Routes.DASHBOARD, Routes.STEPS)
            nav.openFrom(Routes.DASHBOARD, Routes.EXERCISE)
        }
        composeRule.waitForIdle()

        assertEquals(Routes.STEPS, nav.currentBackStackEntry?.destination?.route)
    }

    @Test
    fun `given back from a list then the leaving screen is gone within 900 ms`() {
        val nav = graph()
        openStepsAndStartBack(nav)

        composeRule.mainClock.advanceTimeBy(SETTLED_MS)

        assertTrue(composeRule.onAllNodesWithTag("steps.list").fetchSemanticsNodes().isEmpty())
    }

    private companion object {
        const val ROWS = 20
        const val FRAME_MS = 32L
        const val MID_TRANSITION_MS = 400L
        const val SETTLED_MS = 900L
    }
}
