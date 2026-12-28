package com.ruizurraca.healthmanager.feature.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruizurraca.healthmanager.core.designsystem.HmTheme
import com.ruizurraca.healthmanager.core.model.PermissionState

/** What only the app shell can do: system dialogs and intents. */
class OnboardingPlatformActions(
    val requestPermissions: (Set<String>) -> Unit,
    val requestNotifications: () -> Unit,
    val openPrivacyPolicy: () -> Unit,
    val openHealthConnect: () -> Unit,
    val openAppSettings: () -> Unit,
)

/**
 * The onboarding flow. It renders whatever step the ViewModel resolved, which is what makes the
 * upgrade path work: a user with everything granted lands on the rationale, not on the permission
 * screens. The system dialogs belong to the app shell and arrive as [platform].
 */
@Composable
fun OnboardingStepHost(
    viewModel: OnboardingViewModel,
    platform: OnboardingPlatformActions,
    onFinished: () -> Unit,
) {
    val step by viewModel.step.collectAsStateWithLifecycle()
    val availability by viewModel.availability.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val permissionState by viewModel.permissionState.collectAsStateWithLifecycle()
    val backgroundDecision by viewModel.backgroundDecision.collectAsStateWithLifecycle()
    val finished by viewModel.finished.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.initialize() }
    // A grant made in settings has no launcher result, so the permission snapshot is re-read on every
    // resume (P7-02). `RequestPermissions` only re-reads the snapshot; the dialog belongs to Allow.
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
            ),
        actions =
            OnboardingActions(
                goTo = viewModel::goTo,
                on = viewModel::on,
                dataPermissions = viewModel::permissionsToRequest,
                backgroundPermissions = viewModel::backgroundPermissions,
                historyPermissions = viewModel::historyPermissions,
            ),
        platform = platform,
    )
}

/** The step routing, stateless so a test and a preview can drive it. */
@Composable
internal fun OnboardingStepContent(
    state: OnboardingStepState,
    actions: OnboardingActions,
    platform: OnboardingPlatformActions,
) {
    when (state.step) {
        OnboardingStep.RATIONALE ->
            RationaleScreen(
                onContinue = { actions.goTo(OnboardingStep.AVAILABILITY) },
                // A real intent, never "finish the flow": opening the policy is not consent.
                onOpenPrivacyPolicy = platform.openPrivacyPolicy,
            )

        OnboardingStep.AVAILABILITY ->
            AvailabilityScreen(
                state = state.availability,
                onContinue = { actions.goTo(OnboardingStep.PERMISSIONS) },
                onOpenHealthConnect = platform.openHealthConnect,
            )

        OnboardingStep.PERMISSIONS ->
            PermissionScreen(
                state = state.permissions,
                onRequest = {
                    actions.on(OnboardingEvent.PermissionRequestStarted)
                    platform.requestPermissions(actions.dataPermissions())
                },
                onContinue = { actions.goTo(OnboardingStep.BACKGROUND) },
                onOpenSettings = platform.openAppSettings,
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
                    actions.on(OnboardingEvent.PermissionRequestStarted)
                    platform.requestPermissions(actions.backgroundPermissions())
                },
                // Skipping is a decision, not the end of the flow: history is still on offer.
                onSkipBackground = { actions.on(OnboardingEvent.BackgroundDecided(BackgroundDecision.SKIPPED)) },
                onAllowHistory = {
                    actions.on(OnboardingEvent.PermissionRequestStarted)
                    platform.requestPermissions(actions.historyPermissions())
                },
                onFinish = {
                    // Without background reads the reminder needs its own grant before the flow ends.
                    if (state.permissionState?.backgroundGranted == true) {
                        actions.on(OnboardingEvent.Complete)
                    } else {
                        platform.requestNotifications()
                    }
                },
                onBack = { actions.goTo(OnboardingStep.PERMISSIONS) },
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
)

/** Everything the step content reports to, or asks of, the ViewModel. */
internal class OnboardingActions(
    val goTo: (OnboardingStep) -> Unit,
    val on: (OnboardingEvent) -> Unit,
    val dataPermissions: () -> Set<String>,
    val backgroundPermissions: () -> Set<String>,
    val historyPermissions: () -> Set<String>,
)

@Preview(name = "Onboarding rationale step", showBackground = true)
@Composable
private fun OnboardingStepContentPreview() {
    HmTheme {
        OnboardingStepContent(
            state =
                OnboardingStepState(
                    step = OnboardingStep.RATIONALE,
                    availability = AvailabilityUiState(checking = false, availability = null),
                    permissions = PermissionUiState(),
                    permissionState = null,
                    backgroundDecision = BackgroundDecision.UNDECIDED,
                ),
            actions = OnboardingActions({}, {}, { emptySet() }, { emptySet() }, { emptySet() }),
            platform = OnboardingPlatformActions({}, {}, {}, {}, {}),
        )
    }
}
