package com.ruizurraca.healthmanager.dashboard

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruizurraca.healthmanager.feature.calories.CaloriesCard
import com.ruizurraca.healthmanager.feature.dashboard.BannerAction
import com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen
import com.ruizurraca.healthmanager.feature.exercise.ExerciseCard
import com.ruizurraca.healthmanager.feature.heartrate.HeartRateCard
import com.ruizurraca.healthmanager.feature.sleep.SleepCard
import com.ruizurraca.healthmanager.feature.steps.StepsCard
import com.ruizurraca.healthmanager.feature.weight.WeightCard

/**
 * The stateful dashboard. `:app` owns the composition because no feature may know another: the
 * dashboard feature renders the frame and the slots, and this route fills them in DESIGN §5.1 order
 * — steps as the hero, then heart rate, weight, calories, sleep and exercise.
 */
@Composable
fun AppDashboardRoute(
    onOpenSettings: () -> Unit,
    onRequestPermissions: () -> Unit,
) {
    val header: com.ruizurraca.healthmanager.feature.dashboard.DashboardViewModel = hiltViewModel()
    val cards: DashboardCardsViewModel = hiltViewModel()
    val headerState by header.uiState.collectAsStateWithLifecycle()
    val cardsState by cards.state.collectAsStateWithLifecycle()
    val snackbar by header.snackbar.collectAsStateWithLifecycle()

    DashboardScreen(
        state = headerState,
        snackbarMessage = snackbar,
        onSnackbarShown = header::onSnackbarShown,
        onRefresh = header::onRefresh,
        onOpenSettings = onOpenSettings,
        onBannerAction = { action ->
            when (action) {
                BannerAction.RETRY -> header.onBannerAction(action)
                // Turning background reads on is a permission request, not a sync: the activity owns
                // the contract, so the route hands it over instead of calling Health Connect here.
                BannerAction.TURN_ON_BACKGROUND -> onRequestPermissions()
            }
        },
        hero = { StepsCard(cardsState.steps, onGrant = onRequestPermissions) },
        cards =
            listOf(
                { HeartRateCard(cardsState.heartRate, onGrant = onRequestPermissions) },
                { WeightCard(cardsState.weight, onGrant = onRequestPermissions) },
                { CaloriesCard(cardsState.calories, onGrant = onRequestPermissions) },
                { SleepCard(cardsState.sleep, onGrant = onRequestPermissions) },
                { ExerciseCard(cardsState.exercise, onGrant = onRequestPermissions) },
            ),
    )
}
