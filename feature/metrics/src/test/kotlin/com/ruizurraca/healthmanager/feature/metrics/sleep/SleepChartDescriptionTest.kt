package com.ruizurraca.healthmanager.feature.metrics.sleep

import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** The spoken series names each night, so a figure can be placed in the week. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class SleepChartDescriptionTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `given a weekly chart then the description pairs weekdays with hours`() {
        val chart =
            SleepListChart(
                bars =
                    listOf(
                        SleepBar(LocalDate.of(2026, 12, 14), "Mon", null, null),
                        SleepBar(LocalDate.of(2026, 12, 15), "Tue", "8.6h", 516L),
                    ),
                average = null,
                best = null,
            )
        composeRule.setContent {
            HmTheme {
                SleepListScreen(
                    state = MetricsUiState.Content(SleepListUi(chart = chart, rows = emptyList())),
                    onBack = {},
                    onOpenSession = {},
                    onRefresh = {},
                    onGrant = {},
                )
            }
        }

        composeRule
            .onNodeWithTag("sleep.list.chart.plot", useUnmergedTree = true)
            .assertContentDescriptionContains("Mon --, Tue 8.6h", substring = true)
    }
}
