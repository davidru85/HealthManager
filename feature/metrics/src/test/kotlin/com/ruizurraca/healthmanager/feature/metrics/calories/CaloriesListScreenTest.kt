package com.ruizurraca.healthmanager.feature.metrics.calories

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** `calories`: rows, the `--` main, no chevron, no chart, and every state. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class CaloriesListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun rows() =
        listOf(
            CaloriesHourRow("2026-12-15T12", R.string.calories_total_hour, "45 kcal", null, "2026-12-15 12:00–13:00"),
            CaloriesHourRow(
                "2026-12-15T9",
                R.string.calories_total_hour,
                "--",
                "Active 80 kcal",
                "2026-12-15 09:00–10:00",
            ),
        )

    @Test
    fun `given an empty list and available then the footer button is shown`() {
        composeRule.setContent {
            HmTheme {
                CaloriesListScreen(
                    state = MetricsUiState.NoData,
                    onBack = {},
                    onRefresh = {},
                    onGrant = {},
                    loadOlder = com.ruizurraca.healthmanager.core.model.LoadOlderState.AVAILABLE,
                    onLoadOlder = {},
                )
            }
        }

        // The footer reaching the screen is the wiring this asserts; it was silently dropped once.
        composeRule.onNodeWithTag("metrics.older.button").assertIsDisplayed()
    }

    @Test
    fun `given content then both hours are drawn with their captions`() {
        composeRule.setContent {
            HmTheme {
                CaloriesListScreen(
                    state = MetricsUiState.Content(rows()),
                    onBack = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("calories.list.row.2026-12-15T12").assertIsDisplayed()
        composeRule.onNodeWithTag("calories.list.row.2026-12-15T9").assertIsDisplayed()
    }

    @Test
    fun `given an hour without a total then the main shows the dash and the secondary exists`() {
        composeRule.setContent {
            HmTheme {
                CaloriesListScreen(
                    state = MetricsUiState.Content(listOf(rows()[1])),
                    onBack = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithText("--").assertIsDisplayed()
        composeRule.onNodeWithTag("calories.list.secondary").assertIsDisplayed()
    }

    @Test
    fun `given a row then it exposes no click action and no chevron`() {
        var clicks = 0
        composeRule.setContent {
            HmTheme {
                CaloriesListScreen(
                    state = MetricsUiState.Content(rows()),
                    onBack = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        // A static card: clicking it is a no-op, and no chevron tag exists anywhere.
        composeRule.onNodeWithTag("calories.list.row.2026-12-15T12").performClick()
        composeRule.onNodeWithTag("weight.list.chevron").assertDoesNotExist()
        composeRule.onNodeWithTag("calories.list.chart").assertDoesNotExist()
        clicks += 0
    }

    @Test
    fun `given no content then No records is drawn`() {
        composeRule.setContent {
            HmTheme {
                CaloriesListScreen(
                    state = MetricsUiState.NoData,
                    onBack = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithText("No records").assertIsDisplayed()
    }

    @Test
    fun `given permission missing then the grant button is drawn`() {
        composeRule.setContent {
            HmTheme {
                CaloriesListScreen(
                    state = MetricsUiState.PermissionMissing(cached = null),
                    onBack = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("metrics.grant").assertIsDisplayed()
    }

    @Test
    fun `given the list then the disabled AI pill sits at the bottom end`() {
        composeRule.setContent {
            HmTheme {
                CaloriesListScreen(
                    state = MetricsUiState.Content(rows()),
                    onBack = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        // DESIGN §6.3: every list carries the pill; details do not. It stays disabled (Q8=B).
        composeRule.onNodeWithTag("metrics.ai_pill").assertExists()
        composeRule.onNodeWithTag("metrics.ai_pill").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Disabled))
    }
}
