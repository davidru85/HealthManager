package com.ruizurraca.healthmanager.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.PrivacyPolicyLink
import com.ruizurraca.healthmanager.core.domain.navigation.StartDestination

/**
 * One navigation for every screen the dashboard or a list opens. `launchSingleTop` is what makes a
 * double tap open the screen once: without it, a second tap in the same frame pushed the same route
 * again and Back had to be pressed twice.
 */
internal fun NavHostController.openSingleTop(route: String) {
    navigate(route) { launchSingleTop = true }
}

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
                    onOpenSettings = { navController.openSingleTop(Routes.SETTINGS) },
                    onOpenSteps = { navController.openSingleTop(Routes.STEPS) },
                    onOpenSleep = { navController.openSingleTop(Routes.SLEEP) },
                    onOpenWeight = { navController.openSingleTop(Routes.WEIGHT) },
                    onOpenCalories = { navController.openSingleTop(Routes.CALORIES) },
                    onOpenExercise = { navController.openSingleTop(Routes.EXERCISE) },
                    onOpenHeartRate = { navController.openSingleTop(Routes.HEART_RATE) },
                )
            }
            metricRoutes(
                onBack = {
                    if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
                        navController.popBackStack()
                    }
                },
                onOpenSession = { navController.openSingleTop(Routes.sleepDetail(it)) },
                onOpenDay = { navController.openSingleTop(Routes.stepsDay(it)) },
                onOpenExercise = { navController.openSingleTop(Routes.exerciseDetail(it)) },
                onOpenHeartRateDay = { navController.openSingleTop(Routes.heartRateDay(it)) },
                onOpenWeightEntry = { navController.openSingleTop(Routes.weightDetail(it)) },
            )
            composable(Routes.SETTINGS) {
                com.ruizurraca.healthmanager.settings.AppSettingsRoute(
                    privacyLink = privacyLink,
                    // DESIGN §6.2: the round back button returns to the dashboard.
                    onBack = {
                        if (navController.currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
                            navController.popBackStack()
                        }
                    },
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
