package com.ruizurraca.healthmanager.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.feature.calories.calories.CaloriesListRoute
import com.ruizurraca.healthmanager.feature.calories.calories.CaloriesListViewModel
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
    onAskAi: (source: String, scope: AiScope) -> Unit,
) {
    stepsRoutes(onBack, onOpenDay, onAskAi)
    heartRateRoutes(onBack, onOpenHeartRateDay, onAskAi)
    heartRateDayRoute(onBack, onAskAi)
    sleepRoutes(onBack, onOpenSession, onAskAi)
    sleepDetailRoute(onBack, onAskAi)
    weightRoutes(onBack, onOpenWeightEntry, onAskAi)
    caloriesRoute(onBack, onAskAi)
    exerciseRoutes(onBack, onOpenExercise, onAskAi)
    exerciseDetailRoute(onBack, onAskAi)
}

private fun NavGraphBuilder.stepsRoutes(
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onAskAi: (String, AiScope) -> Unit,
) {
    composable(Routes.STEPS) {
        // DESIGN §14.8: the card and the list share the Metric key; each row shares a Record key with its detail.
        val listScope = this
        Box(
            Modifier.hmSharedContainer(
                key = SharedContainerKey.Metric(HealthDataType.STEPS),
                visibility = listScope,
                shape = MaterialTheme.shapes.largeIncreased,
                spec = MaterialTheme.motionScheme.slowSpatialSpec(),
            ),
        ) {
            val viewModel: StepsListViewModel = hiltViewModel()
            StepsListRoute(
                viewModel = viewModel,
                onAskAi = { onAskAi(Routes.STEPS, AiScope.TypeTrend(HealthDataType.STEPS)) },
                onBack = onBack,
                onOpenDay = onOpenDay,
                onGrant = rememberGrantRequest(),
                onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
                rowModifier = { id ->
                    Modifier.hmSharedContainer(
                        key = SharedContainerKey.Record(HealthDataType.STEPS, id),
                        visibility = listScope,
                        shape = MaterialTheme.shapes.small,
                        spec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    )
                },
            )
        }
    }
    composable(
        route = Routes.STEPS_DAY,
        arguments = listOf(navArgument("date") { type = NavType.StringType }),
    ) { entry ->
        // DESIGN §14.8: the detail shares the Record key its row used; a source that is no longer
        // on screen falls back to the cross-fade, because the scope ignores a key with no match.
        val detailScope = this
        val detailId = entry.arguments?.getString("date").orEmpty()
        Box(
            Modifier.hmSharedContainer(
                key = SharedContainerKey.Record(HealthDataType.STEPS, detailId),
                visibility = detailScope,
                shape = MaterialTheme.shapes.largeIncreased,
                spec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            ),
        ) {
            val viewModel: StepsDetailViewModel = hiltViewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val progress by viewModel.progress.collectAsStateWithLifecycle()
            StepsDetailScreen(
                state = state,
                onAskAi = { Routes.parseDate(detailId)?.let { onAskAi(Routes.STEPS_DAY, AiScope.StepsDay(it)) } },
                onBack = onBack,
                progress = progress,
                onGrant = rememberGrantRequest(),
                onRetry = viewModel::refresh,
            )
        }
    }
}

private fun NavGraphBuilder.heartRateRoutes(
    onBack: () -> Unit,
    onOpenDay: (LocalDate) -> Unit,
    onAskAi: (String, AiScope) -> Unit,
) {
    composable(Routes.HEART_RATE) {
        // DESIGN §14.8: the card and the list share the Metric key; each row shares a Record key with its detail.
        val listScope = this
        Box(
            Modifier.hmSharedContainer(
                key = SharedContainerKey.Metric(HealthDataType.HEART_RATE),
                visibility = listScope,
                shape = MaterialTheme.shapes.largeIncreased,
                spec = MaterialTheme.motionScheme.slowSpatialSpec(),
            ),
        ) {
            val viewModel: HeartRateListViewModel = hiltViewModel()
            HeartRateListRoute(
                viewModel = viewModel,
                onAskAi = { onAskAi(Routes.HEART_RATE, AiScope.TypeTrend(HealthDataType.HEART_RATE)) },
                onBack = onBack,
                onOpenDay = onOpenDay,
                onGrant = rememberGrantRequest(),
                onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
                rowModifier = { id ->
                    Modifier.hmSharedContainer(
                        key = SharedContainerKey.Record(HealthDataType.HEART_RATE, id),
                        visibility = listScope,
                        shape = MaterialTheme.shapes.small,
                        spec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    )
                },
            )
        }
    }
}

