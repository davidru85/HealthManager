package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate

/**
 * The steps list, wired (P16-23). The screen accepts `progress` but nothing passed it, so the sync
 * indicator never appeared; the route is the one place that collects every flow and hands the screen
 * what it needs, including the type's own import progress and load-older state.
 */
@Composable
fun StepsListRoute(
    viewModel: StepsListViewModel,
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onGrant: () -> Unit,
    onRequestHistory: () -> Unit,
    /** DESIGN §14.8: the shared-container modifier of one row, supplied by `:app`. */
    rowModifier: @Composable (String) -> Modifier = { Modifier },
    onAskAi: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    val history by viewModel.importProgress.collectAsStateWithLifecycle()
    val loadOlder by viewModel.loadOlder.collectAsStateWithLifecycle()
    val freshness by viewModel.freshness.collectAsStateWithLifecycle()

    StepsListScreen(
        state = state,
        onBack = onBack,
        onAskAi = onAskAi,
        onRefresh = viewModel::refresh,
        onGrant = onGrant,
        onOpenDay = onOpenDay,
        progress = running,
        freshness =
            freshness?.let { age ->
                com.ruizurraca.healthmanager.core.ui.MetricsFreshness(
                    com.ruizurraca.healthmanager.core.ui
                        .ageText(age),
                    age is com.ruizurraca.healthmanager.core.domain.Freshness.Stale,
                )
            },
        historyProgress = history,
        rowModifier = rowModifier,
        loadOlder = loadOlder,
        onLoadOlder = {
            if (loadOlder == com.ruizurraca.healthmanager.core.model.LoadOlderState.NEEDS_ACCESS) {
                onRequestHistory()
            } else {
                viewModel.onLoadOlder()
            }
        },
    )
}
