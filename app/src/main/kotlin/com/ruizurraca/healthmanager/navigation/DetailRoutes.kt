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
import com.ruizurraca.healthmanager.feature.calories.calories.CaloriesListRoute
import com.ruizurraca.healthmanager.feature.calories.calories.CaloriesListViewModel
import com.ruizurraca.healthmanager.feature.dashboard.PermissionViewModel
import com.ruizurraca.healthmanager.feature.exercise.exercise.ExerciseDetailScreen
import com.ruizurraca.healthmanager.feature.exercise.exercise.ExerciseDetailViewModel
import com.ruizurraca.healthmanager.feature.exercise.exercise.ExerciseListRoute
import com.ruizurraca.healthmanager.feature.exercise.exercise.ExerciseListViewModel
import com.ruizurraca.healthmanager.feature.heartrate.heartrate.HeartRateDayScreen
import com.ruizurraca.healthmanager.feature.heartrate.heartrate.HeartRateDayViewModel
import com.ruizurraca.healthmanager.feature.heartrate.heartrate.HeartRateListRoute
import com.ruizurraca.healthmanager.feature.heartrate.heartrate.HeartRateListViewModel
import com.ruizurraca.healthmanager.feature.sleep.sleep.SleepDetailScreen
import com.ruizurraca.healthmanager.feature.sleep.sleep.SleepDetailViewModel
import com.ruizurraca.healthmanager.feature.sleep.sleep.SleepListRoute
import com.ruizurraca.healthmanager.feature.sleep.sleep.SleepListViewModel
import com.ruizurraca.healthmanager.feature.steps.steps.StepsDetailScreen
import com.ruizurraca.healthmanager.feature.steps.steps.StepsDetailViewModel
import com.ruizurraca.healthmanager.feature.steps.steps.StepsListRoute
import com.ruizurraca.healthmanager.feature.steps.steps.StepsListViewModel
import com.ruizurraca.healthmanager.feature.weight.weight.WeightDetailScreen
import com.ruizurraca.healthmanager.feature.weight.weight.WeightDetailViewModel
import com.ruizurraca.healthmanager.feature.weight.weight.WeightListRoute
import com.ruizurraca.healthmanager.feature.weight.weight.WeightListViewModel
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
        StepsListRoute(
            viewModel = viewModel,
            onBack = onBack,
            onOpenDay = onOpenDay,
            onGrant = rememberGrantRequest(),
            onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
        )
    }
    composable(
        route = Routes.STEPS_DAY,
        arguments = listOf(navArgument("date") { type = NavType.StringType }),
    ) {
        val viewModel: StepsDetailViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val progress by viewModel.progress.collectAsStateWithLifecycle()
        StepsDetailScreen(
            state = state,
            onBack = onBack,
            progress = progress,
            onGrant = rememberGrantRequest(),
            onRetry = viewModel::refresh,
        )
    }
}

private fun NavGraphBuilder.heartRateRoutes(
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
) {
    composable(Routes.HEART_RATE) {
        val viewModel: HeartRateListViewModel = hiltViewModel()
        HeartRateListRoute(
            viewModel = viewModel,
            onBack = onBack,
            onOpenDay = onOpenDay,
            onGrant = rememberGrantRequest(),
            onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
        )
    }
    composable(
        route = Routes.HEART_RATE_DAY,
        arguments = listOf(navArgument("date") { type = NavType.StringType }),
    ) {
        val viewModel: HeartRateDayViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val heartRate by viewModel.heartRate.collectAsStateWithLifecycle()
        val progress by viewModel.progress.collectAsStateWithLifecycle()
        HeartRateDayScreen(
            state = state,
            onBack = onBack,
            progress = progress,
            onRefresh = viewModel::refresh,
            heartRate = heartRate,
            onGrant = rememberGrantRequest(),
            onRetry = viewModel::refresh,
        )
    }
}

private fun NavGraphBuilder.sleepRoutes(
    onBack: () -> Unit,
    onOpenSession: (String) -> Unit,
) {
    composable(Routes.SLEEP) {
        val viewModel: SleepListViewModel = hiltViewModel()
        SleepListRoute(
            viewModel = viewModel,
            onBack = onBack,
            onOpenSession = onOpenSession,
            onGrant = rememberGrantRequest(),
            onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
        )
    }
    composable(
        route = Routes.SLEEP_DETAIL,
        arguments = listOf(navArgument("sessionId") { type = NavType.StringType }),
    ) {
        val viewModel: SleepDetailViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val heartRate by viewModel.heartRate.collectAsStateWithLifecycle()
        val progress by viewModel.progress.collectAsStateWithLifecycle()
        SleepDetailScreen(
            state = state,
            onBack = onBack,
            progress = progress,
            onRefresh = viewModel::refresh,
            heartRate = heartRate,
            onGrant = rememberGrantRequest(),
            onRetry = viewModel::refresh,
        )
    }
}

private fun NavGraphBuilder.weightAndCaloriesRoutes(
    onBack: () -> Unit,
    onOpenWeightEntry: (String) -> Unit,
) {
    composable(Routes.WEIGHT) {
        val viewModel: WeightListViewModel = hiltViewModel()
        WeightListRoute(
            viewModel = viewModel,
            onBack = onBack,
            onOpenEntry = onOpenWeightEntry,
            onGrant = rememberGrantRequest(),
            onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
        )
    }
    composable(
        route = Routes.WEIGHT_DETAIL,
        arguments = listOf(navArgument("weightId") { type = NavType.StringType }),
    ) {
        val viewModel: WeightDetailViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val progress by viewModel.progress.collectAsStateWithLifecycle()
        WeightDetailScreen(
            state = state,
            onBack = onBack,
            progress = progress,
            onGrant = rememberGrantRequest(),
            onRetry = viewModel::refresh,
        )
    }
    composable(Routes.CALORIES) {
        val viewModel: CaloriesListViewModel = hiltViewModel()
        CaloriesListRoute(
            viewModel = viewModel,
            onBack = onBack,
            onGrant = rememberGrantRequest(),
            onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
        )
    }
}

private fun NavGraphBuilder.exerciseRoutes(
    onBack: () -> Unit,
    onOpenExercise: (String) -> Unit,
) {
    composable(Routes.EXERCISE) {
        val viewModel: ExerciseListViewModel = hiltViewModel()
        ExerciseListRoute(
            viewModel = viewModel,
            onBack = onBack,
            onOpenSession = onOpenExercise,
            onGrant = rememberGrantRequest(),
            onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
        )
    }
    composable(
        route = Routes.EXERCISE_DETAIL,
        arguments = listOf(navArgument("sessionId") { type = NavType.StringType }),
    ) {
        val viewModel: ExerciseDetailViewModel = hiltViewModel()
        val state by viewModel.state.collectAsStateWithLifecycle()
        val heartRate by viewModel.heartRate.collectAsStateWithLifecycle()
        val progress by viewModel.progress.collectAsStateWithLifecycle()
        ExerciseDetailScreen(
            state = state,
            onBack = onBack,
            progress = progress,
            onRefresh = viewModel::refresh,
            heartRate = heartRate,
            onGrant = rememberGrantRequest(),
            onRetry = viewModel::refresh,
        )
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
