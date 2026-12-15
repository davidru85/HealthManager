package com.ruizurraca.healthmanager.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityScreen
import com.ruizurraca.healthmanager.feature.onboarding.AvailabilityUiState
import com.ruizurraca.healthmanager.feature.onboarding.BackgroundDecision
import com.ruizurraca.healthmanager.feature.onboarding.BackgroundStepScreen
import com.ruizurraca.healthmanager.feature.onboarding.BackgroundStepUiState
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingEvent
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingStep
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingViewModel
import com.ruizurraca.healthmanager.feature.onboarding.PermissionScreen
import com.ruizurraca.healthmanager.feature.onboarding.PermissionUiState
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
    val context = androidx.compose.ui.platform.LocalContext.current
    val viewModel: OnboardingViewModel = hiltViewModel()
    // The contract comes from :core:healthconnect (no SDK type escapes it); the launcher lives here
    // because it is Android UI, and a feature module must not touch either.
    val contractProvider =
        androidx.compose.runtime.remember {
            com.ruizurraca.healthmanager.core.healthconnect
                .HealthPermissionContractProvider()
        }
    val launcher =
        androidx.activity.compose.rememberLauncherForActivityResult(
            contract = contractProvider.contract(),
        ) { granted ->
            // The system answered with the set it granted. The ViewModel asks the repository for the
            // fresh snapshot after this, so the screen reflects what is really held, not a guess.
            viewModel.on(OnboardingEvent.PermissionsReturned(granted))
        }
    val step by viewModel.step.collectAsStateWithLifecycle()
    val availability by viewModel.availability.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.initialize() }

    OnboardingStepContent(
        step = step,
        availability = availability,
        permissions = permissions,
        permissionState = permissionState,
        context = context,
        viewModel = viewModel,
        launcher = launcher,
        requestPermissions = requestPermissions,
        onFinished = onFinished,
    )
}

/**
 * The step routing, extracted from the route: the route would otherwise carry a hundred lines and the
 * navigation logic would be buried between intents.
 */
@Composable
@Suppress("FunctionNaming", "LongParameterList")
private fun OnboardingStepContent(
    step: OnboardingStep,
    availability: AvailabilityUiState,
    permissions: PermissionUiState,
    permissionState: com.ruizurraca.healthmanager.core.model.PermissionState?,
    context: android.content.Context,
    viewModel: OnboardingViewModel,
    launcher: androidx.activity.result.ActivityResultLauncher<Set<String>>,
    requestPermissions: () -> Unit,
    onFinished: () -> Unit,
) {
    when (step) {
        OnboardingStep.RATIONALE ->
            RationaleScreen(
                onContinue = { viewModel.goTo(OnboardingStep.AVAILABILITY) },
                // A real intent, never "finish the flow": opening the policy is not consent.
                onOpenPrivacyPolicy = { openPrivacyPolicy(context) },
            )

        OnboardingStep.AVAILABILITY ->
            AvailabilityScreen(
                state = availability,
                onContinue = { viewModel.goTo(OnboardingStep.PERMISSIONS) },
                onOpenHealthConnect = { openHealthConnect(context) },
            )

        OnboardingStep.PERMISSIONS ->
            PermissionScreen(
                state = permissions,
                onRequest = {
                    viewModel.on(OnboardingEvent.PermissionRequestStarted)
                    launcher.launch(viewModel.permissionsToRequest())
                    requestPermissions()
                },
                onContinue = { viewModel.goTo(OnboardingStep.BACKGROUND) },
                onOpenSettings = { openAppSettings(context) },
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
                // Skipping is a decision, not a no-op: it completes the flow with no background read.
                onSkipBackground = {
                    viewModel.on(
                        OnboardingEvent.BackgroundDecided(
                            com.ruizurraca.healthmanager.feature.onboarding.BackgroundDecision.SKIPPED,
                        ),
                    )
                    viewModel.on(OnboardingEvent.Complete)
                    onFinished()
                },
                onAllowHistory = requestPermissions,
                onFinish = {
                    viewModel.on(OnboardingEvent.Complete)
                    onFinished()
                },
                onBack = { viewModel.goTo(OnboardingStep.PERMISSIONS) },
            )
    }
}

/**
 * The privacy policy. It points at SECURITY.md until a hosted policy exists (P9-05): the alternative
 * was a dead button, and a wrong link to a real document is better than a button that does nothing.
 */
private const val PRIVACY_URL: String =
    "https://github.com/davidru85/HealthManager/blob/main/SECURITY.md"

/** Opening the policy is not consent, so it opens a document and leaves the flow where it is. */
private fun openPrivacyPolicy(context: android.content.Context) {
    runCatching {
        context.startActivity(
            android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                PRIVACY_URL.toUri(),
            ),
        )
    }
}

/** Health Connect's own settings, falling back to its store listing when the intent is missing. */
private fun openHealthConnect(context: android.content.Context) {
    val manage = android.content.Intent("android.health.connect.action.HEALTH_HOME_SETTINGS")
    val store =
        android.content.Intent(
            android.content.Intent.ACTION_VIEW,
            "market://details?id=com.google.android.apps.healthdata".toUri(),
        )
    runCatching { context.startActivity(manage) }.recoverCatching { context.startActivity(store) }
}

private fun openAppSettings(context: android.content.Context) {
    runCatching {
        context.startActivity(
            android.content.Intent(
                android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                "package:${context.packageName}".toUri(),
            ),
        )
    }
}
