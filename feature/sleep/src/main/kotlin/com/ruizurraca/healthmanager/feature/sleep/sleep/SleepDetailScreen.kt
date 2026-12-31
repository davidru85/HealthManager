package com.ruizurraca.healthmanager.feature.sleep.sleep

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmHeroCard
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmStageColors
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.LocalHmExtendedColors
import com.ruizurraca.healthmanager.core.designsystem.hmAccent
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.AiPillKind
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCard
import com.ruizurraca.healthmanager.core.ui.HeartRateChartCardUi
import com.ruizurraca.healthmanager.core.ui.MetricsScreen
import com.ruizurraca.healthmanager.core.ui.MetricsStaticCard
import com.ruizurraca.healthmanager.core.ui.MetricsUiState
import com.ruizurraca.healthmanager.feature.sleep.R
import com.ruizurraca.healthmanager.core.ui.R as CoreStrings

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
    /** P17-02: the shared running line, true only for a sync the user started. */
    progress: Boolean = false,
    heartRate: HeartRateChartCardUi? = null,
    onGrant: () -> Unit = {},
    onRetry: () -> Unit = {},
    /** P19-17: opens the AI report about what this screen shows. */
    onAskAi: () -> Unit = {},
) {
    MetricsScreen(
        eyebrow = eyebrowOf(state) ?: stringResource(CoreStrings.string.metrics_eyebrow),
        title = stringResource(R.string.sleep_detail_title),
        progress = progress,
        onBack = onBack,
        pill = { AiPill(kind = AiPillKind.ASK, onClick = onAskAi) },
        modifier = modifier,
        refresh = onRefresh,
    ) {
        when (state) {
            MetricsUiState.Loading -> Unit
            MetricsUiState.NoData ->
                hmSection(key = "empty") {
                    Text(stringResource(CoreStrings.string.no_records))
                }
            MetricsUiState.NotSynced ->
                hmSection(key = "not_synced") {
                    com.ruizurraca.healthmanager.core.ui
                        .MetricsNotSynced()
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
                val detail = state.value
                if (detail == null) {
                    hmSection(key = "empty") { Text(stringResource(CoreStrings.string.no_records)) }
                } else {
                    hmSection(key = "sleep_header") { SleepDetailHeader(detail) }
                    if (detail.hasStages) {
                        hmSection(key = "proportion") { SleepProportionCard(detail) }
                        hmSection(key = "breakdown") { SleepBreakdownCard(detail) }
                    } else {
                        hmSection(key = "no_stages") { SleepNoStages() }
                    }
                    // The same card the exercise detail uses; absent when the night has no reading.
                    if (heartRate != null) {
                        hmSection(key = "heart_rate") { HeartRateChartCard(ui = heartRate) }
                    }
                }
            }
        }
    }
}

/** DESIGN §6.3: the eyebrow is the night's wake date, absent until the night loads. */
private fun eyebrowOf(state: MetricsUiState<SleepDetailUi?>): String? =
    when (state) {
        is MetricsUiState.Content -> state.value?.wakeDate
        is MetricsUiState.PermissionMissing -> state.cached?.wakeDate
        is MetricsUiState.Failed -> state.cached?.wakeDate
        MetricsUiState.Loading -> null
        MetricsUiState.NoData -> null

        MetricsUiState.NotSynced -> null
    }

@Composable
private fun SleepDetailHeader(detail: SleepDetailUi) {
    HmHeroCard(accent = AccentKey.SLEEP) {
        Text(
            text = stringResource(R.string.sleep_label),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.SLEEP),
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
    MetricsStaticCard(modifier = Modifier.testTag("sleep.detail.proportion")) {
        Text(
            text = stringResource(R.string.sleep_proportion),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.SLEEP),
        )
        Row(
            modifier = Modifier.fillMaxWidth().height(BAR_HEIGHT.dp).clip(RoundedCornerShape(BAR_RADIUS.dp)),
            // DESIGN §14.7: the segment corners are 4 dp, so the segments need a 3 dp gap to read as
            // separate bars inside the bar.
            horizontalArrangement = Arrangement.spacedBy(SEGMENT_GAP.dp),
        ) {
            detail.proportion.forEach { (group, fraction) ->
                Box(
                    modifier =
                        Modifier
                            .testTag("sleep.detail.proportion.segment.${group.name.lowercase()}")
                            .weight(fraction.coerceAtLeast(MIN_FRACTION))
                            .fillMaxHeight()
                            .clip(MaterialTheme.shapes.extraSmall)
                            .background(stageColor(group, LocalHmExtendedColors.current.stages)),
                )
            }
        }
        Text(
            text = stringResource(R.string.sleep_progression),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.SLEEP),
            modifier = Modifier.padding(top = HmSpacing.cardGap),
        )
        SleepProgression(detail)
    }
}

