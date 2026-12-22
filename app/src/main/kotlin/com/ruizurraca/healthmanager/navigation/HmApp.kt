package com.ruizurraca.healthmanager.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ruizurraca.healthmanager.R
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.PrivacyPolicyLink
import com.ruizurraca.healthmanager.core.domain.navigation.StartDestination
import com.ruizurraca.healthmanager.core.domain.navigation.StartDestinationPolicy

@Composable
fun HmApp(
    navController: NavHostController = rememberNavController(),
    start: StartDestination,
    privacyLink: PrivacyPolicyLink,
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
                    privacyLink = privacyLink,
                )
            }
            composable(Routes.DASHBOARD) {
                com.ruizurraca.healthmanager.dashboard.AppDashboardRoute(
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenSteps = { navController.navigate(Routes.STEPS) },
                    onOpenSleep = { navController.navigate(Routes.SLEEP) },
                    onOpenWeight = { navController.navigate(Routes.WEIGHT) },
                    onOpenCalories = { navController.navigate(Routes.CALORIES) },
                    onOpenExercise = { navController.navigate(Routes.EXERCISE) },
                    onOpenHeartRate = { navController.navigate(Routes.HEART_RATE) },
                )
            }
            metricRoutes(
                onBack = {
                    if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
                        navController.popBackStack()
                    }
                },
                onOpenSession = { navController.navigate(Routes.sleepDetail(it)) },
                onOpenDay = { navController.navigate(Routes.stepsDay(it)) },
                onOpenExercise = { navController.navigate(Routes.exerciseDetail(it)) },
                onOpenHeartRateDay = { navController.navigate(Routes.heartRateDay(it)) },
                onOpenWeightEntry = { navController.navigate(Routes.weightDetail(it)) },
            )
            composable(Routes.SETTINGS) {
                com.ruizurraca.healthmanager.settings.AppSettingsRoute(
                    privacyLink = privacyLink,
                    // A wipe returns to onboarding and clears the whole back stack: the deleted
                    // dashboard must not be reachable with Back.
                    onWiped = {
                        navController.navigate(Routes.ONBOARDING) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                )
            }
        }
    }
}
