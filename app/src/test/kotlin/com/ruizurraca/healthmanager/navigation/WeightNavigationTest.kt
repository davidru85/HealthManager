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

/** The list row opens its own entry, the id arrives, and back returns to the list. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class WeightNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given a row when clicking it then this entry id reaches the detail and back returns`() {
        var received: String? = null
        var nav: androidx.navigation.NavHostController? = null
        composeRule.setContent {
            val controller = rememberNavController()
            nav = controller
            NavHost(controller, startDestination = Routes.WEIGHT) {
                composable(Routes.WEIGHT) {
                    Text(
                        text = "list",
                        modifier =
                            Modifier
                                .testTag("list")
                                .clickable { controller.navigate(Routes.weightDetail("w 1/2")) },
                    )
                }
                composable(
                    Routes.WEIGHT_DETAIL,
                    arguments = listOf(navArgument("weightId") { type = NavType.StringType }),
                ) { entry ->
                    received = entry.arguments?.getString("weightId")
                    Text(text = "detail", modifier = Modifier.testTag("detail"))
                }
            }
        }

        composeRule.onNodeWithTag("list").performClick()
        composeRule.onNodeWithTag("detail").assertIsDisplayed()
        assertEquals("w 1/2", android.net.Uri.decode(received))

        composeRule.runOnIdle { nav?.popBackStack() }
        composeRule.onNodeWithTag("list").assertIsDisplayed()
    }
}
