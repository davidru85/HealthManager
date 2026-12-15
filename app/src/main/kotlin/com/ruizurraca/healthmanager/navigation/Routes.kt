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
    start: StartDestination = StartDestination.ONBOARDING,
) {
    HmTheme {
        NavHost(
            navController = navController,
            startDestination = if (start == StartDestination.DASHBOARD) Routes.DASHBOARD else Routes.ONBOARDING,
        ) {
            composable(Routes.ONBOARDING) {
                com.ruizurraca.healthmanager.feature.onboarding.OnboardingScreen(
                    title = stringResource(R.string.onboarding_title),
                    body = stringResource(R.string.onboarding_body),
                )
            }
            composable(Routes.DASHBOARD) {
                com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen(
                    freshness = stringResource(R.string.dashboard_never_synced),
                )
            }
            composable(Routes.SETTINGS) {
                // Settings is P9; the destination exists so the top-bar action has somewhere to go
                // and the graph is complete. It renders the same honest "not synced" line and no fake
                // switches, which will be replaced when P9 lands.
                com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen(
                    freshness = stringResource(R.string.dashboard_never_synced),
                )
            }
        }
    }
}
