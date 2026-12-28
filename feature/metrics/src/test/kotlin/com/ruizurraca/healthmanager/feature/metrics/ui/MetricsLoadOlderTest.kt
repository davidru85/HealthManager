package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

/** ADR-032's footer: one tag per visible state, and the click calls back exactly once. */
@RunWith(RobolectricTestRunner::class)
class MetricsLoadOlderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun render(
        state: LoadOlderState,
        onClick: () -> Unit = {},
    ) {
        composeRule.setContent { HmTheme { MetricsLoadOlder(state = state, onClick = onClick) } }
    }

    @Test
    fun `given hidden then no tag is shown`() {
        render(LoadOlderState.HIDDEN)

        listOf("metrics.older.button", "metrics.older.access", "metrics.older.spinner").forEach { tag ->
            assertEquals(0, composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().size, tag)
        }
    }

    @Test
    fun `given available then the button is shown and calls back`() {
        var clicks = 0
        render(LoadOlderState.AVAILABLE, onClick = { clicks++ })

        composeRule.onNodeWithTag("metrics.older.button").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.older.button").performClick()
        assertEquals(1, clicks)
    }

    @Test
    fun `given access missing then the access button is the one shown`() {
        render(LoadOlderState.NEEDS_ACCESS)

        composeRule.onNodeWithTag("metrics.older.access").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("metrics.older.button").fetchSemanticsNodes().size)
    }

    @Test
    fun `given loading then the spinner replaces the button`() {
        render(LoadOlderState.LOADING)

        composeRule.onNodeWithTag("metrics.older.spinner").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("metrics.older.button").fetchSemanticsNodes().size)
        assertEquals(0, composeRule.onAllNodesWithTag("metrics.older.access").fetchSemanticsNodes().size)
    }
}
