package com.ruizurraca.healthmanager.core.domain.repository

import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.PermissionState
import kotlinx.coroutines.flow.Flow

interface HealthAccessRepository {
    suspend fun availability(): HealthAvailability

    fun observePermissionState(): Flow<PermissionState>

    /** Last known snapshot; never queries Health Connect. */
    suspend fun permissionState(): PermissionState

    suspend fun refreshPermissionState()

    /** Permission strings to pass to the system request contract. */
    fun permissionsToRequest(request: HealthPermissionRequest): Set<String>

    /** Revokes every Health Connect permission of this app (SDK `revokeAllPermissions`). */
    suspend fun revokeAllPermissions()

    /** True from an unlink until access is requested again; nothing may be read meanwhile. */
    val isUnlinked: Boolean get() = false
}
