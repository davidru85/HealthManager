package com.ruizurraca.healthmanager.core.model

enum class HealthAvailability { AVAILABLE, UPDATE_REQUIRED, UNAVAILABLE }

/** Domain view of the Health Connect permission snapshot; no SDK type enters it. */
data class PermissionState(
    val grantedTypes: Set<HealthDataType>,
    val backgroundGranted: Boolean,
    val historyGranted: Boolean,
    val backgroundFeatureAvailable: Boolean,
    val historyFeatureAvailable: Boolean,
)
