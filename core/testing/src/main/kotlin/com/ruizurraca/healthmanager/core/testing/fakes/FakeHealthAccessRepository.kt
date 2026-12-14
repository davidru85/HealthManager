package com.ruizurraca.healthmanager.core.testing.fakes

import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.model.HealthAvailability
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.PermissionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class FakeHealthAccessRepository : HealthAccessRepository {
    val permission =
        MutableStateFlow(
            PermissionState(
                grantedTypes = emptySet(),
                backgroundGranted = false,
                historyGranted = false,
                backgroundFeatureAvailable = true,
                historyFeatureAvailable = true,
            ),
        )
    var available: HealthAvailability = HealthAvailability.AVAILABLE
    var refreshes = 0
    val revokeCalls = mutableListOf<Unit>()

    fun setPermissionState(state: PermissionState) {
        permission.value = state
    }

    override suspend fun availability(): HealthAvailability = available

    override fun observePermissionState(): Flow<PermissionState> = permission

    override suspend fun permissionState(): PermissionState = permission.value

    override suspend fun refreshPermissionState() {
        refreshes += 1
    }

    override fun permissionsToRequest(request: HealthPermissionRequest): Set<String> =
        request.types.map { it.name }.toSet()

    override suspend fun revokeAllPermissions() {
        revokeCalls += Unit
    }
}
