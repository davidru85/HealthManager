package com.ruizurraca.healthmanager.core.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.AccentKey
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.hmAccent

/**
 * DESIGN §12, labeled bars: one slot per entry, a bar at most 26 dp wide with 6 dp rounded tops, the
 * value above and the slot's label below. A missing value draws nothing; a real zero keeps the stub
 * that says "measured, and it was zero". Every value label is dropped when any of them is wider than
 * its slot, so a row never shows four labels where there were seven nights.
 */
@Composable
fun MetricsLabeledBarChart(
    bars: List<LabeledBar>,
    description: String,
    modifier: Modifier = Modifier,
    accent: AccentKey = AccentKey.SLEEP,
) {
    val accentColor = hmAccent(accent)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val labelStyle = MaterialTheme.typography.bodyMedium
    val measurer = rememberTextMeasurer()
    Canvas(
        modifier =
            modifier
                .fillMaxWidth()
                .height(HmShape.chartHeightBars)
                .testTag("metrics.chart.labeled")
                .clearAndSetSemantics { contentDescription = description },
    ) {
        if (bars.isEmpty()) return@Canvas
        val slot = size.width / bars.size
        val band = labelBand(labelStyle, measurer)
        val plot = (size.height - band * 2).coerceAtLeast(1f)
        val top = bars.mapNotNull { it.value }.maxOrNull() ?: 0.0
        val labelWidths =
            bars.mapNotNull { it.valueLabel }.map {
                measurer
                    .measure(it, labelStyle)
                    .size.width
                    .toFloat()
            }
        val labelsFit = ChartGeometry.valueLabelsFit(labelWidths, slotWidth = slot)
        bars.forEachIndexed { index, bar ->
            val value = bar.value
            val centre = ChartGeometry.slotCentre(index, bars.size, size.width)
            if (value != null) {
                val barWidth = minOf(LABELED_BAR_MAX.toPx(), slot * BAR_WIDTH_FRACTION)
                val extent = ChartGeometry.labeledBar(value, max = top, height = plot, band = band)
                if (extent != null) {
                    drawRoundedBar(
                        color = accentColor,
                        bar =
                            BarSpec(
                                left = centre - barWidth / 2f,
                                width = barWidth,
                                top = extent.start,
                                height = extent.endInclusive - extent.start,
                                radius = BAR_RADIUS,
                                allCorners = true,
                            ),
                    )
                }
                if (labelsFit) {
                    bar.valueLabel?.let { centredText(measurer, it, labelStyle, muted, centre, LABEL_TOP) }
                }
            }
            centredText(measurer, bar.label, labelStyle, muted, centre, size.height - band)
        }
    }
}

private const val BAR_WIDTH_FRACTION = 0.56f
private const val LABEL_TOP = 0f
private val LABELED_BAR_MAX = 26.dp

/** DESIGN §14.3: the labeled bars round all four corners by 8 dp. */
private val BAR_RADIUS = 8.dp

@Preview(name = "Labeled bars, light", showBackground = true)
@Preview(
    name = "Labeled bars, dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun MetricsLabeledBarChartPreview() {
    HmTheme(dynamicColor = false) {
        MetricsLabeledBarChart(
            bars = PREVIEW_BARS,
            description = "Sleep, last 7 nights",
        )
    }
}

private val PREVIEW_BARS =
    listOf(
        LabeledBar("Mon", "7.2h", 7.2),
        LabeledBar("Tue", null, null),
        LabeledBar("Wed", "0", 0.0),
        LabeledBar("Thu", "8.6h", 8.6),
    )
