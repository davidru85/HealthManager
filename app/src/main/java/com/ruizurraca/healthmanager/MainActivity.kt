package com.ruizurraca.healthmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ruizurraca.healthmanager.data.health.HealthConnectDataSource
import com.ruizurraca.healthmanager.presentation.navigation.Screen
import com.ruizurraca.healthmanager.presentation.ui.ActivityDetailScreen
import com.ruizurraca.healthmanager.presentation.ui.AiAnalysisScreen
import com.ruizurraca.healthmanager.presentation.ui.DashboardScreen
import com.ruizurraca.healthmanager.presentation.ui.DetailScreen
import com.ruizurraca.healthmanager.presentation.ui.HeartRateDayScreen
import com.ruizurraca.healthmanager.presentation.ui.PermissionsScreen
import com.ruizurraca.healthmanager.presentation.ui.SleepDayScreen
import com.ruizurraca.healthmanager.presentation.ui.StepDayScreen
import com.ruizurraca.healthmanager.presentation.viewmodel.ActivityDetailViewModel
import com.ruizurraca.healthmanager.presentation.viewmodel.AiAnalysisViewModel
import com.ruizurraca.healthmanager.presentation.viewmodel.DashboardViewModel
import com.ruizurraca.healthmanager.presentation.viewmodel.DetailViewModel
import com.ruizurraca.healthmanager.presentation.viewmodel.HeartRateDayViewModel
import com.ruizurraca.healthmanager.presentation.viewmodel.SleepDayViewModel
import com.ruizurraca.healthmanager.presentation.viewmodel.StepDayViewModel
import com.ruizurraca.healthmanager.ui.theme.HealthManagerTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var healthConnectDataSource: HealthConnectDataSource

    private val dashboardViewModel: DashboardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HealthManagerTheme {
                val navController = rememberNavController()
                val hasPermissions by dashboardViewModel.hasPermissions.collectAsState()

                // Decide startDestination reactively based on permissions check
                val startDestination = if (hasPermissions) Screen.Dashboard.route else Screen.Permissions.route

                NavHost(
                    navController = navController,
                    startDestination = startDestination
                ) {
                    composable(Screen.Permissions.route) {
                        PermissionsScreen(
                            healthConnectDataSource = healthConnectDataSource,
                            onPermissionsGranted = {
                                dashboardViewModel.checkPermissions()
                                navController.navigate(Screen.Dashboard.route) {
                                    popUpTo(Screen.Permissions.route) { inclusive = true }
                                }
                            }
                        )
                    }
                    
                    composable(Screen.Dashboard.route) {
                        DashboardScreen(
                            viewModel = dashboardViewModel,
                            onNavigateToDetail = { category ->
                                navController.navigate(Screen.Detail.createRoute(category))
                            },
                            onNavigateToAnalysis = {
                                navController.navigate(Screen.Analysis.createRoute())
                            }
                        )
                    }

                    composable(
                        route = Screen.Detail.route,
                        arguments = listOf(navArgument("category") { defaultValue = "" })
                    ) {
                        val detailViewModel = hiltViewModel<DetailViewModel>()
                        DetailScreen(
                            viewModel = detailViewModel,
                            onBack = { navController.popBackStack() },
                            onNavigateToAnalysis = { category ->
                                navController.navigate(Screen.Analysis.createRoute(category))
                            },
                            onNavigateToStepDay = { epochDay ->
                                navController.navigate(Screen.StepDay.createRoute(epochDay))
                            },
                            onNavigateToSleepDay = { sessionId ->
                                navController.navigate(Screen.SleepDay.createRoute(sessionId))
                            },
                            onNavigateToHeartRateDay = { epochDay ->
                                navController.navigate(Screen.HeartRateDay.createRoute(epochDay))
                            },
                            onNavigateToActivityDetail = { activityId ->
                                navController.navigate(Screen.ActivityDetail.createRoute(activityId))
                            }
                        )
                    }

                    composable(
                        route = Screen.StepDay.route,
                        arguments = listOf(navArgument("epochDay") { defaultValue = "" })
                    ) {
                        val stepDayViewModel = hiltViewModel<StepDayViewModel>()
                        StepDayScreen(
                            viewModel = stepDayViewModel,
                            onBack = { navController.popBackStack() },
                            onConsultAi = { date ->
                                navController.navigate(
                                    Screen.Analysis.createRoute(category = "steps", date = date)
                                )
                            }
                        )
                    }

                    composable(
                        route = Screen.SleepDay.route,
                        arguments = listOf(navArgument("sessionId") { defaultValue = "" })
                    ) {
                        val sleepDayViewModel = hiltViewModel<SleepDayViewModel>()
                        SleepDayScreen(
                            viewModel = sleepDayViewModel,
                            onBack = { navController.popBackStack() },
                            onConsultAi = { sessionId ->
                                navController.navigate(
                                    Screen.Analysis.createRoute(category = "sleep", sessionId = sessionId)
                                )
                            }
                        )
                    }

                    composable(
                        route = Screen.HeartRateDay.route,
                        arguments = listOf(navArgument("epochDay") { defaultValue = "" })
                    ) {
                        val heartRateDayViewModel = hiltViewModel<HeartRateDayViewModel>()
                        HeartRateDayScreen(
                            viewModel = heartRateDayViewModel,
                            onBack = { navController.popBackStack() },
                            onConsultAi = { date ->
                                navController.navigate(
                                    Screen.Analysis.createRoute(category = "heart_rate", date = date)
                                )
                            }
                        )
                    }

                    composable(
                        route = Screen.ActivityDetail.route,
                        arguments = listOf(navArgument("activityId") { defaultValue = "" })
                    ) {
                        val activityDetailViewModel = hiltViewModel<ActivityDetailViewModel>()
                        val activityId = it.arguments?.getString("activityId").orEmpty()
                        ActivityDetailScreen(
                            viewModel = activityDetailViewModel,
                            onBack = { navController.popBackStack() },
                            onConsultAi = {
                                navController.navigate(
                                    Screen.Analysis.createRoute(category = "activity", activityId = activityId)
                                )
                            }
                        )
                    }

                    composable(
                        route = Screen.Analysis.route,
                        arguments = listOf(
                            navArgument("category") { nullable = true },
                            navArgument("activityId") { nullable = true },
                            navArgument("date") { nullable = true },
                            navArgument("sessionId") { nullable = true }
                        )
                    ) {
                        val analysisViewModel = hiltViewModel<AiAnalysisViewModel>()
                        AiAnalysisScreen(
                            viewModel = analysisViewModel,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}