private fun NavGraphBuilder.heartRateDayRoute(
    onBack: () -> Unit,
    onAskAi: (String, AiScope) -> Unit,
) {
    composable(
        route = Routes.HEART_RATE_DAY,
        arguments = listOf(navArgument("date") { type = NavType.StringType }),
    ) { entry ->
        // DESIGN §14.8: the detail shares the Record key its row used; a source that is no longer
        // on screen falls back to the cross-fade, because the scope ignores a key with no match.
        val detailScope = this
        val detailId = entry.arguments?.getString("date").orEmpty()
        Box(
            Modifier.hmSharedContainer(
                key = SharedContainerKey.Record(HealthDataType.HEART_RATE, detailId),
                visibility = detailScope,
                shape = MaterialTheme.shapes.largeIncreased,
                spec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            ),
        ) {
            val viewModel: HeartRateDayViewModel = hiltViewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val heartRate by viewModel.heartRate.collectAsStateWithLifecycle()
            val progress by viewModel.progress.collectAsStateWithLifecycle()
            HeartRateDayScreen(
                state = state,
                onAskAi = {
                    Routes
                        .parseDate(
                            detailId,
                        )?.let { onAskAi(Routes.HEART_RATE_DAY, AiScope.HeartRateDayScope(it)) }
                },
                onBack = onBack,
                progress = progress,
                onRefresh = viewModel::refresh,
                heartRate = heartRate,
                onGrant = rememberGrantRequest(),
                onRetry = viewModel::refresh,
            )
        }
    }
}

private fun NavGraphBuilder.sleepRoutes(
    onBack: () -> Unit,
    onOpenSession: (String) -> Unit,
    onAskAi: (String, AiScope) -> Unit,
) {
    composable(Routes.SLEEP) {
        // DESIGN §14.8: the card and the list share the Metric key; each row shares a Record key with its detail.
        val listScope = this
        Box(
            Modifier.hmSharedContainer(
                key = SharedContainerKey.Metric(HealthDataType.SLEEP),
                visibility = listScope,
                shape = MaterialTheme.shapes.largeIncreased,
                spec = MaterialTheme.motionScheme.slowSpatialSpec(),
            ),
        ) {
            val viewModel: SleepListViewModel = hiltViewModel()
            SleepListRoute(
                viewModel = viewModel,
                onAskAi = { onAskAi(Routes.SLEEP, AiScope.TypeTrend(HealthDataType.SLEEP)) },
                onBack = onBack,
                onOpenSession = onOpenSession,
                onGrant = rememberGrantRequest(),
                onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
                rowModifier = { id ->
                    Modifier.hmSharedContainer(
                        key = SharedContainerKey.Record(HealthDataType.SLEEP, id),
                        visibility = listScope,
                        shape = MaterialTheme.shapes.small,
                        spec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    )
                },
            )
        }
    }
}

private fun NavGraphBuilder.sleepDetailRoute(
    onBack: () -> Unit,
    onAskAi: (String, AiScope) -> Unit,
) {
    composable(
        route = Routes.SLEEP_DETAIL,
        arguments = listOf(navArgument("sessionId") { type = NavType.StringType }),
    ) { entry ->
        // DESIGN §14.8: the detail shares the Record key its row used; a source that is no longer
        // on screen falls back to the cross-fade, because the scope ignores a key with no match.
        val detailScope = this
        val detailId = entry.arguments?.getString("sessionId").orEmpty()
        Box(
            Modifier.hmSharedContainer(
                key = SharedContainerKey.Record(HealthDataType.SLEEP, detailId),
                visibility = detailScope,
                shape = MaterialTheme.shapes.largeIncreased,
                spec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            ),
        ) {
            val viewModel: SleepDetailViewModel = hiltViewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val heartRate by viewModel.heartRate.collectAsStateWithLifecycle()
            val progress by viewModel.progress.collectAsStateWithLifecycle()
            SleepDetailScreen(
                state = state,
                onAskAi = { onAskAi(Routes.SLEEP_DETAIL, AiScope.SleepNight(detailId)) },
                onBack = onBack,
                progress = progress,
                onRefresh = viewModel::refresh,
                heartRate = heartRate,
                onGrant = rememberGrantRequest(),
                onRetry = viewModel::refresh,
            )
        }
    }
}

private fun NavGraphBuilder.weightRoutes(
    onBack: () -> Unit,
    onOpenWeightEntry: (String) -> Unit,
    onAskAi: (String, AiScope) -> Unit,
) {
    composable(Routes.WEIGHT) {
        // DESIGN §14.8: the card and the list share the Metric key; each row shares a Record key with its detail.
        val listScope = this
        Box(
            Modifier.hmSharedContainer(
                key = SharedContainerKey.Metric(HealthDataType.WEIGHT),
                visibility = listScope,
                shape = MaterialTheme.shapes.largeIncreased,
                spec = MaterialTheme.motionScheme.slowSpatialSpec(),
            ),
        ) {
            val viewModel: WeightListViewModel = hiltViewModel()
            WeightListRoute(
                viewModel = viewModel,
                onAskAi = { onAskAi(Routes.WEIGHT, AiScope.TypeTrend(HealthDataType.WEIGHT)) },
                onBack = onBack,
                onOpenEntry = onOpenWeightEntry,
                onGrant = rememberGrantRequest(),
                onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
                rowModifier = { id ->
                    Modifier.hmSharedContainer(
                        key = SharedContainerKey.Record(HealthDataType.WEIGHT, id),
                        visibility = listScope,
                        shape = MaterialTheme.shapes.small,
                        spec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    )
                },
            )
        }
    }
    composable(
        route = Routes.WEIGHT_DETAIL,
        arguments = listOf(navArgument("weightId") { type = NavType.StringType }),
    ) { entry ->
        // DESIGN §14.8: the detail shares the Record key its row used; a source that is no longer
        // on screen falls back to the cross-fade, because the scope ignores a key with no match.
        val detailScope = this
        val detailId = entry.arguments?.getString("weightId").orEmpty()
        Box(
            Modifier.hmSharedContainer(
                key = SharedContainerKey.Record(HealthDataType.WEIGHT, detailId),
                visibility = detailScope,
                shape = MaterialTheme.shapes.largeIncreased,
                spec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            ),
        ) {
            val viewModel: WeightDetailViewModel = hiltViewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val progress by viewModel.progress.collectAsStateWithLifecycle()
            WeightDetailScreen(
                state = state,
                onAskAi = { onAskAi(Routes.WEIGHT_DETAIL, AiScope.WeightEntryScope(detailId)) },
                onBack = onBack,
                progress = progress,
                onGrant = rememberGrantRequest(),
                onRetry = viewModel::refresh,
            )
        }
    }
}

