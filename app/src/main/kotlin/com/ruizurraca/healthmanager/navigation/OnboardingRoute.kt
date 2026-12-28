package com.ruizurraca.healthmanager.navigation

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ruizurraca.healthmanager.core.domain.PrivacyPolicyLink
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissionContractProvider
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingEvent
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingPlatformActions
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingStepHost
import com.ruizurraca.healthmanager.feature.onboarding.OnboardingViewModel

/**
 * The app shell's side of onboarding: it registers the two system dialogs and builds the intents.
 * The flow itself lives in `:feature:onboarding`.
 */
@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    privacyLink: PrivacyPolicyLink,
) {
    val context = LocalContext.current
    val viewModel: OnboardingViewModel = hiltViewModel()
    // The contract comes from :core:healthconnect (no SDK type escapes it); the launcher lives here
    // because a feature module may not depend on that module.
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
            // No `onFinished()` here: the flow navigates from `finished`, which flips only after the
            // completion is written (QA-019). Navigating inline cancelled that write.
            viewModel.on(OnboardingEvent.Complete)
        }

    OnboardingStepHost(
        viewModel = viewModel,
        platform =
            OnboardingPlatformActions(
                requestPermissions = { launcher.launch(it) },
                requestNotifications = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                openPrivacyPolicy = { openPrivacyPolicy(context, privacyLink) },
                openHealthConnect = { openHealthConnect(context) },
                openAppSettings = { openAppSettings(context) },
            ),
        onFinished = onFinished,
    )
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
