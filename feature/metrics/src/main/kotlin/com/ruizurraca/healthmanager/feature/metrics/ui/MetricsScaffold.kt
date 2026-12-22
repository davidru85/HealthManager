package com.ruizurraca.healthmanager.feature.metrics.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.feature.metrics.R
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/**
 * The frame every list and detail screen shares: back button, eyebrow, serif title, an optional refresh
 * action, an optional progress line, the freshness line, and then the screen's own items.
 *
 * The header scrolls with the content (it is the first item, not a `TopAppBar`): on a 200 % font scale a
 * fixed top bar eats most of the screen, and the design has the title as part of the page.
 */
@Composable
fun MetricsScreen(
    eyebrow: String,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    progress: Boolean = false,
    freshness: MetricsFreshness? = null,
    pill: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding =
                PaddingValues(
                    start = HmSpacing.SCREEN_MARGIN.dp,
                    end = HmSpacing.SCREEN_MARGIN.dp,
                    top = HmSpacing.SCREEN_MARGIN.dp,
                    // The pill floats over the last row; the padding is what keeps it from covering it.
                    bottom = if (pill == null) HmSpacing.SCREEN_MARGIN.dp else PILL_CLEARANCE.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(HmSpacing.CARD_GAP.dp),
        ) {
            item(key = "header") {
                Header(eyebrow = eyebrow, title = title, onBack = onBack, trailing = trailing)
            }
            if (progress) {
                item(key = "progress") {
                    LinearProgressIndicator(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(top = HmSpacing.GRID.dp)
                                .testTag("metrics.progress"),
                    )
                }
            }
            freshness?.let {
                item(key = "freshness") { FreshnessLine(it) }
            }
            content()
        }
        pill?.let {
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(
                            end = HmSpacing.SCREEN_MARGIN.dp,
                            bottom = HmSpacing.SCREEN_MARGIN.dp,
                        ),
            ) { it() }
        }
    }
}

@Composable
private fun Header(
    eyebrow: String,
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)?,
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("metrics.back")) {
                Icon(
                    painter = painterResource(DsR.drawable.ic_back),
                    contentDescription = stringResource(R.string.back),
                    modifier = Modifier.size(HmShape.ICON_SIZE.dp),
                )
            }
            trailing?.invoke()
        }
        Text(
            text = eyebrow,
            style = HmType.eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = HmSpacing.GRID.dp).testTag("metrics.eyebrow"),
        )
        Text(
            text = title,
            style = HmType.title,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("metrics.title"),
        )
    }
}

@Composable
private fun FreshnessLine(freshness: MetricsFreshness) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HmSpacing.GRID.dp),
    ) {
        if (freshness.isStale) {
            Icon(
                painter = painterResource(DsR.drawable.ic_warning),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(HmShape.ICON_SIZE.dp),
            )
        }
        Text(
            text = freshness.text,
            style = HmType.caption,
            color =
                if (freshness.isStale) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            modifier = Modifier.testTag("metrics.freshness"),
        )
    }
}

private const val PILL_CLEARANCE = HmSpacing.SCREEN_MARGIN + HmShape.MIN_TOUCH_TARGET + HmSpacing.CARD_GAP

@Preview(name = "MetricsScreen light", showBackground = true)
@Composable
private fun MetricsScreenLightPreview() = MetricsScreenPreview(dark = false)

@Preview(name = "MetricsScreen dark", showBackground = true, backgroundColor = 0xFF0A0B12)
@Composable
private fun MetricsScreenDarkPreview() = MetricsScreenPreview(dark = true)

@Composable
private fun MetricsScreenPreview(dark: Boolean) {
    HmTheme(darkTheme = dark) {
        MetricsScreen(
            eyebrow = "Telemetry and metrics",
            title = "Steps",
            onBack = {},
            trailing = {
                IconButton(onClick = {}, modifier = Modifier.testTag("metrics.refresh")) {
                    Icon(
                        painter = painterResource(DsR.drawable.ic_refresh),
                        contentDescription = stringResource(R.string.refresh),
                    )
                }
            },
            progress = true,
            freshness = MetricsFreshness(text = "Updated 3 h ago", isStale = false),
            pill = { AiPill() },
        ) {
            item(key = "one") {
                MetricsStaticCard(accent = com.ruizurraca.healthmanager.core.designsystem.AccentKey.STEPS) {
                    Text("12,345", style = HmType.cardValue)
                }
            }
        }
    }
}
