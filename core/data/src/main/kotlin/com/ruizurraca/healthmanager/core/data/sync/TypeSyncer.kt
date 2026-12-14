package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.model.HealthDataType

/** One data type's sync behaviour. The engine orders and gates them; the runner does the work. */
interface TypeSyncer {
    val type: HealthDataType

    /** Permission strings this type cannot sync without; empty means always allowed. */
    val requiredPermissions: Set<String>

    /** [trigger] is a label only: `manual`, `periodic`, `initial`. */
    suspend fun sync(trigger: String)
}
