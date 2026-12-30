package com.ruizurraca.healthmanager.dashboard

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissionContractProvider
import com.ruizurraca.healthmanager.feature.calories.CaloriesCard
import com.ruizurraca.healthmanager.feature.calories.CaloriesCardViewModel
import com.ruizurraca.healthmanager.feature.dashboard.BannerAction
import com.ruizurraca.healthmanager.feature.dashboard.DashboardScreen
import com.ruizurraca.healthmanager.feature.dashboard.PermissionViewModel
import com.ruizurraca.healthmanager.feature.exercise.ExerciseCard
import com.ruizurraca.healthmanager.feature.exercise.ExerciseCardViewModel
import com.ruizurraca.healthmanager.feature.heartrate.HeartRateCard
import com.ruizurraca.healthmanager.feature.heartrate.HeartRateCardViewModel
import com.ruizurraca.healthmanager.feature.sleep.SleepCard
import com.ruizurraca.healthmanager.feature.sleep.SleepCardViewModel
import com.ruizurraca.healthmanager.feature.steps.StepsCard
import com.ruizurraca.healthmanager.feature.steps.StepsCardViewModel
import com.ruizurraca.healthmanager.feature.weight.WeightCard
import com.ruizurraca.healthmanager.feature.weight.WeightCardViewModel
import com.ruizurraca.healthmanager.startup.ReportFullyDrawnEffect

/**
 * The stateful dashboard. `:app` owns the composition because no feature may know another: the
 * dashboard feature renders the frame and the slots, and this route fills them in DESIGN §5.1 and
 * §14.7 order — steps as the hero, then heart rate, sleep, weight, calories and exercise.
 *
 * The permission request lives here, not in the activity: the launcher must be registered while the
 * dashboard composes, and the activity used to pass an empty lambda for it, which made every grant
 * button and the "turn on" banner do nothing.
 */
@Composable
fun AppDashboardRoute(
    onOpenSettings: () -> Unit,
    onOpenSteps: () -> Unit = {},
    onOpenSleep: () -> Unit = {},
    onOpenWeight: () -> Unit = {},
    onOpenCalories: () -> Unit = {},
    onOpenExercise: () -> Unit = {},
    onOpenHeartRate: () -> Unit = {},
) {
    val header: com.ruizurraca.healthmanager.feature.dashboard.DashboardViewModel = hiltViewModel()
    // One ViewModel per card, each owned by its type module (ADR-034). `:app` only fills the slots.
    val steps: StepsCardViewModel = hiltViewModel()
    val heartRate: HeartRateCardViewModel = hiltViewModel()
    val weight: WeightCardViewModel = hiltViewModel()
    val calories: CaloriesCardViewModel = hiltViewModel()
    val sleep: SleepCardViewModel = hiltViewModel()
    val exercise: ExerciseCardViewModel = hiltViewModel()
    val permissions: PermissionViewModel = hiltViewModel()
    val headerState by header.uiState.collectAsStateWithLifecycle()
    val stepsState by steps.state.collectAsStateWithLifecycle()
    val heartRateState by heartRate.state.collectAsStateWithLifecycle()
    val weightState by weight.state.collectAsStateWithLifecycle()
    val caloriesState by calories.state.collectAsStateWithLifecycle()
    val sleepState by sleep.state.collectAsStateWithLifecycle()
    val exerciseState by exercise.state.collectAsStateWithLifecycle()
    val snackbar by header.snackbar.collectAsStateWithLifecycle()

    val contractProvider = remember { HealthPermissionContractProvider() }
    val launcher =
        rememberLauncherForActivityResult(contractProvider.contract()) {
            // Whatever the dialog answered, the cached snapshot and the cards are refreshed; the
            // repository is the authority on what is actually held.
            permissions.onResult()
        }
    val requestPermissions: () -> Unit = { launcher.launch(permissions.allPermissions()) }

    // P10-01: the startup budget is measured from process start to the first frame that actually
    // shows cached rows. Android has no other signal for "the screen is really drawn", so the
    // cards' own cached-content state drives reportFullyDrawn once.
    val view = LocalView.current
    val hasCachedContent =
        steps.hasCachedContent ||
            heartRate.hasCachedContent ||
            weight.hasCachedContent ||
            calories.hasCachedContent ||
            sleep.hasCachedContent ||
            exercise.hasCachedContent
    ReportFullyDrawnEffect(hasCachedContent = hasCachedContent) {
        (view.context as? android.app.Activity)?.reportFullyDrawn()
    }

    DashboardScreen(
        state = headerState,
        snackbarMessage = snackbar,
        onSnackbarShown = header::onSnackbarShown,
        onRefresh = header::onRefresh,
        onOpenSettings = onOpenSettings,
        onBannerAction = { action ->
            when (action) {
                BannerAction.RETRY -> header.onBannerAction(action)
                // Turning background reads on is a permission request, not a sync.
                BannerAction.TURN_ON_BACKGROUND -> launcher.launch(permissions.backgroundPermissions())
            }
        },
        hero = { StepsCard(stepsState, onGrant = requestPermissions, onOpen = onOpenSteps) },
        // DESIGN §5.1 and §14.7: heart rate, sleep, weight, calories, exercise. The previous order had
        // sleep after calories, which §5.1 never said; P18-06 returns it to the design.
        cards =
            listOf(
                { HeartRateCard(heartRateState, onGrant = requestPermissions, onOpen = onOpenHeartRate) },
                { SleepCard(sleepState, onGrant = requestPermissions, onOpen = onOpenSleep) },
                { WeightCard(weightState, onGrant = requestPermissions, onOpen = onOpenWeight) },
                { CaloriesCard(caloriesState, onGrant = requestPermissions, onOpen = onOpenCalories) },
                { ExerciseCard(exerciseState, onGrant = requestPermissions, onOpen = onOpenExercise) },
            ),
    )
}
