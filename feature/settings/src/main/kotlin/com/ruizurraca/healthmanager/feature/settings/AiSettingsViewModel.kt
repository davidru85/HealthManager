package com.ruizurraca.healthmanager.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.domain.ai.AI_CONSENT_VERSION
import com.ruizurraca.healthmanager.core.domain.ai.AiConsentRepository
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyPreview
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyStore
import com.ruizurraca.healthmanager.core.model.ai.AiProviderId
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
    /** Per cloud provider, the last four characters of its saved key; absent when there is none (P19-20). */
    val keyPreviews: Map<AiProviderId, AiKeyPreview> = emptyMap(),
    /** What the reader is typing, per cloud provider; never pre-filled from a saved key. */
    val keyInputs: Map<AiProviderId, String> = emptyMap(),
)

/** The callbacks of the AI section, grouped like [DataActions]. */
data class AiSettingsActions(
    val setCloudAi: (Boolean) -> Unit = {},
    val allow: () -> Unit = {},
    val decline: () -> Unit = {},
    val typeKey: (AiProviderId, String) -> Unit = { _, _ -> },
    val saveKey: (AiProviderId, String) -> Unit = { _, _ -> },
    val deleteKey: (AiProviderId) -> Unit = {},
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
        private val keys: AiKeyStore,
    ) : ViewModel() {
        private val dialogVisible = MutableStateFlow(false)
        private val inputs = MutableStateFlow<Map<AiProviderId, String>>(emptyMap())

        val state: StateFlow<AiSettingsUiState> =
            combine(consent.consent, dialogVisible, keys.saved, inputs) { stored, visible, previews, typed ->
                AiSettingsUiState(
                    cloudAllowed = stored?.version == AI_CONSENT_VERSION,
                    dialogVisible = visible,
                    keyPreviews = previews,
                    keyInputs = typed,
                )
            }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AiSettingsUiState())

        fun typeKey(
            provider: AiProviderId,
            text: String,
        ) {
            inputs.value = inputs.value + (provider to text)
        }

        fun saveKey(
            provider: AiProviderId,
            text: String,
        ) {
            viewModelScope.launch {
                keys.save(provider, text)
                // The field is cleared at once: the key is never shown back, not even the one just typed.
                inputs.value = inputs.value - provider
            }
        }

        fun deleteKey(provider: AiProviderId) {
            viewModelScope.launch { keys.delete(provider) }
        }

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
