package com.ruizurraca.healthmanager.feature.weight.weight

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The weight list, wired (P16-23). The screen accepts `progress` but nothing passed it, so the sync
 * indicator never appeared; the route collects every flow the screen needs.
 */
@Composable
fun WeightListRoute(
    viewModel: WeightListViewModel,
    onBack: () -> Unit,
    onOpenEntry: (String) -> Unit,
    onGrant: () -> Unit,
    onRequestHistory: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    val history by viewModel.importProgress.collectAsStateWithLifecycle()
    val loadOlder by viewModel.loadOlder.collectAsStateWithLifecycle()

    WeightListScreen(
        state = state,
        onBack = onBack,
        onRefresh = viewModel::refresh,
        onGrant = onGrant,
        onOpenEntry = onOpenEntry,
        historyProgress = history,
        loadOlder = loadOlder,
        progress = running,
        onLoadOlder = {
            if (loadOlder == com.ruizurraca.healthmanager.core.model.LoadOlderState.NEEDS_ACCESS) {
                onRequestHistory()
            } else {
                viewModel.onLoadOlder()
            }
        },
    )
}
