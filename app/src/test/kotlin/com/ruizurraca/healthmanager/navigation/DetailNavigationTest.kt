package com.ruizurraca.healthmanager.navigation

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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

/**
 * The routes through a real `NavHost` with fake screens: the builder lands on its destination, the
 * argument arrives, and Back returns to where the user came from.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class DetailNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given the steps list when tapping a day then the detail receives that date and back returns`() {
        var received: String? = null
        var nav: androidx.navigation.NavHostController? = null
        composeRule.setContent {
            val controller = rememberNavController()
            nav = controller
            NavHost(controller, startDestination = Routes.STEPS) {
                composable(Routes.STEPS) {
                    Text(
                        text = "list",
                        modifier =
                            Modifier
                                .testTag("list")
                                .clickable { controller.navigate(Routes.stepsDay(LocalDate.of(2026, 12, 15))) },
                    )
                }
                composable(
                    Routes.STEPS_DAY,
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
    fun `given an id with a slash then the encoded route still delivers the whole id`() {
        var received: String? = null
        composeRule.setContent {
            val controller = rememberNavController()
            NavHost(controller, startDestination = Routes.SLEEP) {
                composable(Routes.SLEEP) {
                    Text(
                        text = "list",
                        modifier =
                            Modifier
                                .testTag("list")
                                .clickable { controller.navigate(Routes.sleepDetail("a b/c")) },
                    )
                }
                composable(
                    Routes.SLEEP_DETAIL,
                    arguments = listOf(navArgument("sessionId") { type = NavType.StringType }),
                ) { entry ->
                    received = entry.arguments?.getString("sessionId")
                    Text(text = "detail", modifier = Modifier.testTag("detail"))
                }
            }
        }

        composeRule.onNodeWithTag("list").performClick()
        composeRule.onNodeWithTag("detail").assertIsDisplayed()
        // Navigation may hand back the encoded form; decoding it must yield the original id.
        assertEquals("a b/c", Uri.decode(received))
    }
}
