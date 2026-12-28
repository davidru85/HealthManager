package com.ruizurraca.healthmanager.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissionContractProvider
import com.ruizurraca.healthmanager.feature.dashboard.PermissionViewModel
import com.ruizurraca.healthmanager.feature.metrics.calories.CaloriesListScreen
import com.ruizurraca.healthmanager.feature.metrics.calories.CaloriesListViewModel
import com.ruizurraca.healthmanager.feature.metrics.exercise.ExerciseDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.exercise.ExerciseDetailViewModel
import com.ruizurraca.healthmanager.feature.metrics.exercise.ExerciseListScreen
import com.ruizurraca.healthmanager.feature.metrics.exercise.ExerciseListViewModel
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateDayScreen
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateDayViewModel
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateListScreen
import com.ruizurraca.healthmanager.feature.metrics.heartrate.HeartRateListViewModel
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepDetailViewModel
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepListScreen
import com.ruizurraca.healthmanager.feature.metrics.sleep.SleepListViewModel
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsDetailViewModel
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsListScreen
import com.ruizurraca.healthmanager.feature.metrics.steps.StepsListViewModel
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightDetailScreen
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightDetailViewModel
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightListScreen
import com.ruizurraca.healthmanager.feature.metrics.weight.WeightListViewModel
import java.time.LocalDate

/**
 * The detail and list routes whose screens exist (P11-18). Each `composable` declares its argument
 * with `navArgument`, reads it from the back stack entry, and hands it to the screen; the ViewModel
 * reads the same value from its `SavedStateHandle`, so `hiltViewModel()` gets it for free.
 */
fun NavGraphBuilder.metricRoutes(
    onBack: () -> Unit,
    onOpenSession: (String) -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onOpenExercise: (String) -> Unit,
    onOpenHeartRateDay: (LocalDate) -> Unit,
    onOpenWeightEntry: (String) -> Unit,
) {
    stepsRoutes(onBack, onOpenDay)
    heartRateRoutes(onBack, onOpenHeartRateDay)
    sleepRoutes(onBack, onOpenSession)
    weightAndCaloriesRoutes(onBack, onOpenWeightEntry)
    exerciseRoutes(onBack, onOpenExercise)
}

private fun NavGraphBuilder.stepsRoutes(
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
) {
    composable(Routes.STEPS) {
        val viewModel: StepsListViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val history by viewModel.importProgress.collectAsStateWithLifecycle()
        val loadOlder by viewModel.loadOlder.collectAsStateWithLifecycle()
        val requestHistory = rememberHistoryRequest(viewModel::onAccessResult)
        StepsListScreen(
            state = state,
            onBack = onBack,
            onRefresh = viewModel::refresh,
            onGrant = rememberGrantRequest(),
            onOpenDay = onOpenDay,
            historyProgress = history,
            loadOlder = loadOlder,
            onLoadOlder = {
                if (loadOlder == com.ruizurraca.healthmanager.core.model.LoadOlderState.NEEDS_ACCESS) {
                    requestHistory()
                } else {
                    viewModel.onLoadOlder()
                }
            },
        )
    }
    composable(
        route = Routes.STEPS_DAY,
        arguments = listOf(navArgument("date") { type = NavType.StringType }),
    ) {
        val viewModel: StepsDetailViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        StepsDetailScreen(state = state, onBack = onBack, onGrant = rememberGrantRequest())
    }
}

private fun NavGraphBuilder.heartRateRoutes(
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
) {
    composable(Routes.HEART_RATE) {
        val viewModel: HeartRateListViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val history by viewModel.importProgress.collectAsStateWithLifecycle()
        val loadOlder by viewModel.loadOlder.collectAsStateWithLifecycle()
        val requestHistory = rememberHistoryRequest(viewModel::onAccessResult)
        HeartRateListScreen(
            state = state,
            onBack = onBack,
            onOpenDay = onOpenDay,
            onRefresh = viewModel::refresh,
            onGrant = rememberGrantRequest(),
            historyProgress = history,
            loadOlder = loadOlder,
            onLoadOlder = {
                if (loadOlder == com.ruizurraca.healthmanager.core.model.LoadOlderState.NEEDS_ACCESS) {
                    requestHistory()
                } else {
                    viewModel.onLoadOlder()
                }
            },
        )
    }
    composable(
        route = Routes.HEART_RATE_DAY,
        arguments = listOf(navArgument("date") { type = NavType.StringType }),
    ) {
        val viewModel: HeartRateDayViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val heartRate by viewModel.heartRate.collectAsStateWithLifecycle()
        HeartRateDayScreen(state = state, onBack = onBack, onRefresh = viewModel::refresh, heartRate = heartRate)
    }
}

