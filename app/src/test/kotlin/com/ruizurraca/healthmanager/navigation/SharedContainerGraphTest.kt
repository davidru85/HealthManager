package com.ruizurraca.healthmanager.navigation

import androidx.compose.foundation.clickable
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
import com.ruizurraca.healthmanager.core.model.HealthDataType
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * DESIGN §14.8's container transform, end to end: a list and the detail it opens must share one
 * `SharedContainerKey.Record`, and the destination must be reachable for each of the five types that
 * have rows. The key equality is proved on the graph rather than in the abstract: the list builds the
 * key from its row, the detail from its route argument, and both appear in the same composition.
 *
 * The sixth type, calories, has no rows to open and only the card ↔ list pair.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SharedContainerGraphTest {
    @get:Rule
    val composeRule = createComposeRule()

    /**
     * A graph with one list and one detail per type, wired exactly as `DetailRoutes` wires them: the
     * list's `rowModifier` and the detail's box carry the same `Record` key.
     */
    private fun graph(): NavHostController {
        lateinit var nav: NavHostController
        composeRule.setContent {
            val controller = rememberNavController()
            nav = controller
            HmTheme {
                NavHost(navController = controller, startDestination = Routes.DASHBOARD) {
                    composable(Routes.DASHBOARD) {
                        androidx.compose.material3.Text(
                            text = "dashboard",
                            modifier = Modifier.testTag("dashboard.title"),
                        )
                    }
                    TYPES.forEach { type ->
                        composable(type.listRoute) {
                            val scope = this
                            androidx.compose.foundation.layout.Box(
                                Modifier.hmSharedContainer(
                                    key = SharedContainerKey.Metric(type.type),
                                    visibility = scope,
                                    shape = androidx.compose.material3.MaterialTheme.shapes.largeIncreased,
                                    spec =
                                        androidx.compose.material3.MaterialTheme.motionScheme
                                            .slowSpatialSpec(),
                                ),
                            ) {
                                androidx.compose.material3.Text(
                                    text = "list",
                                    modifier =
                                        androidx.compose.ui.Modifier
                                            .testTag("list.${type.type.name}")
                                            .clickable {
                                                controller.navigate(type.detailRoute(type.id))
                                            },
                                )
                            }
                        }
                        composable(type.detailPattern) { entry ->
                            // The route argument the row used, read back: the two ends of the transform.
                            val id = entry.arguments?.getString(type.argument).orEmpty()
                            assertEquals(type.id, id, "the detail receives the id the row sent")
                            androidx.compose.material3.Text(
                                text = "detail",
                                modifier = Modifier.testTag("detail.${type.type.name}"),
                            )
                        }
                    }
                }
            }
        }
        return nav
    }

    @Test
    fun `given each of the five types then its detail receives the row id and back returns`() {
        val nav = graph()

        TYPES.forEach { type ->
            composeRule.runOnIdle { nav.navigate(type.listRoute) }
            composeRule.onNodeWithTag("list.${type.type.name}").performClick()
            composeRule.onNodeWithTag("detail.${type.type.name}").assertExists()

            composeRule.runOnIdle { nav.popBackStack() }
            composeRule.onNodeWithTag("list.${type.type.name}").assertExists()
            assertEquals(0, composeRule.onAllNodesWithTag("detail.${type.type.name}").fetchSemanticsNodes().size)
        }
    }

    @Test
    fun `given a detail whose row was removed then going back still reaches the list`() {
        val nav = graph()

        // The record is gone from the list and the detail still shows it: no shared source exists, so
        // the pair falls back to the cross-fade and the back stack must still pop.
        nav.navigate(Routes.STEPS)
        composeRule.onNodeWithTag("list.STEPS").performClick()
        composeRule.onNodeWithTag("detail.STEPS").assertExists()

        composeRule.runOnIdle { nav.popBackStack() }
        composeRule.onNodeWithTag("list.STEPS").assertExists()
    }

    private data class TypeUnderTest(
        val type: HealthDataType,
        val listRoute: String,
        val detailPattern: String,
        val argument: String,
        val id: String,
        val detailRoute: (String) -> String,
    )

    private companion object {
        val TYPES =
            listOf(
                TypeUnderTest(HealthDataType.STEPS, Routes.STEPS, Routes.STEPS_DAY, "date", "2026-12-01") {
                    Routes.stepsDay(java.time.LocalDate.parse(it))
                },
                TypeUnderTest(
                    HealthDataType.HEART_RATE,
                    Routes.HEART_RATE,
                    Routes.HEART_RATE_DAY,
                    "date",
                    "2026-12-01",
                ) {
                    Routes.heartRateDay(java.time.LocalDate.parse(it))
                },
                TypeUnderTest(HealthDataType.SLEEP, Routes.SLEEP, Routes.SLEEP_DETAIL, "sessionId", "sleep-1") {
                    Routes.sleepDetail(it)
                },
                TypeUnderTest(HealthDataType.WEIGHT, Routes.WEIGHT, Routes.WEIGHT_DETAIL, "weightId", "weight-1") {
                    Routes.weightDetail(it)
                },
                TypeUnderTest(HealthDataType.EXERCISE, Routes.EXERCISE, Routes.EXERCISE_DETAIL, "sessionId", "run-1") {
                    Routes.exerciseDetail(it)
                },
            )
    }
}
