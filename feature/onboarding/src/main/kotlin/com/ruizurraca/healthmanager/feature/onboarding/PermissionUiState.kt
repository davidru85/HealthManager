package com.ruizurraca.healthmanager.feature.onboarding

import com.ruizurraca.healthmanager.core.model.HealthDataType

/** One row per type, in domain order; a granted type still appears, ticked. */
data class PermissionRow(
    val type: HealthDataType,
    val granted: Boolean,
)

/**
 * The permission step's state.
 *
 * `canContinue` is true when at least one type is granted: the app is useful with a subset, and
 * demanding all six would make a partial grant a dead end. `showSettingsButton` appears only when the
 * system has refused and re-asking would do nothing — the Android "don't ask again" case.
 */
data class PermissionUiState(
    val rows: List<PermissionRow> = emptyList(),
    val canContinue: Boolean = false,
    val showDeniedMessage: Boolean = false,
    val showSettingsButton: Boolean = false,
    val requestInFlight: Boolean = false,
)
