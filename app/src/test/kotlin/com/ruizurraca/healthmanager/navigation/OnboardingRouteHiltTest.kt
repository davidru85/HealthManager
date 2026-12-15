package com.ruizurraca.healthmanager.navigation

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import com.ruizurraca.healthmanager.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * The regression test for the startup crash: `OnboardingRoute` obtains its ViewModel from the
 * `NavBackStackEntry`, and that owner has no Hilt factory unless `hiltViewModel()` is used. With the
 * plain `viewModel()` the framework reflectively looks for a no-arg constructor, finds none, and the
 * process dies before the first frame.
 *
 * It launches the real `MainActivity` — the real graph, the real entry point — because composing the
 * route directly passes even with the bug. That is exactly how the crash reached a branch.
 */
@HiltAndroidTest
@RunWith(RobolectricTestRunner::class)
@Config(application = dagger.hilt.android.testing.HiltTestApplication::class)
class OnboardingRouteHiltTest {
    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `given the app starts then onboarding draws and nothing crashed`() {
        hiltRule.inject()

        // Launching MainActivity runs HmApp -> NavHost -> OnboardingRoute. Reaching any onboarding
        // step means the ViewModel was constructed through Hilt; the old code threw before drawing.
        // The step is whatever OnboardingStartPolicy resolves from the real permission state, so the
        // test asserts the frame exists rather than naming a screen the policy may change.
        composeRule.onRoot().assertIsDisplayed()
    }
}
