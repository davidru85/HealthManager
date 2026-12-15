package com.ruizurraca.healthmanager.feature.onboarding

import com.ruizurraca.healthmanager.core.model.HealthAvailability

/**
 * The availability step's state. `checking` exists so the screen can avoid flashing "unavailable" for
 * one frame while Health Connect is queried; showing a scary conclusion before knowing is worse than
 * showing nothing.
 */
data class AvailabilityUiState(
    val checking: Boolean = true,
    val availability: HealthAvailability? = null,
) {
    val canContinue: Boolean get() = !checking && availability == HealthAvailability.AVAILABLE

    val blocksWithMessage: Boolean
        get() = !checking && availability != null && availability != HealthAvailability.AVAILABLE
}