/** Four rows, one per group, each block positioned across the night. */
@Composable
private fun SleepProgression(detail: SleepDetailUi) {
    // FIX-030: one column as wide as the longest name, measured, so no language or font scale breaks a
    // word and the four lanes still start at the same x.
    val labelStyle = LocalTextStyle.current.merge(HmType.caption)
    val labels = detail.progression.map { stringResource(it.group.label()) }
    val measurer = rememberTextMeasurer()
    val widest = labels.maxOfOrNull { measurer.measure(it, labelStyle, maxLines = 1).size.width } ?: 0
    val labelWidth = with(LocalDensity.current) { widest.toDp() }
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.cardGap).testTag("sleep.detail.progression"),
        verticalArrangement = Arrangement.spacedBy(HmSpacing.grid),
    ) {
        detail.progression.forEach { row ->
            val color = stageColor(row.group, LocalHmExtendedColors.current.stages)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
            ) {
                Text(
                    text = stringResource(row.group.label()),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                    modifier =
                        Modifier
                            .width(labelWidth)
                            .testTag("sleep.detail.progression.label.${row.group.name.lowercase()}"),
                )
                Canvas(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(BLOCK_HEIGHT.dp)
                            .testTag("sleep.detail.progression.lane.${row.group.name.lowercase()}"),
                ) {
                    // DESIGN §14.7: 12 dp blocks of radius 6, drawn as rounded rectangles so a block
                    // reads as a stage and not as a stripe.
                    val thickness = BLOCK_THICKNESS.toPx()
                    val top = (size.height - thickness) / 2f
                    val radius =
                        androidx.compose.ui.geometry
                            .CornerRadius(BLOCK_RADIUS.toPx())
                    row.blocks.forEach { block ->
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(block.fromFraction * size.width, top),
                            size =
                                Size(
                                    (block.toFraction - block.fromFraction).coerceAtLeast(MIN_BLOCK) * size.width,
                                    thickness,
                                ),
                            cornerRadius = radius,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SleepBreakdownCard(detail: SleepDetailUi) {
    MetricsStaticCard {
        Text(
            text = stringResource(R.string.sleep_breakdown),
            style = HmType.cardLabel,
            color = hmAccent(AccentKey.SLEEP),
        )
        detail.breakdown.forEach { row ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = HmSpacing.grid)
                        .testTag("sleep.detail.breakdown.${row.group.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
            ) {
                // DESIGN §14.7: the breakdown swatch is a 10 dp circle.
                Box(
                    modifier =
                        Modifier
                            .size(SWATCH.dp)
                            .background(
                                stageColor(row.group, LocalHmExtendedColors.current.stages),
                                androidx.compose.foundation.shape.CircleShape,
                            ),
                )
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
                    vertical = HmSpacing.screenMargin,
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

/**
 * DESIGN §3.3: the four stages are four shades of the sleep hue, never another type's accent. The
 * mapping is exhaustive so a new group becomes a compile error, and it is pure so the colour is
 * asserted as a value.
 */
internal fun stageColor(
    group: SleepStageGroup,
    stages: HmStageColors,
): Color =
    when (group) {
        SleepStageGroup.AWAKE -> stages.awake
        SleepStageGroup.REM -> stages.rem
        SleepStageGroup.LIGHT -> stages.light
        SleepStageGroup.DEEP -> stages.deep
    }

/** DESIGN §14.7: the stage proportion bar is 24 dp high with a 12 dp outer radius. */
private const val BAR_HEIGHT = 24
private const val BAR_RADIUS = 12

/** DESIGN §14.7: 4 dp between segments, which is what the 3 dp gap of the design table resolves to on
 * a 24 dp bar: the segments' own `extraSmall` corners need the separation to be visible. */
private const val SEGMENT_GAP = 3
private const val MIN_FRACTION = 0.001f

/** DESIGN §14.7: the night-progression lanes are 16 dp high, the blocks 12 dp of thickness. */
private const val BLOCK_HEIGHT = 16
private val BLOCK_THICKNESS = 12.dp
private val BLOCK_RADIUS = 6.dp
private const val MIN_BLOCK = 0.002f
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
