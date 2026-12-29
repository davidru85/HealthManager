package com.ruizurraca.healthmanager.feature.calories.calories

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * The calories list, wired (P16-23). The screen accepts `progress` but nothing passed it, so the sync
 * indicator never appeared; the route collects every flow the screen needs. Calories has no open
 * callback: an hourly bucket is not a detail screen.
 */
@Composable
fun CaloriesListRoute(
    viewModel: CaloriesListViewModel,
    onBack: () -> Unit,
    onGrant: () -> Unit,
    onRequestHistory: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    val history by viewModel.importProgress.collectAsStateWithLifecycle()
    val loadOlder by viewModel.loadOlder.collectAsStateWithLifecycle()

    CaloriesListScreen(
        state = state,
        onBack = onBack,
        onRefresh = viewModel::refresh,
        onGrant = onGrant,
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
