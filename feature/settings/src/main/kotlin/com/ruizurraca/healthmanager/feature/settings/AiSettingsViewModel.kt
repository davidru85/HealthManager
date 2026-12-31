package com.ruizurraca.healthmanager.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.ai.AI_CONSENT_VERSION
import com.ruizurraca.healthmanager.core.domain.ai.AiConsentRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MS = 5_000L

data class AiSettingsUiState(
    /** True only with a consent for the current text: an older one has to be asked again. */
    val cloudAllowed: Boolean = false,
    val dialogVisible: Boolean = false,
)

/** The callbacks of the AI section, grouped like [DataActions]. */
data class AiSettingsActions(
    val setCloudAi: (Boolean) -> Unit = {},
    val allow: () -> Unit = {},
    val decline: () -> Unit = {},
) {
    companion object {
        val NONE = AiSettingsActions()
    }
}

/** The cloud-AI consent in Settings (ADR-040): only "Allow" grants, and turning it off revokes at once. */
@HiltViewModel
class AiSettingsViewModel
    @Inject
    constructor(
        private val consent: AiConsentRepository,
    ) : ViewModel() {
        private val dialogVisible = MutableStateFlow(false)

        val state: StateFlow<AiSettingsUiState> =
            combine(consent.consent, dialogVisible) { stored, visible ->
                AiSettingsUiState(cloudAllowed = stored?.version == AI_CONSENT_VERSION, dialogVisible = visible)
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AiSettingsUiState())

        fun setCloudAi(allowed: Boolean) {
            if (allowed) {
                dialogVisible.value = true
            } else {
                viewModelScope.launch { consent.revoke() }
            }
        }

        fun allowCloudAi() {
            dialogVisible.value = false
            viewModelScope.launch { consent.grant() }
        }

        fun declineCloudAi() {
            dialogVisible.value = false
        }
    }
