package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.domain.AgeBucket
import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.domain.toAgeBucket

/**
 * The dashboard frame: header, freshness line, banners, the hero slot and then the cards in a
 * two-column grid. It is stateless on purpose — every value comes in, every action goes out — so the
 * whole screen is testable with fake slots and no ViewModel.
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
    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().padding(padding)) {
                DashboardTopBar(onOpenSettings = onOpenSettings, onRefresh = onRefresh)
                Text(
                    text = freshnessText(state),
                    style = HmType.caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier =
                        Modifier
                            .padding(horizontal = HmSpacing.SCREEN_MARGIN.dp)
                            .testTag("dashboard.freshness"),
                )
                state.banners.forEach { banner ->
                    DashboardBannerRow(banner = banner, onAction = { banner.action?.let(onBannerAction) })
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
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = rememberLazyGridState(),
            contentPadding =
                androidx.compose.foundation.layout
                    .PaddingValues(HmSpacing.SCREEN_MARGIN.dp),
            horizontalArrangement = Arrangement.spacedBy(HmSpacing.CARD_GAP.dp),
            verticalArrangement = Arrangement.spacedBy(HmSpacing.CARD_GAP.dp),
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
            val spans = GridLayoutPolicy.spans(cards.size)
            itemsIndexed(cards) { index, card ->
                Column(
                    modifier =
                        Modifier
                            .testTag("dashboard.card_slot.$index")
                            .then(
                                if (spans.getOrNull(index) == 2) {
                                    Modifier.fillMaxWidth()
                                } else {
                                    Modifier
                                },
                            ),
                ) {
                    card()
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
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HmSpacing.SCREEN_MARGIN.dp, vertical = HmSpacing.GRID.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.dashboard_eyebrow),
                style = HmType.eyebrow,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.dashboard_title),
                style = HmType.title,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.semantics { heading() },
            )
        }
        // Text buttons, not icon buttons: the label inside a 40 dp box clipped to "Setti/ngs" and
        // "Refre/sh" on device, and in Spanish it was worse.
        androidx.compose.material3.TextButton(
            onClick = onOpenSettings,
            modifier = Modifier.testTag("dashboard.settings_button"),
        ) {
            Text(stringResource(R.string.dashboard_settings))
        }
        androidx.compose.material3.TextButton(
            onClick = onRefresh,
            modifier = Modifier.testTag("dashboard.refresh_button"),
        ) {
            Text(stringResource(R.string.dashboard_refresh))
        }
    }
}

@Composable
private fun DashboardBannerRow(
    banner: DashboardBanner,
    onAction: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = HmSpacing.SCREEN_MARGIN.dp, vertical = HmSpacing.GRID.dp)
                .testTag("dashboard.banner.${banner.kind.name.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(banner.message.stringRes()),
            style = HmType.caption,
            color =
                if (banner.kind == DashboardBannerKind.ERROR) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            modifier = Modifier.weight(1f),
        )
        banner.action?.let { action ->
            androidx.compose.material3.TextButton(
                onClick = onAction,
                modifier = Modifier.testTag("dashboard.banner_action"),
            ) {
                Text(stringResource(action.stringRes()))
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

@Preview(name = "Dashboard light", showBackground = true)
@Composable
private fun DashboardScreenPreview() {
    HmTheme(darkTheme = false) {
        DashboardScreen(
            state = DashboardUiState(),
            onRefresh = {},
            onOpenSettings = {},
            onBannerAction = {},
            hero = { Text("hero") },
            cards = listOf({ Text("a") }, { Text("b") }),
        )
    }
}

@Preview(name = "Dashboard dark", showBackground = true)
@Composable
private fun DashboardScreenDarkPreview() {
    HmTheme(darkTheme = true) {
        DashboardScreen(
            state = DashboardUiState(),
            onRefresh = {},
            onOpenSettings = {},
            onBannerAction = {},
            hero = { Text("hero") },
            cards = listOf({ Text("a") }),
        )
    }
}
