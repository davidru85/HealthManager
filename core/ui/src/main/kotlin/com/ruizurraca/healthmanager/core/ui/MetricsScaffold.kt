package com.ruizurraca.healthmanager.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.ruizurraca.healthmanager.core.designsystem.EdgeToEdgeContent
import com.ruizurraca.healthmanager.core.designsystem.HmRoundIconButton
import com.ruizurraca.healthmanager.core.designsystem.HmScreenHeader
import com.ruizurraca.healthmanager.core.designsystem.HmShape
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.LocalHmExtendedColors
import com.ruizurraca.healthmanager.core.designsystem.hmSection
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.ui.R
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

/** A running sync is only an animated icon: nothing moves aside and nothing is blocked. */
@Composable
private fun SyncIndicator() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.grid),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(modifier = Modifier.size(HmShape.progressSize).testTag("metrics.progress"))
    }
}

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
    refresh: (() -> Unit)? = null,
    progress: Boolean = false,
    freshness: MetricsFreshness? = null,
    historyProgress: ImportProgress? = null,
    loadOlder: com.ruizurraca.healthmanager.core.model.LoadOlderState =
        com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN,
    onLoadOlder: () -> Unit = {},
    pill: (@Composable () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    // A Scaffold on every screen, as DESIGN §3.9 requires: it provides the background **and the
    // content colour**, so no unstyled text or icon can fall back to default black on the dark
    // surface. Without it the back and refresh icons were unreadable in the dark theme.
    EdgeToEdgeContent(modifier = modifier) {
        Scaffold(
            modifier = Modifier.fillMaxSize().testTag("metrics.frame"),
            containerColor = MetricsTones.screenBackground(MaterialTheme.colorScheme),
            contentColor = MetricsTones.screenContent(MaterialTheme.colorScheme),
        ) { insets ->
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("metrics.list"),
                    // Insets as padding, so the content scrolls behind the system bars and the last item
                    // stays reachable (DESIGN §3.9).
                    contentPadding =
                        PaddingValues(
                            start = HmSpacing.screenMargin,
                            end = HmSpacing.screenMargin,
                            top = HmSpacing.screenMargin + insets.calculateTopPadding(),
                            // The pill floats over the last row; the padding is what keeps it from covering it.
                            bottom =
                                (if (pill == null) HmSpacing.screenMargin else PILL_CLEARANCE) +
                                    insets.calculateBottomPadding(),
                        ),
                    // DESIGN §14.7: one block per section, `cardGap` between them; the rows of a list
                    // close up to `groupGap`. Each item adds the difference itself (§14.6).
                    verticalArrangement = Arrangement.spacedBy(HmSpacing.groupGap),
                ) {
                    hmSection(key = "header") {
                        Header(eyebrow = eyebrow, title = title, onBack = onBack, refresh = refresh)
                    }
                    if (progress) {
                        hmSection(key = "progress") { SyncIndicator() }
                    }
                    freshness?.let {
                        hmSection(key = "freshness") { FreshnessLine(it) }
                    }
                    historyProgress?.let { value ->
                        hmSection(key = "history") { MetricsHistoryCaption(value) }
                    }
                    content()
                    loadOlderItem(loadOlder, onLoadOlder)
                }
                pill?.let {
                    Box(
                        modifier =
                            Modifier
                                .align(Alignment.BottomEnd)
                                .padding(
                                    end = HmSpacing.screenMargin,
                                    bottom = HmSpacing.screenMargin + insets.calculateBottomPadding(),
                                ),
                    ) { it() }
                }
            }
        }
    }
}

/**
 * DESIGN §6.3: the lists and details share one header: the round back button, the gold eyebrow, the
 * serif title on its own row. A list adds the round refresh button; a detail shows one only if it
 * already received a refresh callback.
 */
@Composable
private fun Header(
    eyebrow: String,
    title: String,
    onBack: () -> Unit,
    refresh: (() -> Unit)?,
) {
    HmScreenHeader(
        eyebrow = eyebrow,
        title = title,
        leading = {
            HmRoundIconButton(
                icon = painterResource(DsR.drawable.ic_back),
                contentDescription = stringResource(R.string.back),
                onClick = onBack,
                modifier = Modifier.testTag("metrics.back"),
            )
        },
        actions = {
            if (refresh != null) {
                HmRoundIconButton(
                    icon = painterResource(DsR.drawable.ic_refresh),
                    contentDescription = stringResource(R.string.refresh),
                    onClick = refresh,
                    modifier = Modifier.testTag("metrics.refresh"),
                )
            }
        },
        titleTag = "metrics.title",
        eyebrowTag = "metrics.eyebrow",
        modifier = Modifier.testTag("metrics.header"),
    )
}

@Composable
private fun FreshnessLine(freshness: MetricsFreshness) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
    ) {
        if (freshness.isStale) {
            Icon(
                painter = painterResource(DsR.drawable.ic_warning),
                contentDescription = null,
                tint = MetricsTones.staleFreshness(LocalHmExtendedColors.current),
                modifier = Modifier.size(HmShape.iconSize).testTag("metrics.freshness.warning"),
            )
        }
        Text(
            text = freshness.text,
            // DESIGN §14.2: the stale line is emphasized in the metrics frame too, matching the
            // dashboard's.
            style = if (freshness.isStale) MaterialTheme.typography.bodyMediumEmphasized else HmType.caption,
            color =
                if (freshness.isStale) {
                    // Old data is a warning, not a failure: the error colour said "something broke".
                    MetricsTones.staleFreshness(LocalHmExtendedColors.current)
                } else {
                    MetricsTones.freshFreshness(MaterialTheme.colorScheme)
                },
            modifier = Modifier.testTag("metrics.freshness"),
        )
    }
}

/** Bottom content padding a scrolling screen needs so the floating AI pill never covers its last item. */
val PILL_CLEARANCE = HmSpacing.screenMargin + HmShape.minTouchTarget + HmSpacing.cardGap

@Preview(name = "MetricsScreen light", showBackground = true)
@Composable
private fun MetricsScreenLightPreview() = MetricsScreenPreview(dark = false)

@Preview(
    name = "MetricsScreen dark",
    showBackground = true,
    uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun MetricsScreenDarkPreview() = MetricsScreenPreview(dark = true)

@Composable
private fun MetricsScreenPreview(dark: Boolean) {
    HmTheme(darkTheme = dark) {
        MetricsScreen(
            eyebrow = "Telemetry and metrics",
            title = "Steps",
            onBack = {},
            refresh = {},
            progress = true,
            freshness = MetricsFreshness(text = "Updated 3 h ago", isStale = false),
            pill = { AiPill() },
        ) {
            hmSection(key = "one") {
                MetricsStaticCard {
                    Text("12,345", style = HmType.cardValue)
                }
            }
        }
    }
}

/**
 * The footer, appended after the screen's own items: new rows are inserted before it, so Compose keeps
 * the visible row in place and the user stays at the bottom while the older rows appear there (P15-08).
 */
private fun LazyListScope.loadOlderItem(
    state: com.ruizurraca.healthmanager.core.model.LoadOlderState,
    onClick: () -> Unit,
) {
    if (state != com.ruizurraca.healthmanager.core.model.LoadOlderState.HIDDEN) {
        hmSection(key = "load_older") { MetricsLoadOlder(state = state, onClick = onClick) }
    }
}
