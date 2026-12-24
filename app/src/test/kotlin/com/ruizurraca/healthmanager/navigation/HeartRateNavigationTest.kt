package com.ruizurraca.healthmanager.navigation

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** The two new routes: the list opens, a day receives its ISO date, and back returns to the list. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class HeartRateNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the list when tapping a day then the detail receives the date and back returns`() {
        var received: String? = null
        var nav: androidx.navigation.NavHostController? = null
        composeRule.setContent {
            val controller = rememberNavController()
            nav = controller
            NavHost(controller, startDestination = Routes.HEART_RATE) {
                composable(Routes.HEART_RATE) {
                    Text(
                        text = "list",
                        modifier =
                            Modifier
                                .testTag("list")
                                .clickable { controller.navigate(Routes.heartRateDay(LocalDate.of(2026, 12, 15))) },
                    )
                }
                composable(
                    Routes.HEART_RATE_DAY,
                    arguments = listOf(navArgument("date") { type = NavType.StringType }),
                ) { entry ->
                    received = entry.arguments?.getString("date")
                    Text(text = "detail", modifier = Modifier.testTag("detail"))
                }
            }
        }

        composeRule.onNodeWithTag("list").performClick()
        composeRule.onNodeWithTag("detail").assertIsDisplayed()
        assertEquals("2026-12-15", received)

        composeRule.runOnIdle { nav?.popBackStack() }
        composeRule.onNodeWithTag("list").assertIsDisplayed()
    }

    @Test
    fun `given the dashboard card then it now opens the list`() {
        // P11-18 left the heart-rate card inert; this item is where it gains a destination.
        composeRule.setContent {
            val controller = rememberNavController()
            NavHost(controller, startDestination = Routes.DASHBOARD) {
                composable(Routes.DASHBOARD) {
                    Text(
                        text = "card",
                        modifier =
                            Modifier
                                .testTag("card")
                                .clickable { controller.navigate(Routes.HEART_RATE) },
                    )
                }
                composable(Routes.HEART_RATE) { Text(text = "list", modifier = Modifier.testTag("list")) }
            }
        }

        composeRule.onNodeWithTag("card").performClick()
        composeRule.onNodeWithTag("list").assertIsDisplayed()
    }
}