private fun NavGraphBuilder.sleepRoutes(
    onBack: () -> Unit,
    onOpenSession: (String) -> Unit,
) {
    composable(Routes.SLEEP) {
        val viewModel: SleepListViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val history by viewModel.importProgress.collectAsStateWithLifecycle()
        val loadOlder by viewModel.loadOlder.collectAsStateWithLifecycle()
        val requestHistory = rememberHistoryRequest(viewModel::onAccessResult)
        SleepListScreen(
            state = state,
            onBack = onBack,
            onOpenSession = onOpenSession,
            onRefresh = viewModel::refresh,
            onGrant = rememberGrantRequest(),
            historyProgress = history,
            loadOlder = loadOlder,
            onLoadOlder = {
                if (loadOlder == com.ruizurraca.healthmanager.core.model.LoadOlderState.NEEDS_ACCESS) {
                    requestHistory()
                } else {
                    viewModel.onLoadOlder()
                }
            },
        )
    }
    composable(
        route = Routes.SLEEP_DETAIL,
        arguments = listOf(navArgument("sessionId") { type = NavType.StringType }),
    ) {
        val viewModel: SleepDetailViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val heartRate by viewModel.heartRate.collectAsStateWithLifecycle()
        SleepDetailScreen(state = state, onBack = onBack, onRefresh = viewModel::refresh, heartRate = heartRate)
    }
}

private fun NavGraphBuilder.weightAndCaloriesRoutes(
    onBack: () -> Unit,
    onOpenWeightEntry: (String) -> Unit,
) {
    composable(Routes.WEIGHT) {
        val viewModel: WeightListViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val history by viewModel.importProgress.collectAsStateWithLifecycle()
        val loadOlder by viewModel.loadOlder.collectAsStateWithLifecycle()
        val requestHistory = rememberHistoryRequest(viewModel::onAccessResult)
        WeightListScreen(
            state = state,
            onBack = onBack,
            onOpenEntry = onOpenWeightEntry,
            onRefresh = viewModel::refresh,
            onGrant = rememberGrantRequest(),
            historyProgress = history,
            loadOlder = loadOlder,
            onLoadOlder = {
                if (loadOlder == com.ruizurraca.healthmanager.core.model.LoadOlderState.NEEDS_ACCESS) {
                    requestHistory()
                } else {
                    viewModel.onLoadOlder()
                }
            },
        )
    }
    composable(
        route = Routes.WEIGHT_DETAIL,
        arguments = listOf(navArgument("weightId") { type = NavType.StringType }),
    ) {
        val viewModel: WeightDetailViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        WeightDetailScreen(state = state, onBack = onBack)
    }
    composable(Routes.CALORIES) {
        val viewModel: CaloriesListViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val history by viewModel.importProgress.collectAsStateWithLifecycle()
        val loadOlder by viewModel.loadOlder.collectAsStateWithLifecycle()
        val requestHistory = rememberHistoryRequest(viewModel::onAccessResult)
        CaloriesListScreen(
            state = state,
            onBack = onBack,
            onRefresh = viewModel::refresh,
            onGrant = rememberGrantRequest(),
            historyProgress = history,
            loadOlder = loadOlder,
            onLoadOlder = {
                if (loadOlder == com.ruizurraca.healthmanager.core.model.LoadOlderState.NEEDS_ACCESS) {
                    requestHistory()
                } else {
                    viewModel.onLoadOlder()
                }
            },
        )
    }
}

private fun NavGraphBuilder.exerciseRoutes(
    onBack: () -> Unit,
    onOpenExercise: (String) -> Unit,
) {
    composable(Routes.EXERCISE) {
        val viewModel: ExerciseListViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val history by viewModel.importProgress.collectAsStateWithLifecycle()
        val loadOlder by viewModel.loadOlder.collectAsStateWithLifecycle()
        val requestHistory = rememberHistoryRequest(viewModel::onAccessResult)
        ExerciseListScreen(
            state = state,
            onBack = onBack,
            onOpenSession = onOpenExercise,
            onRefresh = viewModel::refresh,
            onGrant = rememberGrantRequest(),
            historyProgress = history,
            loadOlder = loadOlder,
            onLoadOlder = {
                if (loadOlder == com.ruizurraca.healthmanager.core.model.LoadOlderState.NEEDS_ACCESS) {
                    requestHistory()
                } else {
                    viewModel.onLoadOlder()
                }
            },
        )
    }
    composable(
        route = Routes.EXERCISE_DETAIL,
        arguments = listOf(navArgument("sessionId") { type = NavType.StringType }),
    ) {
        val viewModel: ExerciseDetailViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val heartRate by viewModel.heartRate.collectAsStateWithLifecycle()
        ExerciseDetailScreen(state = state, onBack = onBack, onRefresh = viewModel::refresh, heartRate = heartRate)
    }
}

/**
 * The history-only dialog asked for by "Load more" (ADR-032); the callback runs when it closes.
 */
@Composable
private fun rememberHistoryRequest(onResult: () -> Unit): () -> Unit {
    val permissions: PermissionViewModel = hiltViewModel()
    val contractProvider = remember { HealthPermissionContractProvider() }
    val launcher = rememberLauncherForActivityResult(contractProvider.contract()) { onResult() }
    return { launcher.launch(permissions.historyPermissions()) }
}

@Composable
private fun rememberGrantRequest(): () -> Unit {
    val permissions: PermissionViewModel = hiltViewModel()
    val contractProvider = remember { HealthPermissionContractProvider() }
    val launcher = rememberLauncherForActivityResult(contractProvider.contract()) { permissions.onResult() }
    return { launcher.launch(permissions.allPermissions()) }
}
