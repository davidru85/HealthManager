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
import com.ruizurraca.healthmanager.presentation.ui.AiAnalysisScreen
import com.ruizurraca.healthmanager.presentation.ui.DashboardScreen
import com.ruizurraca.healthmanager.presentation.ui.DetailScreen
import com.ruizurraca.healthmanager.presentation.ui.PermissionsScreen
import com.ruizurraca.healthmanager.presentation.viewmodel.AiAnalysisViewModel
import com.ruizurraca.healthmanager.presentation.viewmodel.DashboardViewModel
import com.ruizurraca.healthmanager.presentation.viewmodel.DetailViewModel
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
                            }
                        )
                    }

                    composable(
                        route = Screen.Analysis.route,
                        arguments = listOf(navArgument("category") { nullable = true })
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