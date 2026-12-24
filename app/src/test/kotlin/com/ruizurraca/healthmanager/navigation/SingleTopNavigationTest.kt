package com.ruizurraca.healthmanager.navigation

import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * A card tapped twice in one frame used to push its screen twice, so Back needed two presses. The
 * fix is `launchSingleTop` on every navigation the dashboard and the lists make, exercised here
 * through a real `NavHost`: a fake controller would show no back stack at all.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SingleTopNavigationTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given a double tap on a card then one back returns to the overview`() {
        lateinit var nav: NavHostController
        composeRule.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = Routes.DASHBOARD) {
                composable(Routes.DASHBOARD) {
                    Text(
                        text = "card",
                        modifier =
                            Modifier
                                .testTag("card")
                                .clickable { nav.openSingleTop(Routes.CALORIES) },
                    )
                }
                composable(Routes.CALORIES) {
                    Text(text = "list", modifier = Modifier.testTag("list"))
                }
            }
        }

        composeRule.onNodeWithTag("card").performClick()
        composeRule.onNodeWithTag("list").assertExists()
        val stackSize = nav.currentBackStack.value.size
        repeat(2) {
            composeRule.runOnIdle { nav.openSingleTop(Routes.CALORIES) }
        }

        // Two more requests for the screen already on top leave the stack as it was.
        assertEquals(stackSize, nav.currentBackStack.value.size)

        composeRule.runOnIdle { nav.popBackStack() }

        assertEquals(Routes.DASHBOARD, nav.currentBackStackEntry?.destination?.route)
    }
}
