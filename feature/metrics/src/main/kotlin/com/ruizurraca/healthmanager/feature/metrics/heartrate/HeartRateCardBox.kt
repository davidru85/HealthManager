package com.ruizurraca.healthmanager.feature.metrics.heartrate

import androidx.compose.foundation.layout.Arrangement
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
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsLineChart
import com.ruizurraca.healthmanager.feature.metrics.ui.MetricsStaticCard

/**
 * The heart-rate card shared by the sleep and exercise details (P11-15). It is composed only when
 * there is a range: an interval with no reading has no card, never a card full of dashes.
 */
@Composable
fun HeartRateCardBox(
    ui: HeartRateCardUi?,
    modifier: Modifier = Modifier,
) {
    if (ui == null) return
    MetricsStaticCard(accent = AccentKey.HEART_RATE, modifier = modifier.testTag("hr.card")) {
        Text(
            text = stringResource(R.string.heart_label),
            style = HmType.cardLabel,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        MetricsLineChart(
            // x is a fraction of the range, which is what the chart's canvas expects.
            points = ui.chartPoints,
            yMin = ui.yMin,
            yMax = ui.yMax,
            description = ui.description,
            accent = AccentKey.HEART_RATE,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.GRID.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(text = ui.startLabel, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = ui.endLabel, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.CARD_GAP.dp),
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.SCREEN_MARGIN.dp),
        ) {
            HeartFigure(stringResource(R.string.hr_min), ui.min, "hr.min")
            HeartFigure(stringResource(R.string.hr_avg), ui.avg, "hr.avg")
            HeartFigure(stringResource(R.string.hr_max), ui.max, "hr.max")
        }
    }
}

@Composable
private fun HeartFigure(
    label: String,
    value: String,
    tag: String,
) {
    androidx.compose.foundation.layout.Column(modifier = Modifier.testTag(tag)) {
        Text(text = label, style = HmType.caption, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = "$value ${stringResource(R.string.bpm_unit)}",
            style = HmType.body,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Preview(name = "Heart-rate card, light", showBackground = true)
@Composable
private fun HeartRateCardLightPreview() = HeartRateCardPreview(dark = false)

@Preview(name = "Heart-rate card, dark", showBackground = true, backgroundColor = 0xFF0A0B12)
@Composable
private fun HeartRateCardDarkPreview() = HeartRateCardPreview(dark = true)

@Composable
private fun HeartRateCardPreview(dark: Boolean) {
    HmTheme(darkTheme = dark) {
        HeartRateCardBox(
            ui =
                HeartRateCardUi(
                    min = "58",
                    avg = "72",
                    max = "121",
                    yMin = 50.0,
                    yMax = 130.0,
                    startLabel = "00:00",
                    endLabel = "23:59",
                    chartPoints =
                        listOf(
                            com.ruizurraca.healthmanager.feature.metrics.ui
                                .LinePoint(x = 0f, y = 62.0),
                            com.ruizurraca.healthmanager.feature.metrics.ui
                                .LinePoint(x = 1f, y = 80.0),
                        ),
                    description = "Heart rate over the range",
                ),
        )
    }
}
