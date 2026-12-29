package com.ruizurraca.healthmanager.core.ui

import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/**
 * A detail's content plus its type's sync state, as one honest state (P16-26). A detail query that
 * returned nothing is "no data" only if the type actually synced; otherwise it is "not synced" or
 * "failed", which a user can act on.
 */
fun <T> detailStateFlow(
    content: Flow<T?>,
    typeState: Flow<TypeSyncState?>,
): Flow<MetricsUiState<T>> =
    combine(content, typeState) { value, state ->
        if (value != null) {
            MetricsUiState.Content(value)
        } else {
            metricsStateFor<T>(
                null,
                state?.phase ?: TypePhase.NEVER_SYNCED,
                state?.lastError,
            )
        }
    }

/** The content of a mapped detail state, or null: the phase belongs to [detailStateFlow]. */
fun <T> contentOrNull(state: MetricsUiState<T>?): T? = (state as? MetricsUiState.Content)?.value
