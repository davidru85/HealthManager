package com.ruizurraca.healthmanager.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ruizurraca.healthmanager.feature.settings.AiSettingsActions
import com.ruizurraca.healthmanager.feature.settings.AiSettingsViewModel
import com.ruizurraca.healthmanager.feature.settings.DataActions
import com.ruizurraca.healthmanager.feature.settings.SettingsScreen
import com.ruizurraca.healthmanager.feature.settings.SettingsViewModel

/** The stateful settings route: the feature module owns the screen and the ViewModel. */
@Composable
fun AppSettingsRoute(
    onWiped: () -> Unit,
    onBack: () -> Unit,
    privacyLink: com.ruizurraca.healthmanager.core.domain.PrivacyPolicyLink,
) {
    val viewModel: SettingsViewModel = hiltViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sources by viewModel.sources.collectAsStateWithLifecycle()
    val aiViewModel: AiSettingsViewModel = hiltViewModel()
    val ai by aiViewModel.state.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current

    // One-shot: a completed wipe leaves for onboarding, where a fresh import starts.
    androidx.compose.runtime.LaunchedEffect(state.navigateTo) {
        if (state.navigateTo != null) onWiped()
    }

    SettingsScreen(
        state = state,
        onSyncNow = viewModel::syncNow,
        onDismissError = viewModel::dismissError,
        onFrequency = viewModel::setFrequency,
        onUnits = viewModel::setUnits,
        onMoveSource = viewModel::moveSource,
        sources = sources,
        dataActions =
            DataActions(
                openWipe = viewModel::openWipeDialog,
                dismissWipe = viewModel::dismissWipeDialog,
                wipe = viewModel::confirmWipe,
                openUnlink = viewModel::openUnlinkDialog,
                dismissUnlink = viewModel::dismissUnlinkDialog,
                unlink = viewModel::confirmUnlink,
                keepRevoked = viewModel::keepRevokedData,
                deleteRevoked = viewModel::deleteRevokedData,
            ),
        onBack = onBack,
        ai = ai,
        aiActions =
            AiSettingsActions(
                setCloudAi = aiViewModel::setCloudAi,
                allow = aiViewModel::allowCloudAi,
                decline = aiViewModel::declineCloudAi,
                typeKey = aiViewModel::typeKey,
                saveKey = aiViewModel::saveKey,
                deleteKey = aiViewModel::deleteKey,
            ),
        privacyUrl = privacyLink.url,
        onOpenPrivacy = { url ->
            // The system browser, not an in-app view: the app must not learn anything about what the user
            // does after leaving.
            runCatching {
                context.startActivity(
                    android.content.Intent(android.content.Intent.ACTION_VIEW, url.toUri()),
                )
            }
        },
    )
}
