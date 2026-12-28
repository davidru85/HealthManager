package com.ruizurraca.healthmanager.feature.metrics.steps

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.LoadOlderState
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.test.assertEquals

/**
 * P15-08's "Done when": on a phone-sized screen the footer runs button → spinner → more rows → button
 * for a list, driven by the same three states the repository produces. A separate test per list would
 * repeat this file six times; the six screens share one footer, which `CaloriesListScreenTest` and
 * `StepsListScreenTest` already pin.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class StepsListLoadOlderFlowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 15)

    private fun row(offset: Int) =
        StepsListRow(
            date = today.minusDays(offset.toLong()),
            label = StepDayLabel.Today,
            value = "v$offset",
            numericDate = "d$offset",
        )

    private fun content(rows: List<StepsListRow>) =
        StepsListContent(rows = rows, phase = TypePhase.UP_TO_DATE, importProgress = null, lastSuccessAt = null)

    @Test
    fun `given available when pressed then the spinner replaces it and the rows then grow`() {
        var state by mutableStateOf(LoadOlderState.AVAILABLE)
        var rows by mutableStateOf((0 until 30).map(::row))
        var presses = 0

        composeRule.setContent {
            HmTheme {
                StepsListScreen(
                    state = MetricsUiState.Content(content(rows)),
                    onBack = {},
                    onRefresh = {},
                    onGrant = {},
                    onOpenDay = {},
                    loadOlder = state,
                    onLoadOlder = {
                        presses += 1
                        state = LoadOlderState.LOADING
                    },
                )
            }
        }

        // The footer sits after 30 rows: the reader reaches it by scrolling, as in the app.
        composeRule.onNodeWithTag("metrics.list").performScrollToNode(hasTestTag("metrics.older.button"))
        composeRule.onNodeWithTag("metrics.older.button").assertIsDisplayed()
        composeRule.onNodeWithTag("metrics.older.button").performClick()
        composeRule.waitForIdle()

        // The press is what starts the load and the footer turns into the spinner in place.
        assertEquals(1, presses)
        composeRule.onNodeWithTag("metrics.older.spinner").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("metrics.older.button").fetchSemanticsNodes().size)

        // The import finishes: the new rows arrive and the button comes back below them.
        rows = rows + (30 until 40).map(::row)
        state = LoadOlderState.AVAILABLE
        composeRule.waitForIdle()

        // The new rows are in the list, and the button is reachable below them; with 40 rows it sits
        // off-screen until the reader scrolls, which is the behaviour the flow is about.
        composeRule.onNodeWithTag("steps.list.row.${today.minusDays(30)}").assertExists()
        composeRule.onNodeWithTag("metrics.list").performScrollToNode(hasTestTag("metrics.older.button"))
        composeRule.onNodeWithTag("metrics.older.button").assertIsDisplayed()
    }
}
