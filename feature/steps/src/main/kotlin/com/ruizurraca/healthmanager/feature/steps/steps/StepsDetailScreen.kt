package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmHeroCard
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.AiPillKind
import com.ruizurraca.healthmanager.core.ui.MetricsCard
import com.ruizurraca.healthmanager.core.ui.MetricsHourlyChart
import com.ruizurraca.healthmanager.core.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.core.ui.MetricsPermission
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.MetricsSkeletonCard
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.steps.R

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
    /** P17-02: the shared running line, true only for a sync the user started. */
    progress: Boolean = false,
    onRetry: () -> Unit = {},
    /** P19-17: opens the AI report about what this screen shows. */
    onAskAi: () -> Unit = {},
) {
    // P13-06: the eyebrow is the item's long date, and the eyebrow is all the header shows above the
    // title. The loading and empty states have no date yet, so they keep the section eyebrow.
    MetricsScreen(
        eyebrow = eyebrowOf(state) ?: stringResource(com.ruizurraca.healthmanager.core.ui.R.string.metrics_eyebrow),
        title = stringResource(R.string.steps_detail_title),
        progress = progress,
        onBack = onBack,
        pill = { AiPill(kind = AiPillKind.ASK, onClick = onAskAi) },
        modifier = modifier,
    ) {
        when (state) {
            MetricsUiState.Loading -> {
                hmSection(key = "loading") { MetricsSkeletonCard() }
            }

            MetricsUiState.NoData -> {
                hmSection(key = "empty") { MetricsNoRecords() }
            }

            MetricsUiState.NotSynced -> {
                hmSection(key = "not_synced") {
                    com.ruizurraca.healthmanager.core.ui
                        .MetricsNotSynced()
                }
            }

            is MetricsUiState.PermissionMissing -> {
                hmSection(key = "permission") { MetricsPermission(onGrant = onGrant) }
                state.cached?.let { content -> stepsItems(content) }
            }

            is MetricsUiState.Failed -> {
                hmSection(key = "banner") {
                    com.ruizurraca.healthmanager.core.ui
                        .MetricsFailed(state = state, onRetry = onRetry)
                }
                state.cached?.let { content -> stepsItems(content) }
            }

            is MetricsUiState.Content -> stepsItems(state.value)
        }
    }
}

/** DESIGN §6.3: a detail's eyebrow is the item's long date, and it is absent until the item loads. */
private fun eyebrowOf(state: MetricsUiState<StepsDayContent>): String? =
    when (state) {
        is MetricsUiState.Content -> state.value.longDate
        is MetricsUiState.PermissionMissing -> state.cached?.longDate
        is MetricsUiState.Failed -> state.cached?.longDate
        MetricsUiState.Loading -> null
        MetricsUiState.NoData -> null

        MetricsUiState.NotSynced -> null
    }

private fun androidx.compose.foundation.lazy.LazyListScope.stepsItems(content: StepsDayContent) {
    hmSection(key = "summary") { SummaryCard(content) }
    content.chart?.let { chart ->
        hmSection(key = "chart") { ChartCard(chart) }
        if (chart.peakHour != null && chart.peakValue != null) {
            hmSection(key = "peak") { PeakCards(hour = chart.peakHour, value = chart.peakValue) }
        }
    }
}

@Composable
private fun SummaryCard(content: StepsDayContent) {
    // DESIGN §6.3: the hero of the steps day, with the accent label and the total.
    HmHeroCard(accent = AccentKey.STEPS) {
        Text(
            text = stringResource(com.ruizurraca.healthmanager.core.designsystem.R.string.steps_unit),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.STEPS),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
        ) {
            Text(
                text = content.total ?: stringResource(com.ruizurraca.healthmanager.core.ui.R.string.no_records),
                style = HmType.heroValue,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("steps.detail.total"),
            )
            Text(
                text = stringResource(com.ruizurraca.healthmanager.core.designsystem.R.string.steps_unit),
                style = HmType.unit,
                color = hmAccent(AccentKey.STEPS),
                modifier = Modifier.padding(top = HmSpacing.cardPadding),
            )
        }
    }
}

/** DESIGN §12: the hourly axis prints `0h 6h 12h 18h 24h`. */
@Composable
private fun hourlyAxisLabels(): List<String> = stringArrayResource(R.array.steps_axis_labels).toList()

