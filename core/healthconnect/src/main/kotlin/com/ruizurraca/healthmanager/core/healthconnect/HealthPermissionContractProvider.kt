package com.ruizurraca.healthmanager.core.healthconnect

import androidx.activity.result.contract.ActivityResultContract
import androidx.health.connect.client.PermissionController

/** Wraps the SDK permission contract so `:app` never imports `PermissionController`. */
class HealthPermissionContractProvider {
    fun contract(): ActivityResultContract<Set<String>, Set<String>> =
        PermissionController.createRequestPermissionResultContract()
}
