package com.ruizurraca.healthmanager.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityScreen
import com.ruizurraca.healthmanager.feature.onboarding.BackgroundDecision
import com.ruizurraca.healthmanager.feature.onboarding.BackgroundStepScreen
import com.ruizurraca.healthmanager.feature.onboarding.BackgroundStepUiState
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingEvent
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingStep
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingViewModel
import com.ruizurraca.healthmanager.feature.onboarding.PermissionScreen
import com.ruizurraca.healthmanager.feature.onboarding.RationaleScreen

/**
 * The onboarding flow. It renders whatever step the ViewModel resolved — which is what makes the
 * upgrade path work: a user with everything granted lands on the rationale, not on the permission
 * screens.
 *
 * The system dialogs belong to the Activity and arrive as [requestPermissions]; the ViewModel never
 * touches Android.
 */
@Composable
@Suppress("FunctionNaming")
fun OnboardingRoute(
    onFinished: () -> Unit,
    requestPermissions: () -> Unit,
    permissionState: com.ruizurraca.healthmanager.core.model.PermissionState? = null,
) {
    val viewModel: OnboardingViewModel = hiltViewModel()
    val step by viewModel.step.collectAsStateWithLifecycle()
    val availability by viewModel.availability.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.initialize() }

    when (step) {
        OnboardingStep.RATIONALE ->
            RationaleScreen(
                onContinue = { viewModel.goTo(OnboardingStep.AVAILABILITY) },
                onOpenPrivacyPolicy = { onFinished() },
            )

        OnboardingStep.AVAILABILITY ->
            AvailabilityScreen(
                state = availability,
                onContinue = { viewModel.goTo(OnboardingStep.PERMISSIONS) },
                onOpenHealthConnect = { onFinished() },
            )

        OnboardingStep.PERMISSIONS ->
            PermissionScreen(
                state = permissions,
                onRequest = {
                    viewModel.on(OnboardingEvent.PermissionRequestStarted)
                    requestPermissions()
                },
                onContinue = { viewModel.goTo(OnboardingStep.BACKGROUND) },
                onOpenSettings = { onFinished() },
            )

        OnboardingStep.BACKGROUND ->
            BackgroundStepScreen(
                state =
                    BackgroundStepUiState.derive(
                        BackgroundStepUiState.Input(
                            backgroundFeatureAvailable = permissionState?.backgroundFeatureAvailable ?: false,
                            backgroundGranted = permissionState?.backgroundGranted ?: false,
                            historyFeatureAvailable = permissionState?.historyFeatureAvailable ?: false,
                            historyGranted = permissionState?.historyGranted ?: false,
                            decision = BackgroundDecision.UNDECIDED,
                        ),
                    ),
                onAllowBackground = requestPermissions,
                onSkipBackground = { },
                onAllowHistory = requestPermissions,
                onFinish = {
                    viewModel.on(OnboardingEvent.Complete)
                    onFinished()
                },
                onBack = { viewModel.goTo(OnboardingStep.PERMISSIONS) },
            )
    }
}
