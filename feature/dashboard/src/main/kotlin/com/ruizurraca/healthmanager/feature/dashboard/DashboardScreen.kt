package com.ruizurraca.healthmanager.feature.dashboard

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.ruizurraca.healthmanager.core.designsystem.EdgeToEdgeContent
import com.ruizurraca.healthmanager.core.designsystem.HmEyebrow
import com.ruizurraca.healthmanager.core.designsystem.HmRoundIconButton
import com.ruizurraca.healthmanager.core.designsystem.HmScreenHeader
import com.ruizurraca.healthmanager.core.designsystem.HmSpacing
import com.ruizurraca.healthmanager.core.designsystem.HmTextButton
import com.ruizurraca.healthmanager.core.designsystem.HmType
import com.ruizurraca.healthmanager.core.designsystem.LocalHmExtendedColors
import com.ruizurraca.healthmanager.core.domain.Freshness
import com.ruizurraca.healthmanager.core.domain.toAgeBucket
import com.ruizurraca.healthmanager.core.domain.usecase.DegradedMode
import com.ruizurraca.healthmanager.core.ui.AiPill
import com.ruizurraca.healthmanager.core.ui.PILL_CLEARANCE
import com.ruizurraca.healthmanager.core.designsystem.R as DsR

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
    /** The shared-container modifier of one card, by its index; the hero is index -1. */
    slotModifier: @Composable (Int) -> Modifier = { Modifier },
    /**
     * The last failure worth a transient message, or null. A parameter rather than the ViewModel's
     * event flow, so the screen stays stateless and previewable and the copy keeps coming from
     * `stringRes()` here instead of being rebuilt in `:app`.
     */
    snackbarMessage: DashboardBannerMessage? = null,
    onSnackbarShown: () -> Unit = {},
    /** P19-17: opens the AI report about what this screen shows. */
    onAskAi: () -> Unit = {},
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
    val isRefreshing = state.isRefreshing
    EdgeToEdgeContent(modifier = modifier) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            // DESIGN §14.6: the snackbar takes the `large` corner, like a banner.
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    androidx.compose.material3.Snackbar(
                        snackbarData = data,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.testTag("dashboard.snackbar"),
                    )
                }
            },
            // The FAB slot, so the snackbar rises above the pill instead of hiding under it.
            floatingActionButton = { AiPill(onClick = onAskAi) },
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
                            DashboardTopBar(
                                onOpenSettings = onOpenSettings,
                                onRefresh = onRefresh,
                                isRefreshing = isRefreshing,
                            )
                            // DESIGN §14.2: a stale line is the emphasized caption, so the fact that
                            // the numbers are old reads before the numbers do.
                            Text(
                                text = freshnessText(state),
                                style = freshnessStyle(state),
                                color = freshnessColor(state),
                                modifier = Modifier.testTag("dashboard.freshness"),
                            )
                            DegradedLine(state = state, onBannerAction = onBannerAction)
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
                        slotModifier = slotModifier,
                    )
                }
            }
        }
    }
}

/**
 * P16-27: degraded mode is a fixed line by the freshness line, not a banner. It stays visible with an
 * error and a stale banner on screen, and only the missing background permission offers an action.
 */
@Composable
private fun DegradedLine(
    state: DashboardUiState,
    onBannerAction: (BannerAction) -> Unit,
) {
    if (state.degradedMode == DegradedMode.NONE) return
    androidx.compose.foundation.layout.FlowRow(
        modifier = Modifier.fillMaxWidth().testTag("dashboard.degraded"),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        horizontalArrangement =
            androidx.compose.foundation.layout.Arrangement
                .spacedBy(HmSpacing.grid),
    ) {
        Text(
            text = stringResource(R.string.degraded_line),
            style = HmType.caption,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.degradedMode == DegradedMode.BACKGROUND_PERMISSION_MISSING) {
            HmTextButton(
                onClick = { onBannerAction(BannerAction.TURN_ON_BACKGROUND) },
                modifier = Modifier.testTag("dashboard.degraded_action"),
            ) {
                Text(stringResource(R.string.banner_action_turn_on_background))
            }
        }
    }
}

