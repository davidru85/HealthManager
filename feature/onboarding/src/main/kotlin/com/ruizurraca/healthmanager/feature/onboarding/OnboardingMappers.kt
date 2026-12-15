package com.ruizurraca.healthmanager.feature.onboarding

import com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER
import com.ruizurraca.healthmanager.core.model.PermissionState

/**
 * Turns the domain permission snapshot into what the screen shows. The order comes from
 * `DATA_TYPE_ORDER` (the domain order), never from the sync order: the screen is for the user, and the
 * sync order exists for the engine.
 */
object OnboardingMappers {
    fun permissions(state: PermissionState): PermissionUiState {
        val rows = DATA_TYPE_ORDER.map { PermissionRow(type = it, granted = it in state.grantedTypes) }
        return PermissionUiState(
            rows = rows,
            // One type is enough to be useful; demanding all six would make a partial grant a dead end.
            canContinue = rows.any { it.granted },
        )
    }

    /**
     * After a system prompt: a subset granted is fine, an empty grant shows the message. The settings
     * button appears only when Android will no longer show the dialog, because sending a user to
     * Settings when re-asking would work is a detour.
     */
    fun afterPrompt(
        state: PermissionState,
        systemWillAskAgain: Boolean,
    ): PermissionUiState =
        permissions(state).let {
            if (it.canContinue) {
                it
            } else {
                it.copy(
                    showDeniedMessage = true,
                    showSettingsButton = !systemWillAskAgain,
                )
            }
        }
}
