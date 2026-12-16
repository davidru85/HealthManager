package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The revocation question, in the four states the screen can render. */
sealed interface RevocationPromptUiState {
    data object Hidden : RevocationPromptUiState

    data class Visible(
        val types: List<HealthDataType>,
    ) : RevocationPromptUiState

    data class Deleting(
        val types: List<HealthDataType>,
    ) : RevocationPromptUiState

    data class Failure(
        val types: List<HealthDataType>,
    ) : RevocationPromptUiState
}

/**
 * Which types the user has to answer a retention question about.
 *
 * The pending set is the question, not a cache detector: a type prompts even when its rows happen to
 * be empty, because the answer is "did you mean to lose this?", not "is there anything left?".
 * Order is `DATA_TYPE_ORDER` so the sentence is stable across emissions.
 */
class ObserveRevocationPromptUseCase(
    private val settings: SettingsRepository,
) {
    operator fun invoke(): Flow<RevocationPromptUiState> =
        settings.settings.map { appSettings ->
            val pending = DATA_TYPE_ORDER.filter { it in appSettings.pendingRevocationPrompts }
            if (pending.isEmpty()) RevocationPromptUiState.Hidden else RevocationPromptUiState.Visible(pending)
        }
}

/** Keeps the question on screen while the deletion runs, then clears or reports. */
enum class RevocationDeletionState { IDLE, DELETING, FAILED }
