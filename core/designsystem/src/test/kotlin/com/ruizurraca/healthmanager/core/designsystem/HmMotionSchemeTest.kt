package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.ui.test.junit4.v2.createComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/**
 * DESIGN §14.5 and ADR-036: the theme is `MaterialExpressiveTheme` with `MotionScheme.expressive()`, so
 * every animation the app does not spell out (button shape morph, card ripple, dialog entrance) runs on
 * the springs of `docs/DESIGN.md` §14.5 instead of the library's slower standard set.
 *
 * `expressive()` returns a singleton, which is what makes this an identity assertion and not a guess at
 * the library's spring values.
 */
@RunWith(RobolectricTestRunner::class)
class HmMotionSchemeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given either theme then the motion scheme is expressive`() {
        var dark: MotionScheme? = null
        var light: MotionScheme? = null
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) { dark = MaterialTheme.motionScheme }
            HmTheme(darkTheme = false, dynamicColor = false) { light = MaterialTheme.motionScheme }
        }
        composeRule.waitForIdle()

        assertEquals(MotionScheme.expressive(), dark)
        assertEquals(MotionScheme.expressive(), light)
    }
}
