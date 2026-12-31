package com.ruizurraca.healthmanager.navigation

import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.ruizurraca.healthmanager.feature.insights.AiReportActions
import com.ruizurraca.healthmanager.feature.insights.AiReportScreen
import com.ruizurraca.healthmanager.feature.insights.AiReportViewModel
import com.ruizurraca.healthmanager.feature.insights.AiScopeArgs

/** P19-17: the AI report. Its ViewModel reads both arguments from the entry's `SavedStateHandle`. */
internal fun NavGraphBuilder.insightsRoute(onBack: () -> Unit) {
    composable(
        route = Routes.INSIGHTS,
        arguments =
            listOf(
                navArgument(AiScopeArgs.KIND) { type = NavType.StringType },
                // Absent for the dashboard, which is not about one thing.
                navArgument(AiScopeArgs.KEY) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) {
        val viewModel: AiReportViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        AiReportScreen(
            title = viewModel.title,
            state = state,
            actions =
                AiReportActions(
                    back = onBack,
                    allowCloud = viewModel::allowCloud,
                    declineCloud = viewModel::declineCloud,
                    generate = viewModel::generate,
                    download = viewModel::download,
                    retry = viewModel::retry,
                ),
        )
    }
}
