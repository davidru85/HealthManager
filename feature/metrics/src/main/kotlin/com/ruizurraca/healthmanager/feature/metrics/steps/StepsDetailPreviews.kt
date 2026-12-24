package com.ruizurraca.healthmanager.feature.metrics.steps

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.feature.metrics.ui.BarValue
import com.ruizurraca.healthmanager.feature.metrics.ui.LinePoint
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState

@Preview(name = "Steps detail, light", showBackground = true)
@Composable
private fun StepsDetailLightPreview() = StepsDetailPreview(dark = false)

@Preview(
    name = "Steps detail, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun StepsDetailDarkPreview() = StepsDetailPreview(dark = true)

@Composable
private fun StepsDetailPreview(dark: Boolean) {
    HmTheme(darkTheme = dark) {
        StepsDetailScreen(
            state = MetricsUiState.Content(previewContent(withChart = true)),
            onBack = {},
            onGrant = {},
        )
    }
}

@Preview(name = "Steps detail without hours, light", showBackground = true)
@Preview(
    name = "Steps detail without hours, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun StepsDetailNoChartPreview() {
    HmTheme {
        StepsDetailScreen(
            state = MetricsUiState.Content(previewContent(withChart = false)),
            onBack = {},
            onGrant = {},
        )
    }
}

private fun previewContent(withChart: Boolean): StepsDayContent {
    // Deterministic but irregular, so the preview shows bars of different heights rather than a ramp.
    val bars = List(PREVIEW_HOURS) { index -> BarValue((index * PREVIEW_STEP % PREVIEW_MODULUS).toDouble()) }
    val running = bars.mapIndexed { index, _ -> (index + 1) * PREVIEW_CUMULATIVE_STEP }
    return StepsDayContent(
        date = java.time.LocalDate.of(PREVIEW_YEAR, PREVIEW_MONTH, PREVIEW_DAY),
        longDate = "Monday, 14 December",
        total = "4,321",
        chart =
            if (!withChart) {
                null
            } else {
                StepsDayChart(
                    bars = bars,
                    hours = List(PREVIEW_HOURS) { it },
                    cumulative =
                        running.mapIndexed { index, value ->
                            LinePoint(
                                index / (PREVIEW_HOURS - 1).toFloat(),
                                value / running.last(),
                            )
                        },
                    barsMax = (PREVIEW_MODULUS - 1).toDouble(),
                    cumulativeMax = running.last(),
                    totalLabel = "4,321",
                    peakHour = "13:00–14:00",
                    peakValue = "1,200",
                )
            },
    )
}

private const val PREVIEW_HOURS = 24
private const val PREVIEW_STEP = 37
private const val PREVIEW_MODULUS = 90
private const val PREVIEW_CUMULATIVE_STEP = 40.0

/** A fixed day: a preview that followed the clock would drift every capture. */
private const val PREVIEW_YEAR = 2026
private const val PREVIEW_MONTH = 12
private const val PREVIEW_DAY = 14
