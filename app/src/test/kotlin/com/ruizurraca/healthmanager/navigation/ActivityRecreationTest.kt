package com.ruizurraca.healthmanager.navigation

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import com.ruizurraca.healthmanager.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** A configuration change recreates the activity; the app must draw its screen again. */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = dagger.hilt.android.testing.HiltTestApplication::class)
class ActivityRecreationTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun awaitFirstScreen() {
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Before we start").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun `given the first screen when the activity is recreated then the screen is drawn again`() {
        hiltRule.inject()
        awaitFirstScreen()

        composeRule.activityRule.scenario.recreate()

        awaitFirstScreen()
    }
}
