package com.ruizurraca.healthmanager.navigation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruizurraca.healthmanager.core.domain.PrivacyPolicyLink
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissionContractProvider
import com.ruizurraca.healthmanager.core.model.PermissionState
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
 * The system dialog belongs to this composable, not to the ViewModel: it owns the launcher, and the
 * ViewModel only hands back the permission strings to ask for. Before this, the four "allow" buttons
 * were wired to empty lambdas, so nothing after the first dialog could ever be granted.
 */
@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    privacyLink: PrivacyPolicyLink,
) {
    val context = LocalContext.current
    val viewModel: OnboardingViewModel = hiltViewModel()
    // The contract comes from :core:healthconnect (no SDK type escapes it); the launcher lives here
    // because it is Android UI, and a feature module must not touch either.
    val contractProvider = remember { HealthPermissionContractProvider() }
    val launcher =
        rememberLauncherForActivityResult(
            contract = contractProvider.contract(),
        ) { granted ->
            // The system answered with the set it granted. The ViewModel asks the repository for the
            // fresh snapshot after this, so the screen reflects what is really held, not a guess.
            viewModel.on(OnboardingEvent.PermissionsReturned(granted))
        }
    // ADR-007: without background reads the app relies on a reminder, which needs this grant. The
    // answer does not change the flow, so both outcomes finish onboarding.
    val notificationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            // No `onFinished()` here: the route navigates from `finished`, which flips only after the
            // completion is written (QA-019). Navigating inline cancelled that write.
            viewModel.on(OnboardingEvent.Complete)
        }
    val step by viewModel.step.collectAsStateWithLifecycle()
    val availability by viewModel.availability.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val permissionState by viewModel.permissionState.collectAsStateWithLifecycle()
    val backgroundDecision by viewModel.backgroundDecision.collectAsStateWithLifecycle()
    val finished by viewModel.finished.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.initialize() }
    // A grant made in settings has no launcher result, so the permission snapshot is re-read on every
    // resume (P7-02). `RequestPermissions` only re-reads the snapshot; the system dialog belongs to the Allow button.
    RefreshPermissionsOnResume(step) { viewModel.on(OnboardingEvent.RequestPermissions) }
    // Navigate once the write has landed. `onFinished` is not called inline from the button because
    // that destroyed the ViewModel mid-write.
    LaunchedEffect(finished) {
        if (finished) onFinished()
    }

    OnboardingStepContent(
        state =
            OnboardingStepState(
                step = step,
                availability = availability,
                permissions = permissions,
                permissionState = permissionState,
                backgroundDecision = backgroundDecision,
                context = context,
            ),
        actions =
            OnboardingActions(
                viewModel = viewModel,
                launcher = launcher,
                requestNotificationsAndFinish = {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                },
            ),
        privacyLink = privacyLink,
    )
}

/**
 * The step routing, extracted from the route: the route would otherwise carry a hundred lines and the
 * navigation logic would be buried between intents.
 */
@Composable
internal fun OnboardingStepContent(
    state: OnboardingStepState,
    actions: OnboardingActions,
    privacyLink: PrivacyPolicyLink,
) {
    when (state.step) {
        OnboardingStep.RATIONALE ->
            RationaleScreen(
                onContinue = { actions.viewModel.goTo(OnboardingStep.AVAILABILITY) },
                // A real intent, never "finish the flow": opening the policy is not consent.
                onOpenPrivacyPolicy = { openPrivacyPolicy(state.context, privacyLink) },
            )

        OnboardingStep.AVAILABILITY ->
            AvailabilityScreen(
                state = state.availability,
                onContinue = { actions.viewModel.goTo(OnboardingStep.PERMISSIONS) },
                onOpenHealthConnect = { openHealthConnect(state.context) },
            )

        OnboardingStep.PERMISSIONS ->
            PermissionScreen(
                state = state.permissions,
                onRequest = {
                    actions.viewModel.on(OnboardingEvent.PermissionRequestStarted)
                    actions.launch(actions.viewModel.permissionsToRequest())
                },
                onContinue = { actions.viewModel.goTo(OnboardingStep.BACKGROUND) },
                onOpenSettings = { openAppSettings(state.context) },
            )

        OnboardingStep.BACKGROUND ->
            BackgroundStepScreen(
                state =
                    BackgroundStepUiState.derive(
                        BackgroundStepUiState.Input(
                            backgroundFeatureAvailable = state.permissionState?.backgroundFeatureAvailable ?: false,
                            backgroundGranted = state.permissionState?.backgroundGranted ?: false,
                            historyFeatureAvailable = state.permissionState?.historyFeatureAvailable ?: false,
                            historyGranted = state.permissionState?.historyGranted ?: false,
                            // The user's own choice, not a hard-coded UNDECIDED: a skip has to stick.
                            decision = state.backgroundDecision,
                            requestInFlight = state.permissions.requestInFlight,
                        ),
                    ),
                onAllowBackground = {
                    actions.viewModel.on(OnboardingEvent.PermissionRequestStarted)
                    actions.launch(actions.viewModel.backgroundPermissions())
                },
                // Skipping is a decision, not the end of the flow: history is still on offer.
                onSkipBackground = {
                    actions.viewModel.on(OnboardingEvent.BackgroundDecided(BackgroundDecision.SKIPPED))
                },
                onAllowHistory = {
                    actions.viewModel.on(OnboardingEvent.PermissionRequestStarted)
                    actions.launch(actions.viewModel.historyPermissions())
                },
                onFinish = { actions.finish(state.permissionState?.backgroundGranted == true) },
                onBack = { actions.viewModel.goTo(OnboardingStep.PERMISSIONS) },
            )
    }
}

/**
 * Opening the policy is not consent, so it opens a document and leaves the flow where it is.
 *
 * The URL comes from `PrivacyPolicyLink`, the single source both this row and Settings use; the
 * previous literal pointed at `SECURITY.md` because no hosted policy existed yet.
 */
private fun openPrivacyPolicy(
    context: android.content.Context,
    link: PrivacyPolicyLink,
) {
    runCatching {
        context.startActivity(
            android.content.Intent(
                android.content.Intent.ACTION_VIEW,
                link.url.toUri(),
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

/** Everything the step content reads. */
internal data class OnboardingStepState(
    val step: OnboardingStep,
    val availability: AvailabilityUiState,
    val permissions: PermissionUiState,
    val permissionState: PermissionState?,
    val backgroundDecision: BackgroundDecision,
    val context: android.content.Context,
)

/** Everything the step content can do. */
internal class OnboardingActions(
    val viewModel: OnboardingViewModel,
    val launcher: androidx.activity.result.ActivityResultLauncher<Set<String>>?,
    val requestNotificationsAndFinish: () -> Unit,
) {
    /** A test passes no launcher: the system dialog is the one thing a JVM cannot show. */
    fun launch(permissions: Set<String>) {
        launcher?.launch(permissions)
    }

    /** Without background reads the reminder needs its own grant before the flow ends. */
    fun finish(backgroundGranted: Boolean) {
        if (backgroundGranted) {
            // `onFinished` is no longer invoked here: the route navigates when `finished` flips, after
            // the completion is written. Calling it inline cancelled the write (QA-019).
            viewModel.on(OnboardingEvent.Complete)
        } else {
            requestNotificationsAndFinish()
        }
    }
}
