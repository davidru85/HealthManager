package com.ruizurraca.healthmanager.feature.metrics.sleep

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** `sleep`: one card per recorded session, a chart that reads the merged night, and every state. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SleepListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun content(
        chart: SleepListChart? =
            SleepListChart(
                bars =
                    listOf(
                        SleepBar(java.time.LocalDate.of(2026, 12, 14), "Mon", null, null),
                        SleepBar(java.time.LocalDate.of(2026, 12, 15), "Tue", "8.6h", 516L),
                    ),
                average = "8 h 36 min",
                best = "9 h 12 min",
            ),
        rows: List<SleepListRow> =
            listOf(
                SleepListRow("s1", SleepRowLabel.NIGHT, "8 h 15 min", "14/12/2026 23:00 → 15/12/2026 07:15"),
            ),
    ) = SleepListUi(chart = chart, rows = rows)

    @Test
    fun `given content then the chart the average and the best are drawn`() {
        composeRule.setContent {
            HmTheme {
                SleepListScreen(
                    state = MetricsUiState.Content(content()),
                    onBack = {},
                    onOpenSession = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("sleep.list.chart").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep.list.avg").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep.list.best").assertIsDisplayed()
    }

    @Test
    fun `given a week without a night then the chart is not composed`() {
        composeRule.setContent {
            HmTheme {
                SleepListScreen(
                    state = MetricsUiState.Content(content(chart = null)),
                    onBack = {},
                    onOpenSession = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("sleep.list.chart").assertDoesNotExist()
        composeRule.onNodeWithTag("sleep.list.row.s1").assertIsDisplayed()
    }

    @Test
    fun `given a row when clicked then the session id is passed`() {
        var opened: String? = null
        composeRule.setContent {
            HmTheme {
                SleepListScreen(
                    state = MetricsUiState.Content(content()),
                    onBack = {},
                    onOpenSession = { opened = it },
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("sleep.list.row.s1").performClick()

        assertEquals("s1", opened)
    }

    @Test
    fun `given a split night of two sessions then two cards exist`() {
        composeRule.setContent {
            HmTheme {
                SleepListScreen(
                    state =
                        MetricsUiState.Content(
                            content(
                                rows =
                                    listOf(
                                        SleepListRow("a", SleepRowLabel.NIGHT, "4 h 0 min", "22:00 → 02:00"),
                                        SleepListRow("b", SleepRowLabel.NIGHT, "3 h 30 min", "02:30 → 06:00"),
                                    ),
                            ),
                        ),
                    onBack = {},
                    onOpenSession = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("sleep.list.row.a").assertIsDisplayed()
        composeRule.onNodeWithTag("sleep.list.row.b").assertIsDisplayed()
    }

    @Test
    fun `given no content then the no records line is drawn`() {
        composeRule.setContent {
            HmTheme {
                SleepListScreen(
                    state = MetricsUiState.NoData,
                    onBack = {},
                    onOpenSession = {},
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
                SleepListScreen(
                    state = MetricsUiState.PermissionMissing(cached = null),
                    onBack = {},
                    onOpenSession = {},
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
                SleepListScreen(
                    state = MetricsUiState.Content(content()),
                    onBack = {},
                    onOpenSession = {},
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
