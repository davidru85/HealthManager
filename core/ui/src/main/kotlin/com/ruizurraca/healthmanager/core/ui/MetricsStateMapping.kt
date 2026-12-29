package com.ruizurraca.healthmanager.core.ui

import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.TypePhase

/**
 * The one place a type's phase and last failure become a screen state (P16-25). Six lists and five
 * details used to translate this themselves, and each pair drifted: "not synced yet" read as "no
 * records" and a failure read as an empty list.
 */
fun <T> metricsStateFor(
    content: T?,
    phase: TypePhase,
    lastError: SyncFailure?,
): MetricsUiState<T> =
    when {
        phase == TypePhase.PERMISSION_MISSING -> MetricsUiState.PermissionMissing(content)
        phase == TypePhase.FAILED ->
            MetricsUiState.Failed(
                cached = content,
                reason = lastError ?: SyncFailure.Unexpected("Unknown"),
            )
        content != null -> MetricsUiState.Content(content)
        phase == TypePhase.NEVER_SYNCED -> MetricsUiState.NotSynced
        else -> MetricsUiState.NoData
    }
