package com.ruizurraca.healthmanager.feature.metrics.sleep

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateCardBox
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateCardUi
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsScreen
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsStaticCard
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsUiState
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/**
 * `sleep/{sessionId}`: the proportion bar, the night progression and the breakdown. A night with no
 * stages (or only SLEEPING/UNKNOWN) replaces the last two with one line, never four zero rows.
 */
@Composable
fun SleepDetailScreen(
    state: MetricsUiState<SleepDetailUi?>,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    heartRate: HeartRateCardUi? = null,
) {
    MetricsScreen(
        eyebrow = stringResource(R.string.metrics_eyebrow),
        title = stringResource(R.string.sleep_label),
        onBack = onBack,
        modifier = modifier,
        trailing = {
            IconButton(onClick = onRefresh, modifier = Modifier.testTag("metrics.refresh")) {
                Icon(
                    painter = painterResource(DsR.drawable.ic_refresh),
                    contentDescription = stringResource(R.string.refresh),
                )
            }
        },
    ) {
        when (state) {
            MetricsUiState.Loading -> Unit
            MetricsUiState.NoData -> item(key = "empty") { Text(stringResource(R.string.no_records)) }
            is MetricsUiState.PermissionMissing -> item(key = "empty") { Text(stringResource(R.string.no_records)) }
            is MetricsUiState.Failed -> item(key = "empty") { Text(stringResource(R.string.no_records)) }
            is MetricsUiState.Content -> {
                val detail = state.value
                if (detail == null) {
                    item(key = "empty") { Text(stringResource(R.string.no_records)) }
                } else {
                    item(key = "sleep_header") { SleepDetailHeader(detail) }
                    if (detail.hasStages) {
                        item(key = "proportion") { SleepProportionCard(detail) }
                        item(key = "breakdown") { SleepBreakdownCard(detail) }
                    } else {
                        item(key = "no_stages") { SleepNoStages() }
                    }
                    // The same card the exercise detail uses; absent when the night has no reading.
                    if (heartRate != null) {
                        item(key = "heart_rate") { HeartRateCardBox(ui = heartRate) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepDetailHeader(detail: SleepDetailUi) {
    MetricsStaticCard(accent = AccentKey.SLEEP) {
        Text(
            text = detail.wakeDate,
            style = HmType.cardLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("sleep.detail.chip"),
        )
        Text(text = detail.times, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = detail.total,
            style = HmType.heroValue,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("sleep.detail.total"),
        )
    }
}

/** The proportion bar: one coloured segment per group, widths from the groups' own denominator. */
@Composable
private fun SleepProportionCard(detail: SleepDetailUi) {
    MetricsStaticCard(accent = AccentKey.SLEEP, modifier = Modifier.testTag("sleep.detail.proportion")) {
        Row(modifier = Modifier.fillMaxWidth().height(BAR_HEIGHT.dp).clip(RoundedCornerShape(BAR_RADIUS.dp))) {
            detail.proportion.forEach { (group, fraction) ->
                Box(
                    modifier =
                        Modifier
                            .weight(fraction.coerceAtLeast(MIN_FRACTION))
                            .fillMaxWidth()
                            .background(hmAccent(group.accent())),
                )
            }
        }
        SleepProgression(detail)
    }
}

/** Four rows, one per group, each block positioned across the night. */
@Composable
private fun SleepProgression(detail: SleepDetailUi) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.CARD_GAP.dp).testTag("sleep.detail.progression"),
        verticalArrangement = Arrangement.spacedBy(HmSpacing.GRID.dp),
    ) {
        detail.progression.forEach { row ->
            val color = hmAccent(row.group.accent())
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(row.group.label()),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(LABEL_WIDTH.dp),
                )
                Canvas(modifier = Modifier.fillMaxWidth().height(BLOCK_HEIGHT.dp)) {
                    val top = (size.height - BLOCK_THICKNESS) / 2f
                    row.blocks.forEach { block ->
                        drawRect(
                            color = color,
                            topLeft = Offset(block.fromFraction * size.width, top),
                            size =
                                Size(
                                    (block.toFraction - block.fromFraction).coerceAtLeast(MIN_BLOCK) * size.width,
                                    BLOCK_THICKNESS,
                                ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepBreakdownCard(detail: SleepDetailUi) {
    MetricsStaticCard(accent = AccentKey.SLEEP) {
        detail.breakdown.forEach { row ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = HmSpacing.GRID.dp)
                        .testTag("sleep.detail.breakdown.${row.group.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HmSpacing.GRID.dp),
            ) {
                Box(modifier = Modifier.size(SWATCH.dp).background(hmAccent(row.group.accent())))
                Text(
                    text = stringResource(row.group.label()),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Text(text = row.duration, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(text = row.percent, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun SleepNoStages() {
    Text(
        text = stringResource(R.string.sleep_detail_no_stages),
        style = HmType.body,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    vertical = HmSpacing.SCREEN_MARGIN.dp,
                ).testTag("sleep.detail.no_stages"),
    )
}

private fun SleepStageGroup.label(): Int =
    when (this) {
        SleepStageGroup.AWAKE -> R.string.sleep_group_awake
        SleepStageGroup.REM -> R.string.sleep_group_rem
        SleepStageGroup.LIGHT -> R.string.sleep_group_light
        SleepStageGroup.DEEP -> R.string.sleep_group_deep
    }

private fun SleepStageGroup.accent(): AccentKey =
    when (this) {
        SleepStageGroup.AWAKE -> AccentKey.WEIGHT
        SleepStageGroup.REM -> AccentKey.CALORIES
        SleepStageGroup.LIGHT -> AccentKey.SLEEP
        SleepStageGroup.DEEP -> AccentKey.HEART_RATE
    }

private const val BAR_HEIGHT = 14
private const val BAR_RADIUS = 7
private const val MIN_FRACTION = 0.001f
private const val BLOCK_HEIGHT = 12
private const val BLOCK_THICKNESS = 8f
private const val MIN_BLOCK = 0.002f
private const val LABEL_WIDTH = 44
private const val SWATCH = 10
private const val PREVIEW_LIGHT = 0.6f
private const val PREVIEW_DEEP = 0.3f
private const val PREVIEW_REM = 0.1f
private const val PREVIEW_A = 0.1f
private const val PREVIEW_B = 0.4f
private const val PREVIEW_C = 0.6f
private const val PREVIEW_D = 0.8f

@androidx.compose.ui.tooling.preview.Preview(name = "SleepDetail light", showBackground = true)
@Composable
private fun SleepDetailPreview() =
    com.ruizurraca.healthmanager.core.designsystem.HmTheme {
        SleepDetailScreen(
            state =
                MetricsUiState.Content(
                    SleepDetailUi(
                        wakeDate = "Tuesday, 15 December",
                        times = "00:00 - 07:30",
                        total = "7 h 0 min",
                        hasStages = true,
                        proportion =
                            listOf(
                                SleepStageGroup.LIGHT to PREVIEW_LIGHT,
                                SleepStageGroup.DEEP to PREVIEW_DEEP,
                                SleepStageGroup.REM to PREVIEW_REM,
                            ),
                        progression =
                            SleepStageGroup.entries.map { group ->
                                SleepProgressionRow(
                                    group,
                                    listOf(SleepBlock(PREVIEW_A, PREVIEW_B), SleepBlock(PREVIEW_C, PREVIEW_D)),
                                )
                            },
                        breakdown =
                            listOf(
                                SleepBreakdownRow(SleepStageGroup.LIGHT, "4 h 12 min", "60 %"),
                                SleepBreakdownRow(SleepStageGroup.DEEP, "2 h 6 min", "30 %"),
                            ),
                    ),
                ),
            onBack = {},
            onRefresh = {},
        )
    }
