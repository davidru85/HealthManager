package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/** The footer spinner is a circle, so its box is square. */
@RunWith(RobolectricTestRunner::class)
class LoadOlderSpinnerSizeTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given loading then the spinner box is square`() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            HmTheme { MetricsLoadOlder(state = LoadOlderState.LOADING, onClick = {}) }
        }

        val bounds = composeRule.onNodeWithTag("metrics.older.spinner").getUnclippedBoundsInRoot()

        assertEquals((bounds.right - bounds.left).value, (bounds.bottom - bounds.top).value, 0.5f)
    }
}