@Composable
private fun ChartCard(chart: StepsDayChart) {
    MetricsCard(onClick = null, modifier = Modifier.testTag("steps.detail.chart")) {
        Text(
            text = stringResource(R.string.steps_distribution),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.STEPS),
        )
        MetricsHourlyChart(
            bars = chart.bars,
            hours = chart.hours,
            maxValue = chart.barsMax,
            // The mapper already divided by its own scale: the line is drawn against 0..1. Passing the
            // step total here flattened it onto the baseline (P13-03).
            cumulative = chart.cumulative.map { it.y },
            accent = AccentKey.STEPS,
            xLabels = hourlyAxisLabels(),
            modifier = Modifier.testTag("steps.detail.chart.plot"),
            description =
                if (chart.peakValue != null && chart.peakHour != null) {
                    stringResource(R.string.steps_chart_description, chart.totalLabel, chart.peakValue, chart.peakHour)
                } else {
                    stringResource(R.string.steps_hourly_title)
                },
        )
        // The legend names all three marks; `[Q13]=A` keeps the unit out of it and in the summary.
        // A `FlowRow`, not a `Row`: at 200 % the three entries do not fit on one line, and a `Row`
        // squeezes the last one into a one-character column instead of moving it to a second line.
        FlowRow(
            modifier = Modifier.fillMaxWidth().testTag("steps.detail.legend"),
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
            verticalArrangement = Arrangement.spacedBy(HmSpacing.groupGap),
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
        // `softWrap` lets the entry break between its own words; without it a squeezed entry keeps
        // its one line and the `FlowRow` has nothing to wrap, so it shrinks it to a column.
        softWrap = true,
        modifier = Modifier.testTag("steps.detail.legend.entry"),
    )
}

/**
 * DESIGN §6.3: the two peak cards sit side by side and **stack when they do not fit**. "Fit" is a
 * measured fact, not a guess: the hour range is drawn at `cardValue` on one line, so a half-width card
 * narrower than that range would split it (`18:00–19:0 / 0` on a 411 dp phone). [PeakCardsPolicy] turns
 * the two measurements into the decision, and it is a pure function so the rule is asserted as a value.
 */
@Composable
private fun PeakCards(
    hour: String,
    value: String,
) {
    val gap = HmSpacing.cardGap
    val padding = HmSpacing.cardPadding
    val style = HmType.cardValue
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val available = with(LocalDensity.current) { maxWidth.toPx() }
        val hourWidth =
            measurer
                .measure(hour, style)
                .size.width
                .toFloat()
        val paddingPx = with(LocalDensity.current) { padding.toPx() }
        val gapPx = with(LocalDensity.current) { gap.toPx() }
        val sideBySide =
            PeakCardsPolicy.sideBySide(
                available = available,
                hourWidth = hourWidth,
                padding = paddingPx,
                gap = gapPx,
            )
        if (sideBySide) {
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                PeakCard(
                    labelRes = R.string.steps_peak_hour,
                    figure = hour,
                    tag = "steps.detail.peak_hour",
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
                PeakCard(
                    labelRes = R.string.steps_peak_value,
                    figure = value,
                    tag = "steps.detail.peak_value",
                    modifier = Modifier.weight(1f),
                    softWrap = false,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                PeakCard(R.string.steps_peak_hour, hour, "steps.detail.peak_hour", Modifier, softWrap = false)
                PeakCard(R.string.steps_peak_value, value, "steps.detail.peak_value")
            }
        }
    }
}

/** The side-by-side rule: a half-width card must hold the hour range plus its own inner padding. */
internal object PeakCardsPolicy {
    fun sideBySide(
        available: Float,
        hourWidth: Float,
        padding: Float,
        gap: Float,
    ): Boolean {
        val half = (available - gap) / HALF_DIVISOR
        return half >= hourWidth + padding * HALF_DIVISOR
    }

    private const val HALF_DIVISOR = 2f
}

@Composable
private fun PeakCard(
    @androidx.annotation.StringRes labelRes: Int,
    figure: String,
    tag: String,
    modifier: Modifier = Modifier,
    softWrap: Boolean = true,
) {
    MetricsCard(onClick = null, modifier = modifier) {
        Text(
            text = stringResource(labelRes),
            style = HmType.cardLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = figure,
            style = HmType.cardValue,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag(tag),
            softWrap = softWrap,
        )
    }
}
