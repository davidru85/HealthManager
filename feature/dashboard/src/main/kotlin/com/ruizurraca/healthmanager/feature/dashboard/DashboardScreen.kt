package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.ruizurraca.healthmanager.core.designsystem.EdgeToEdgeContent
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.LocalHmExtendedColors
import com.ruizurraca.healthmanager.core.domain.AgeBucket
import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.domain.toAgeBucket

/**
 * The dashboard frame: header, freshness line, banners, the hero slot and then the cards in a grid
 * whose column count follows the width (DESIGN §9). It is stateless on purpose — every value comes in,
 * every action goes out — so the whole screen is testable with fake slots and no ViewModel.
 *
 * There is no all-screen spinner: the first frame is "not synced yet" and each card owns its own
 * loading state, as the design requires.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    state: DashboardUiState,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit,
    onBannerAction: (BannerAction) -> Unit,
    hero: @Composable () -> Unit,
    cards: List<@Composable () -> Unit>,
    modifier: Modifier = Modifier,
    /**
     * The last failure worth a transient message, or null. A parameter rather than the ViewModel's
     * event flow, so the screen stays stateless and previewable and the copy keeps coming from
     * `stringRes()` here instead of being rebuilt in `:app`.
     */
    snackbarMessage: DashboardBannerMessage? = null,
    onSnackbarShown: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val message = snackbarMessage?.let { stringResource(it.stringRes()) }
    LaunchedEffect(snackbarMessage) {
        if (message != null) {
            // Shown once per value: the caller clears it, so a recomposition does not re-show it.
            snackbarHostState.showSnackbar(message)
            onSnackbarShown()
        }
    }
    // The screen clears the system bars itself (DESIGN §3.9): the activity applies no padding, so a
    // background can draw behind them and the last card stays reachable.
    EdgeToEdgeContent(modifier = modifier) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
        ) { padding ->
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                    // The header, the freshness line and the banners share the grid's column, cap
                    // included: on a 960 dp window the grid is centred and a header left at the window
                    // margin began 104 dp to its left, which reads as two misaligned columns.
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val gutter = DashboardGridPolicy.contentPadding(maxWidth)
                        Column(modifier = Modifier.padding(horizontal = gutter)) {
                            DashboardTopBar(onOpenSettings = onOpenSettings, onRefresh = onRefresh)
                            Text(
                                text = freshnessText(state),
                                style = HmType.caption,
                                color = freshnessColor(state),
                                modifier = Modifier.testTag("dashboard.freshness"),
                            )
                            state.banners.forEach { banner ->
                                DashboardBannerRow(banner = banner, onAction = { banner.action?.let(onBannerAction) })
                            }
                        }
                    }
                    PullToRefresh(
                        isRefreshing = state.isRefreshing,
                        onRefresh = onRefresh,
                        hero = hero,
                        cards = cards,
                    )
                }
            }
        }
    }
}

/**
 * Stale data is a warning, not an error: it says the saved numbers are old, which is not a failure.
 * It uses the extended `warning` token so the colour is the one the design measured.
 */
@Composable
private fun freshnessColor(state: DashboardUiState): androidx.compose.ui.graphics.Color =
    if (state.freshness is Freshness.Stale) {
        LocalHmExtendedColors.current.warning
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

@Composable
private fun PullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    hero: @Composable () -> Unit,
    cards: List<@Composable () -> Unit>,
) {
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.testTag("dashboard.pull_to_refresh"),
    ) {
        // The width the grid actually gets decides the layout, read from the box that holds it: a
        // foldable that unfolds or a rotation re-lays out without a relaunch, and the number is the
        // available width rather than the screen's, so insets are already accounted for.
        BoxWithConstraints(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            val columns = DashboardGridPolicy.columns(maxWidth)
            val cap = DashboardGridPolicy.maxContentWidth(maxWidth)
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = rememberLazyGridState(),
                modifier = cap?.let { Modifier.widthIn(max = it) } ?: Modifier,
                contentPadding = PaddingValues(HmSpacing.screenMargin),
                horizontalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
                verticalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(modifier = Modifier.testTag("dashboard.hero_slot")) { hero() }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(
                        text = stringResource(R.string.dashboard_cards),
                        style = HmType.eyebrow,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                val spans = DashboardGridPolicy.spans(cards.size, columns)
                // The span comes from the policy: the last card of a count that leaves a cell empty takes
                // the whole row, and without passing it here that decision never reached the grid.
                itemsIndexed(cards, span = { index, _ -> GridItemSpan(spans.getOrElse(index) { 1 }) }) { index, card ->
                    Column(modifier = Modifier.fillMaxWidth().testTag("dashboard.card_slot.$index")) {
                        card()
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTopBar(
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = HmSpacing.grid),
    ) {
        Text(
            text = stringResource(R.string.dashboard_eyebrow),
            style = HmType.eyebrow,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        // The title owns the row. Sharing it with the two actions left it the leftover width, and at
        // 200 % font scale that broke it inside a word: "Healt / h / Mana / ger".
        Text(
            text = stringResource(R.string.dashboard_title),
            style = HmType.title,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.fillMaxWidth().testTag("dashboard.title").semantics { heading() },
        )
        // Text buttons, not icon buttons: the label inside a 40 dp box clipped to "Setti/ngs" and
        // "Refre/sh" on device, and in Spanish it was worse. A `FlowRow` keeps them whole and lets
        // the second fall under the first when two labels no longer fit side by side.
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(top = HmSpacing.grid),
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.grid),
            verticalArrangement = Arrangement.spacedBy(HmSpacing.grid),
        ) {
            TextButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("dashboard.settings_button"),
            ) {
                Text(stringResource(R.string.dashboard_settings))
            }
            TextButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("dashboard.refresh_button"),
            ) {
                Text(stringResource(R.string.dashboard_refresh))
            }
        }
    }
}

/** A running sync says "updating" and keeps the previous age in parentheses when there is one. */
@Composable
private fun freshnessText(state: DashboardUiState): String {
    if (!state.isRefreshing) return ageText(state.freshness)
    val previous =
        (state.freshness as? Freshness.Fresh)?.age?.toAgeBucket()
            ?: (state.freshness as? Freshness.Stale)?.age?.toAgeBucket()
    val updating = stringResource(R.string.updating)
    return if (previous == null) updating else "$updating (${ageTextFor(previous)})"
}

@Composable
private fun ageText(freshness: Freshness): String {
    val bucket =
        when (freshness) {
            Freshness.Never -> null
            is Freshness.Fresh -> freshness.age.toAgeBucket()
            is Freshness.Stale -> freshness.age.toAgeBucket()
        }
    return when {
        bucket == null -> stringResource(R.string.not_synced)
        else -> ageTextFor(bucket)
    }
}

@Composable
private fun ageTextFor(bucket: AgeBucket): String =
    when (bucket) {
        AgeBucket.JustNow -> stringResource(R.string.updated_just_now)
        is AgeBucket.Minutes -> stringResource(R.string.updated_minutes, bucket.n)
        is AgeBucket.Hours -> stringResource(R.string.updated_hours, bucket.n)
        is AgeBucket.Days -> stringResource(R.string.updated_days, bucket.n)
    }
