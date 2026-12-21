package com.ruizurraca.healthmanager.feature.metrics.steps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.ui.BarValue
import com.ruizurraca.healthmanager.feature.metrics.ui.LinePoint
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsBarChart
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsLineChart
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsPermission
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsSkeletonCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState

/**
 * One day's steps: the total, the hourly distribution with its cumulative line, and the peak hour.
 *
 * The chart is drawn only when the day has hourly rows. A day Health Connect reported with no buckets
 * keeps its summary card and hides the chart: 24 empty bars would read as "you walked nothing".
 */
@Composable
fun StepsDetailScreen(
    state: MetricsUiState<StepsDayContent>,
    onBack: () -> Unit,
    onGrant: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MetricsScreen(
        eyebrow = stringResource(R.string.metrics_eyebrow),
        title = stringResource(R.string.steps_detail_title),
        onBack = onBack,
        modifier = modifier,
    ) {
        when (state) {
            MetricsUiState.Loading -> {
                item(key = "loading") { MetricsSkeletonCard() }
            }

            MetricsUiState.NoData -> {
                item(key = "empty") { MetricsNoRecords() }
            }

            is MetricsUiState.PermissionMissing -> {
                item(key = "permission") { MetricsPermission(onGrant = onGrant) }
                state.cached?.let { content -> stepsItems(content) }
            }

            is MetricsUiState.Failed -> {
                item(key = "banner") {
                    com.ruizurraca.healthmanager.feature.metrics.ui
                        .MetricsBanner(text = state.message)
                }
                state.cached?.let { content -> stepsItems(content) }
            }

            is MetricsUiState.Content -> stepsItems(state.value)
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.stepsItems(content: StepsDayContent) {
    item(key = "summary") { SummaryCard(content) }
    content.chart?.let { chart ->
        item(key = "chart") { ChartCard(chart) }
        if (chart.peakHour != null && chart.peakValue != null) {
            item(key = "peak") { PeakCards(hour = chart.peakHour, value = chart.peakValue) }
        }
    }
}

@Composable
private fun SummaryCard(content: StepsDayContent) {
    MetricsCard(accent = AccentKey.STEPS, onClick = null) {
        Text(
            text = content.longDate,
            style = HmType.cardLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.GRID.dp),
        ) {
            Text(
                text = content.total ?: stringResource(R.string.no_records),
                style = HmType.heroValue,
                color = MaterialTheme.colorScheme.onSurface,
                modifier =
                    Modifier
                        .testTag("steps.detail.total")
                        .clearAndSetSemantics { contentDescription = content.total.orEmpty() },
            )
            Text(
                text = stringResource(com.ruizurraca.healthmanager.core.designsystem.R.string.steps_unit),
                style = HmType.unit,
                color = hmAccent(AccentKey.STEPS),
                modifier = Modifier.padding(top = HmSpacing.CARD_PADDING.dp),
            )
        }
    }
}

@Composable
private fun ChartCard(chart: StepsDayChart) {
    MetricsCard(accent = AccentKey.STEPS, onClick = null, modifier = Modifier.testTag("steps.detail.chart")) {
        Text(
            text = stringResource(R.string.steps_hourly_title),
            style = HmType.cardLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MetricsBarChart(
            bars = chart.bars,
            maxValue = chart.barsMax,
            description = stringResource(R.string.steps_hourly_title),
            accent = AccentKey.STEPS,
        )
        MetricsLineChart(
            points = chart.cumulative,
            yMin = 0.0,
            yMax = chart.cumulativeMax,
            description = stringResource(R.string.steps_legend_cumulative),
            accent = AccentKey.STEPS,
        )
        // The legend names all three marks; `[Q13]=A` keeps the unit out of it and in the summary.
        Row(
            modifier = Modifier.fillMaxWidth().testTag("steps.detail.legend"),
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.CARD_GAP.dp),
        ) {
            LegendEntry(R.string.steps_legend_hourly)
            LegendEntry(R.string.steps_legend_cumulative)
            LegendEntry(R.string.steps_legend_total, chart.totalLabel)
        }
    }
}

@Composable
private fun LegendEntry(
    label: Int,
    totalLabel: String? = null,
) {
    Text(
        text =
            if (totalLabel == null) {
                stringResource(label)
            } else {
                stringResource(label, totalLabel)
            },
        style = HmType.caption,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PeakCards(
    hour: String,
    value: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(HmSpacing.CARD_GAP.dp)) {
        MetricsCard(accent = AccentKey.STEPS, onClick = null) {
            Text(
                text = stringResource(R.string.steps_peak_hour),
                style = HmType.cardLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = hour,
                style = HmType.cardValue,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("steps.detail.peak_hour"),
            )
        }
        MetricsCard(accent = AccentKey.STEPS, onClick = null) {
            Text(
                text = stringResource(R.string.steps_peak_value),
                style = HmType.cardLabel,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = HmType.cardValue,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("steps.detail.peak_value"),
            )
        }
    }
}