/** DESIGN §14.2: `bodyMediumEmphasized` while the data is stale, the plain caption otherwise. */
@Composable
private fun freshnessStyle(state: DashboardUiState): androidx.compose.ui.text.TextStyle =
    if (state.freshness is Freshness.Stale) {
        MaterialTheme.typography.bodyMediumEmphasized
    } else {
        HmType.caption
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
    slotModifier: @Composable (Int) -> Modifier,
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
            // DESIGN §14.7: at font scale 1.5 and above the grid drops one column.
            val columns = DashboardGridPolicy.columns(maxWidth, LocalDensity.current.fontScale)
            val cap = DashboardGridPolicy.maxContentWidth(maxWidth)
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                state = rememberLazyGridState(),
                modifier = (cap?.let { Modifier.widthIn(max = it) } ?: Modifier).testTag("dashboard.grid"),
                contentPadding =
                    PaddingValues(
                        start = HmSpacing.screenMargin,
                        top = HmSpacing.screenMargin,
                        end = HmSpacing.screenMargin,
                        bottom = PILL_CLEARANCE,
                    ),
                horizontalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
                verticalArrangement = Arrangement.spacedBy(HmSpacing.cardGap),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(modifier = slotModifier(HERO_INDEX).testTag("dashboard.hero_slot")) { hero() }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    HmEyebrow(
                        text = stringResource(R.string.dashboard_cards),
                        modifier = Modifier.semantics { heading() },
                    )
                }
                val spans = DashboardGridPolicy.spans(cards.size, columns)
                // The span comes from the policy: the last card of a count that leaves a cell empty takes
                // the whole row, and without passing it here that decision never reached the grid.
                itemsIndexed(cards, span = { index, _ -> GridItemSpan(spans.getOrElse(index) { 1 }) }) { index, card ->
                    Column(
                        modifier =
                            slotModifier(index)
                                .fillMaxWidth()
                                .testTag("dashboard.card_slot.$index"),
                    ) {
                        card()
                    }
                }
            }
        }
    }
}

/** The hero is not one of `cards`, so its slot has its own index in [DashboardScreen.slotModifier]. */
const val HERO_INDEX = -1

@Composable
private fun DashboardTopBar(
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit,
    isRefreshing: Boolean = false,
) {
    HmScreenHeader(
        eyebrow = stringResource(R.string.dashboard_eyebrow),
        title = stringResource(R.string.dashboard_title),
        modifier = Modifier.testTag("dashboard.header"),
        // The title's own node keeps the tag the dashboard tests already read.
        titleTag = "dashboard.title",
        actions = {
            HmRoundIconButton(
                icon = painterResource(DsR.drawable.ic_settings),
                contentDescription = stringResource(R.string.dashboard_settings),
                onClick = onOpenSettings,
                modifier = Modifier.testTag("dashboard.settings_button").padding(end = HmSpacing.grid),
            )
            RefreshButton(isRefreshing = isRefreshing, onRefresh = onRefresh)
        },
    )
}

/**
 * The refresh action. It rotates while a sync runs unless the system "remove animations" setting is on,
 * which is the one animation DESIGN §5.3 allows and §5.5 requires to respect the setting.
 */
@Composable
private fun RefreshButton(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
) {
    val animationScale =
        android.provider.Settings.Global.getFloat(
            androidx.compose.ui.platform.LocalContext.current.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            ANIMATIONS_ON,
        )
    val turning = isRefreshing && Motion.shouldRotate(animationScale)
    val motion =
        if (turning) {
            rememberInfiniteTransition(label = "refresh").animateFloat(
                initialValue = 0f,
                targetValue = WHEEL_TURN,
                animationSpec =
                    infiniteRepeatable(
                        animation = tween(durationMillis = Motion.TURN_DURATION_MS, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                label = "refresh-turn",
            )
        } else {
            null
        }
    HmRoundIconButton(
        icon = painterResource(DsR.drawable.ic_refresh),
        contentDescription = stringResource(R.string.dashboard_refresh),
        onClick = onRefresh,
        modifier =
            Modifier
                .testTag("dashboard.refresh_button")
                .graphicsLayer { rotationZ = motion?.value ?: 0f },
    )
}

/** A running sync says "updating" and keeps the previous age in parentheses when there is one. */
@Composable
private fun freshnessText(state: DashboardUiState): String {
    if (!state.isRefreshing) {
        return com.ruizurraca.healthmanager.core.ui
            .ageText(state.freshness)
    }
    val previous =
        (state.freshness as? Freshness.Fresh)?.age?.toAgeBucket()
            ?: (state.freshness as? Freshness.Stale)?.age?.toAgeBucket()
    val updating = stringResource(com.ruizurraca.healthmanager.core.ui.R.string.updating)
    return if (previous == null) {
        updating
    } else {
        val age =
            com.ruizurraca.healthmanager.core.ui
                .ageTextFor(previous)
        "$updating ($age)"
    }
}

/**
 * DESIGN §5.5: the one animation the design allows is the refresh icon turning, and it respects the
 * system "remove animations" setting, which reports an animator duration scale of zero.
 */
internal object Motion {
    const val TURN_DURATION_MS = 900
    private const val ANIMATIONS_OFF = 0f

    /** Pure, so the rule is asserted as a value instead of by watching a frame. */
    fun shouldRotate(animationScale: Float): Boolean = animationScale != ANIMATIONS_OFF
}

private const val WHEEL_TURN = 360f
private const val ANIMATIONS_ON = 1f
