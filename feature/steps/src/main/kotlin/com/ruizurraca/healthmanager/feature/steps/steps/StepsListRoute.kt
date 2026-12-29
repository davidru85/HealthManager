package com.ruizurraca.healthmanager.feature.steps.steps

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val running by viewModel.running.collectAsStateWithLifecycle()
    val history by viewModel.importProgress.collectAsStateWithLifecycle()
    val loadOlder by viewModel.loadOlder.collectAsStateWithLifecycle()

    StepsListScreen(
        state = state,
        onBack = onBack,
        onRefresh = viewModel::refresh,
        onGrant = onGrant,
        onOpenDay = onOpenDay,
        progress = running,
        historyProgress = history,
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
