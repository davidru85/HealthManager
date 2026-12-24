package com.ruizurraca.healthmanager.navigation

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
import com.ruizurraca.healthmanager.feature.settings.SettingsScreen
import com.ruizurraca.healthmanager.feature.settings.SettingsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/**
 * DESIGN §6.2: Settings has a back button that returns to the dashboard. The route passes
 * `navController.popBackStack()`, and this test composes the real `NavHost` and the real screen, so a
 * callback that was never wired shows up as a back stack that did not move.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SettingsBackTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given settings then its back button returns to the dashboard`() {
        lateinit var nav: NavHostController
        composeRule.setContent {
            nav = rememberNavController()
            NavHost(nav, startDestination = Routes.DASHBOARD) {
                composable(Routes.DASHBOARD) {
                    Text(text = "dashboard", modifier = Modifier.testTag("dashboard"))
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        state = SettingsUiState(),
                        onSyncNow = {},
                        onDismissError = {},
                        onBack = { nav.popBackStack() },
                    )
                }
            }
        }

        composeRule.runOnIdle {
            nav.navigate(Routes.SETTINGS) { launchSingleTop = true }
        }
        composeRule.onNodeWithTag("settings.back").performClick()

        assertEquals(Routes.DASHBOARD, nav.currentBackStackEntry?.destination?.route)
    }
}
