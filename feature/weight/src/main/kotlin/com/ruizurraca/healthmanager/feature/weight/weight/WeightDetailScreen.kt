package com.ruizurraca.healthmanager.feature.weight.weight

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
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmCardCaption
import com.ruizurraca.healthmanager.core.designsystem.HmHeroCard
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.AiPillKind
import com.ruizurraca.healthmanager.core.ui.MetricsNoRecords
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.MetricsStaticCard
import com.ruizurraca.healthmanager.core.ui.MetricsTrendChart
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.weight.R

/**
 * `weight/{weightId}`: the entry's value, its date, its signed change against the previous entry,
 * the trend with a dashed line at this value, and the origin app. One dot is not a trend, so the
 * chart is absent with a single entry.
 */
@Composable
fun WeightDetailScreen(
    state: MetricsUiState<WeightDetailUi>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    /** P17-02: the shared running line, true only for a sync the user started. */
    progress: Boolean = false,
    onGrant: () -> Unit = {},
    onRetry: () -> Unit = {},
    /** P19-17: opens the AI report about what this screen shows. */
    onAskAi: () -> Unit = {},
) {
    MetricsScreen(
        eyebrow = state.eyebrowOrEmpty(),
        title = stringResource(R.string.weight_detail_title),
        progress = progress,
        onBack = onBack,
        pill = { AiPill(kind = AiPillKind.ASK, onClick = onAskAi) },
        modifier = modifier,
    ) {
        weightItems(state, onGrant, onRetry)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.weightItems(
    state: MetricsUiState<WeightDetailUi>,
    onGrant: () -> Unit,
    onRetry: () -> Unit,
) {
    when (state) {
        MetricsUiState.Loading -> Unit
        MetricsUiState.NoData -> hmSection(key = "empty") { MetricsNoRecords() }

        MetricsUiState.NotSynced -> {
            hmSection(key = "not_synced") {
                com.ruizurraca.healthmanager.core.ui
                    .MetricsNotSynced()
            }
        }
        is MetricsUiState.PermissionMissing ->
            hmSection(key = "permission") {
                com.ruizurraca.healthmanager.core.ui
                    .MetricsPermission(onGrant = onGrant)
            }
        is MetricsUiState.Failed ->
            hmSection(key = "banner") {
                com.ruizurraca.healthmanager.core.ui
                    .MetricsFailed(state = state, onRetry = onRetry)
            }
        is MetricsUiState.Content -> {
            val ui = state.value
            hmSection(key = "weight_hero") { WeightHero(ui) }
            ui.chart?.let { chart ->
                hmSection(key = "weight_chart") {
                    MetricsStaticCard(
                        modifier = Modifier.testTag("weight.detail.chart"),
                    ) {
                        Text(
                            text = stringResource(R.string.weight_chart_title),
                            style = HmType.cardLabel,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        MetricsTrendChart(
                            points = chart.points,
                            yMin = chart.yMin,
                            yMax = chart.yMax,
                            yLabels = chart.yLabels,
                            xLabels = chart.xLabels,
                            description = stringResource(R.string.weight_chart_title),
                            accent = AccentKey.WEIGHT,
                            dashedAt = chart.dashedAt,
                            showDots = true,
                        )
                    }
                }
            }
            hmSection(key = "weight_rows") { WeightRows(ui) }
        }
    }
}

@Composable
private fun WeightHero(ui: WeightDetailUi) {
    HmHeroCard(accent = AccentKey.WEIGHT) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.weight_label),
                style = HmType.cardLabel,
                color = hmAccent(AccentKey.WEIGHT),
            )
            HmCardCaption(text = ui.date)
            Row(verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                Text(
                    text = ui.value,
                    style = HmType.heroValue,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("weight.detail.value"),
                )
                Text(
                    text = ui.unit,
                    style = HmType.unit,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = HmSpacing.grid),
                )
            }
            ui.change?.let {
                Text(
                    text = it,
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("weight.detail.change"),
                )
            }
        }
    }
}

@Composable
private fun WeightRows(ui: WeightDetailUi) {
    MetricsStaticCard {
        ui.rows.forEach { row ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = HmSpacing.grid)
                        .testTag("weight.detail.row.${row.labelKey}"),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(row.labelKey),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(text = row.value, style = HmType.body, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

/** The eyebrow is the entry's long date while the state has one; empty otherwise. */
private fun MetricsUiState<WeightDetailUi>.eyebrowOrEmpty(): String =
    (this as? MetricsUiState.Content)?.value?.eyebrow.orEmpty()

@androidx.compose.ui.tooling.preview.Preview(name = "Weight detail", showBackground = true)
@Composable
private fun WeightDetailPreview() =
    com.ruizurraca.healthmanager.core.designsystem.HmTheme {
        WeightDetailScreen(
            state =
                MetricsUiState.Content(
                    WeightDetailUi(
                        eyebrow = "TUESDAY, 15 DECEMBER",
                        date = "15/12/2026 09:00",
                        value = "75.0",
                        unit = "kg",
                        change = "\u22125.0 kg",
                        chart = null,
                        rows =
                            listOf(
                                WeightDetailRow(R.string.weight_row_date, "15/12/2026 09:00"),
                                WeightDetailRow(R.string.weight_row_change, "\u22125.0 kg"),
                                WeightDetailRow(R.string.weight_row_source, "Fitbit"),
                                WeightDetailRow(R.string.weight_value, "75.0 kg"),
                            ),
                    ),
                ),
            onBack = {},
        )
    }
