package com.ruizurraca.healthmanager.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruizurraca.healthmanager.feature.settings.SettingsScreen
import com.ruizurraca.healthmanager.feature.settings.SettingsViewModel

/** The stateful settings route: the feature module owns the screen and the ViewModel. */
@Composable
fun AppSettingsRoute() {
    val viewModel: SettingsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()

    SettingsScreen(
        state = state,
        onSyncNow = viewModel::syncNow,
        onDismissError = viewModel::dismissError,
        onFrequency = viewModel::setFrequency,
        onHistory = viewModel::setHistory,
        onUnits = viewModel::setUnits,
        onMoveSource = viewModel::moveSource,
        sources = sources,
    )
}
