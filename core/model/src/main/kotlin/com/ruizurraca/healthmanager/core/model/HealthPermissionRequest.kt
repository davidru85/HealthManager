package com.ruizurraca.healthmanager.core.model

/** What a feature asks the app to request; only `:core:data`/`:app` translate it to SDK strings. */
data class HealthPermissionRequest(
    val types: Set<HealthDataType>,
    val includeBackground: Boolean = false,
    val includeHistory: Boolean = false,
    val includeOptional: Boolean = true,
)
