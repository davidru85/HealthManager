package com.ruizurraca.healthmanager.core.model

/** Sync and onboarding order: cheapest and most important first. */
val DATA_TYPE_ORDER: List<HealthDataType> =
    listOf(
        HealthDataType.STEPS,
        HealthDataType.CALORIES,
        HealthDataType.WEIGHT,
        HealthDataType.EXERCISE,
        HealthDataType.SLEEP,
        HealthDataType.HEART_RATE,
    )

/** Dashboard card order below the steps hero (DESIGN.md §5.1). */
val DASHBOARD_TYPE_ORDER: List<HealthDataType> =
    listOf(
        HealthDataType.HEART_RATE,
        HealthDataType.SLEEP,
        HealthDataType.WEIGHT,
        HealthDataType.CALORIES,
        HealthDataType.EXERCISE,
    )
