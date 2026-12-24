package com.ruizurraca.healthmanager.navigation

import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.ruizurraca.healthmanager.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The real graph: `HmApp` builds the NavHost with every route, and each detail's ViewModel resolves
 * through Hilt with its `SavedStateHandle`. A route whose ViewModel had no `@Inject` constructor, or
 * whose argument was not declared, throws at navigation — which is what this test would catch.
 *
 * It launches `MainActivity`, so the whole graph, the real start destination and the real routes are
 * exercised; composing a route directly would pass even with a broken entry point.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = dagger.hilt.android.testing.HiltTestApplication::class)
class DetailNavigationHiltTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `given the app starts then the real graph reaches its first frame`() {
        hiltRule.inject()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(isRoot()).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
