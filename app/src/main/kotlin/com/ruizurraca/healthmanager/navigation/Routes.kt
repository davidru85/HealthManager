package com.ruizurraca.healthmanager.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.navigation.StartDestination
import com.ruizurraca.healthmanager.core.domain.navigation.StartDestinationPolicy

/** The routes the MVP has. Detail screens are post-MVP and deliberately absent. */
object Routes {
    const val ONBOARDING = "onboarding"
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
}

@Composable
@Suppress("FunctionNaming")
fun HmApp(
    navController: NavHostController = rememberNavController(),
    start: StartDestination,
) {
    HmTheme {
        NavHost(
            navController = navController,
            startDestination = if (start == StartDestination.DASHBOARD) Routes.DASHBOARD else Routes.ONBOARDING,
        ) {
            composable(Routes.ONBOARDING) {
                OnboardingRoute(
                    onFinished = {
                        // popUpTo: otherwise Back returns to the onboarding the user just finished.
                        navController.navigate(Routes.DASHBOARD) {
                            popUpTo(Routes.ONBOARDING) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    requestPermissions = { },
                )
            }
            composable(Routes.DASHBOARD) {
                // The stateful dashboard route is P8-09; here the frame is composed with the header's
                // initial state and empty slots so the graph is complete without inventing cards.
                com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen(
                    state = com.ruizurraca.healthmanager.feature.dashboard.DashboardUiState.initial,
                    onRefresh = { },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onBannerAction = { },
                    hero = { },
                    cards = emptyList(),
                )
            }
            composable(Routes.SETTINGS) {
                // Settings is P9; the destination exists so the top-bar action has somewhere to go
                // and the graph is complete. It renders the same honest "not synced" line and no fake
                // switches, which will be replaced when P9 lands.
                com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen(
                    state = com.ruizurraca.healthmanager.feature.dashboard.DashboardUiState.initial,
                    onRefresh = { },
                    onOpenSettings = { },
                    onBannerAction = { },
                    hero = { },
                    cards = emptyList(),
                )
            }
        }
    }
}
