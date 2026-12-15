package com.ruizurraca.healthmanager.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityScreen
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingEvent
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingViewModel
import com.ruizurraca.healthmanager.feature.onboarding.PermissionScreen

/** The three onboarding steps as one flow. Step is local: it is navigation, not persisted state. */
private enum class Step { RATIONALE, AVAILABILITY, PERMISSIONS }

/**
 * Wires the screens to the ViewModel and, in the app layer only, to the system permission dialog.
 * The ViewModel never asks: the Activity does, and reports the result back as an event.
 */
@Composable
@Suppress("FunctionNaming")
fun OnboardingRoute(
    onFinished: () -> Unit,
    requestPermissions: () -> Unit,
) {
    val viewModel: OnboardingViewModel = viewModel()
    val availability by viewModel.availability.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    var step by remember { mutableStateOf(Step.RATIONALE) }

    when (step) {
        Step.RATIONALE ->
            com.ruizurraca.healthmanager.feature.onboarding.RationaleScreen(
                onContinue = { step = Step.AVAILABILITY },
                onOpenPrivacyPolicy = { onFinished() },
            )

        Step.AVAILABILITY ->
            AvailabilityScreen(
                state = availability,
                onContinue = {
                    viewModel.on(OnboardingEvent.CheckAvailability)
                    step = Step.PERMISSIONS
                },
                onOpenHealthConnect = { onFinished() },
            )

        Step.PERMISSIONS ->
            PermissionScreen(
                state = permissions,
                onRequest = {
                    viewModel.on(OnboardingEvent.PermissionRequestStarted)
                    requestPermissions()
                },
                onContinue = {
                    viewModel.on(OnboardingEvent.Complete)
                    onFinished()
                },
                onOpenSettings = { onFinished() },
            )
    }
}
