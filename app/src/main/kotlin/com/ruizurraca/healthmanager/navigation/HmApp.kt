package com.ruizurraca.healthmanager.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ruizurraca.healthmanager.core.designsystem.HmMotion
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.domain.PrivacyPolicyLink
import com.ruizurraca.healthmanager.core.domain.navigation.StartDestination
import com.ruizurraca.healthmanager.core.model.ai.AiScope

/**
 * Pop only while the top entry is resumed. A back tap that arrives while the screen is already leaving
 * (a transition in flight) would otherwise pop two entries and skip the dashboard.
 */
private fun NavHostController.popIfResumed() {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) {
        popBackStack()
    }
}

/**
 * One navigation for every screen the dashboard or a list opens. `launchSingleTop` is what makes a
 * double tap open the screen once: without it, a second tap in the same frame pushed the same route
 * again and Back had to be pressed twice.
 */
internal fun NavHostController.openSingleTop(route: String) {
    navigate(route) { launchSingleTop = true }
}

/**
 * FIX-029: navigate only if [source] is still the screen on top. A screen leaving on Back stays drawn
 * above the dashboard, and keeps receiving touches, until its transition ends; without this a tap meant
 * for a dashboard card opened the detail of the invisible row under the finger. The check is on the
 * current route and not on `RESUMED`, so the dashboard can navigate while it is still animating in.
 */
internal fun NavHostController.openFrom(
    source: String,
    route: String,
) {
    if (currentBackStackEntry?.destination?.route == source) openSingleTop(route)
}

@Composable
fun HmApp(
    navController: NavHostController = rememberNavController(),
    start: StartDestination,
    privacyLink: PrivacyPolicyLink,
) {
    HmTheme {
        val transitions = hmNavTransitions()
        // A background behind the host, so a fade never shows the window through the two screens.
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            // DESIGN §14.8: the container transforms need one shared scope above the whole graph.
            androidx.compose.animation.SharedTransitionLayout {
                androidx.compose.runtime.CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    HmGraph(
                        navController = navController,
                        start = start,
                        privacyLink = privacyLink,
                        transitions = transitions,
                    )
                }
            }
        }
    }
}

/** DESIGN §14.8: the shared axis points the way the text does; the offset is signed for the layout. */
@Composable
private fun hmNavTransitions(): HmNavTransitions {
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1 else 1
    val offsetPx = with(LocalDensity.current) { HmMotion.AXIS_OFFSET.roundToPx() } * direction
    return HmNavTransitions(MaterialTheme.motionScheme, offsetPx)
}

/** The graph and its four transitions: one table for every pair, no `composable` sets its own. */
@Composable
private fun HmGraph(
    navController: NavHostController,
    start: StartDestination,
    privacyLink: PrivacyPolicyLink,
    transitions: HmNavTransitions,
) {
    NavHost(
        navController = navController,
        startDestination = if (start == StartDestination.DASHBOARD) Routes.DASHBOARD else Routes.ONBOARDING,
        enterTransition = { transitions.enter(pattern()) },
        exitTransition = { transitions.exit(pattern()) },
        popEnterTransition = { transitions.popEnter(pattern()) },
        popExitTransition = { transitions.popExit(pattern()) },
        // DESIGN §14.8: while the back gesture runs the library uses the predictive pair, not
        // popEnter/popExit, and its own defaults are a fade plus a scale to 0.7.
        predictivePopEnterTransition = { _ -> transitions.popEnter(pattern()) },
        predictivePopExitTransition = { _ -> transitions.popExit(pattern()) },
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
        val askAi = { source: String, scope: AiScope -> navController.openFrom(source, Routes.insights(scope)) }
        composable(Routes.DASHBOARD) {
            // DESIGN §14.8: the dashboard's own scope is the source of every container transform.
            val dashboardScope = this
            com.ruizurraca.healthmanager.dashboard.AppDashboardRoute(
                onOpenSettings = { navController.openFrom(Routes.DASHBOARD, Routes.SETTINGS) },
                onOpenSteps = { navController.openFrom(Routes.DASHBOARD, Routes.STEPS) },
                onOpenSleep = { navController.openFrom(Routes.DASHBOARD, Routes.SLEEP) },
                onOpenWeight = { navController.openFrom(Routes.DASHBOARD, Routes.WEIGHT) },
                onOpenCalories = { navController.openFrom(Routes.DASHBOARD, Routes.CALORIES) },
                onOpenExercise = { navController.openFrom(Routes.DASHBOARD, Routes.EXERCISE) },
                onOpenHeartRate = { navController.openFrom(Routes.DASHBOARD, Routes.HEART_RATE) },
                visibility = dashboardScope,
                onAskAi = { askAi(Routes.DASHBOARD, AiScope.Dashboard) },
            )
        }
        metricRoutes(
            onBack = navController::popIfResumed,
            onOpenSession = { navController.openFrom(Routes.SLEEP, Routes.sleepDetail(it)) },
            onOpenDay = { navController.openFrom(Routes.STEPS, Routes.stepsDay(it)) },
            onOpenExercise = { navController.openFrom(Routes.EXERCISE, Routes.exerciseDetail(it)) },
            onOpenHeartRateDay = { navController.openFrom(Routes.HEART_RATE, Routes.heartRateDay(it)) },
            onOpenWeightEntry = { navController.openFrom(Routes.WEIGHT, Routes.weightDetail(it)) },
            onAskAi = askAi,
        )
        insightsRoute(onBack = navController::popIfResumed)
        settingsRoute(navController, privacyLink)
    }
}

private fun NavGraphBuilder.settingsRoute(
    navController: NavHostController,
    privacyLink: PrivacyPolicyLink,
) {
    composable(Routes.SETTINGS) {
        com.ruizurraca.healthmanager.settings.AppSettingsRoute(
            privacyLink = privacyLink,
            // DESIGN §6.2: the round back button returns to the dashboard.
            onBack = navController::popIfResumed,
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

/**
 * The route pair of one transition, from the destination being left to the one being entered. Reading
 * the routes rather than a per-`composable` parameter is what lets §14.8 stay one table.
 */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.pattern(): NavPattern =
    navPattern(initialState.destination.route, targetState.destination.route)
