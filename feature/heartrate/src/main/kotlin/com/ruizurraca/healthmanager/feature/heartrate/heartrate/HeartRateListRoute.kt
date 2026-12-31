package com.ruizurraca.healthmanager.feature.heartrate.heartrate

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The heartrate list, wired (P16-23). The screen accepts `progress` but nothing passed it, so the sync
 * indicator never appeared; the route collects every flow the screen needs.
 */
@Composable
fun HeartRateListRoute(
    viewModel: HeartRateListViewModel,
    onBack: () -> Unit,
    onOpenDay: (java.time.LocalDate) -> Unit,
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

    HeartRateListScreen(
        state = state,
        onBack = onBack,
        onAskAi = onAskAi,
        onRefresh = viewModel::refresh,
        onGrant = onGrant,
        onOpenDay = onOpenDay,
        historyProgress = history,
        rowModifier = rowModifier,
        loadOlder = loadOlder,
        progress = running,
        freshness =
            freshness?.let { age ->
                com.ruizurraca.healthmanager.core.ui.MetricsFreshness(
                    com.ruizurraca.healthmanager.core.ui
                        .ageText(age),
                    age is com.ruizurraca.healthmanager.core.domain.Freshness.Stale,
                )
            },
        onLoadOlder = {
            if (loadOlder == com.ruizurraca.healthmanager.core.model.LoadOlderState.NEEDS_ACCESS) {
                onRequestHistory()
            } else {
                viewModel.onLoadOlder()
            }
        },
    )
}
