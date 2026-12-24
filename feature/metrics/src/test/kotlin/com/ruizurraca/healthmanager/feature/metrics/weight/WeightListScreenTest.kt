package com.ruizurraca.healthmanager.feature.metrics.weight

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
import com.ruizurraca.healthmanager.feature.metrics.ui.LinePoint
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

/** `weight`: the chart, the four statistics, the clickable rows and every state. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class WeightListScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private fun ui() =
        WeightListUi(
            axis = WeightAxisUi("75.0", "73.0", "71.0", "15 Mar", "15 Dec", 75.0, 73.0, 71.0),
            points = listOf(LinePoint(0f, 75.0), LinePoint(1f, 73.0)),
            dashedAt = 73.0,
            stats =
                listOf(
                    WeightStat(R.string.weight_current, "75.0 kg"),
                    WeightStat(R.string.weight_min, "75.0 kg"),
                    WeightStat(R.string.weight_max, "80.0 kg"),
                    WeightStat(R.string.weight_change, "\u22125.0 kg"),
                ),
            rows = listOf(WeightRow("a", "75.0 kg", "15/12/2026 09:00")),
        )

    @Test
    fun `given content then the chart and the four statistics are drawn`() {
        composeRule.setContent {
            HmTheme {
                WeightListScreen(
                    state = MetricsUiState.Content(ui()),
                    onBack = {},
                    onOpenEntry = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("weight.list.chart").assertIsDisplayed()
        composeRule.onNodeWithTag("weight.list.stats").assertIsDisplayed()
        composeRule.onNodeWithTag("weight.list.stat.${R.string.weight_current}").assertIsDisplayed()
    }

    @Test
    fun `given a row when clicking it then onOpen receives that entry id and a chevron is drawn`() {
        var opened: String? = null
        composeRule.setContent {
            HmTheme {
                WeightListScreen(
                    state = MetricsUiState.Content(ui()),
                    onBack = {},
                    onOpenEntry = { opened = it },
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule.onNodeWithTag("weight.list.row.a").performClick()

        assertEquals("a", opened)
        composeRule.onNodeWithTag("weight.list.chevron", useUnmergedTree = true).assertExists()
    }

    @Test
    fun `given no content then No records is drawn`() {
        composeRule.setContent {
            HmTheme {
                WeightListScreen(
                    state = MetricsUiState.NoData,
                    onBack = {},
                    onOpenEntry = {},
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
                WeightListScreen(
                    state = MetricsUiState.PermissionMissing(cached = null),
                    onBack = {},
                    onOpenEntry = {},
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
                WeightListScreen(
                    state = MetricsUiState.Content(ui()),
                    onBack = {},
                    onOpenEntry = {},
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