private fun NavGraphBuilder.caloriesRoute(
    onBack: () -> Unit,
    onAskAi: (String, AiScope) -> Unit,
) {
    composable(Routes.CALORIES) {
        // DESIGN §14.8: the card and the list share the Metric key; each row shares a Record key with its detail.
        val listScope = this
        Box(
            Modifier.hmSharedContainer(
                key = SharedContainerKey.Metric(HealthDataType.CALORIES),
                visibility = listScope,
                shape = MaterialTheme.shapes.largeIncreased,
                spec = MaterialTheme.motionScheme.slowSpatialSpec(),
            ),
        ) {
            val viewModel: CaloriesListViewModel = hiltViewModel()
            CaloriesListRoute(
                viewModel = viewModel,
                onAskAi = { onAskAi(Routes.CALORIES, AiScope.TypeTrend(HealthDataType.CALORIES)) },
                onBack = onBack,
                onGrant = rememberGrantRequest(),
                onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
            )
        }
    }
}

private fun NavGraphBuilder.exerciseRoutes(
    onBack: () -> Unit,
    onOpenExercise: (String) -> Unit,
    onAskAi: (String, AiScope) -> Unit,
) {
    composable(Routes.EXERCISE) {
        // DESIGN §14.8: the card and the list share the Metric key; each row shares a Record key with its detail.
        val listScope = this
        Box(
            Modifier.hmSharedContainer(
                key = SharedContainerKey.Metric(HealthDataType.EXERCISE),
                visibility = listScope,
                shape = MaterialTheme.shapes.largeIncreased,
                spec = MaterialTheme.motionScheme.slowSpatialSpec(),
            ),
        ) {
            val viewModel: ExerciseListViewModel = hiltViewModel()
            ExerciseListRoute(
                viewModel = viewModel,
                onAskAi = { onAskAi(Routes.EXERCISE, AiScope.TypeTrend(HealthDataType.EXERCISE)) },
                onBack = onBack,
                onOpenSession = onOpenExercise,
                onGrant = rememberGrantRequest(),
                onRequestHistory = rememberHistoryRequest(viewModel::onAccessResult),
                rowModifier = { id ->
                    Modifier.hmSharedContainer(
                        key = SharedContainerKey.Record(HealthDataType.EXERCISE, id),
                        visibility = listScope,
                        shape = MaterialTheme.shapes.small,
                        spec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                    )
                },
            )
        }
    }
}

private fun NavGraphBuilder.exerciseDetailRoute(
    onBack: () -> Unit,
    onAskAi: (String, AiScope) -> Unit,
) {
    composable(
        route = Routes.EXERCISE_DETAIL,
        arguments = listOf(navArgument("sessionId") { type = NavType.StringType }),
    ) { entry ->
        // DESIGN §14.8: the detail shares the Record key its row used; a source that is no longer
        // on screen falls back to the cross-fade, because the scope ignores a key with no match.
        val detailScope = this
        val detailId = entry.arguments?.getString("sessionId").orEmpty()
        Box(
            Modifier.hmSharedContainer(
                key = SharedContainerKey.Record(HealthDataType.EXERCISE, detailId),
                visibility = detailScope,
                shape = MaterialTheme.shapes.largeIncreased,
                spec = MaterialTheme.motionScheme.defaultSpatialSpec(),
            ),
        ) {
            val viewModel: ExerciseDetailViewModel = hiltViewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val heartRate by viewModel.heartRate.collectAsStateWithLifecycle()
            val progress by viewModel.progress.collectAsStateWithLifecycle()
            ExerciseDetailScreen(
                state = state,
                onAskAi = { onAskAi(Routes.EXERCISE_DETAIL, AiScope.ExerciseSessionScope(detailId)) },
                onBack = onBack,
                progress = progress,
                onRefresh = viewModel::refresh,
                heartRate = heartRate,
                onGrant = rememberGrantRequest(),
                onRetry = viewModel::refresh,
            )
        }
    }
}
