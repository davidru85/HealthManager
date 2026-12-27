package com.ruizurraca.healthmanager.feature.dashboard

import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.domain.usecase.RequestSyncUseCase
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.HealthPermissionRequest
import com.ruizurraca.healthmanager.core.model.SyncReport
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.SyncTrigger
import com.ruizurraca.healthmanager.core.model.TypeSyncState
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHealthAccessRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Test
import kotlin.test.assertFalse

/** A permanently declined optional permission closes the whole request, so a card never asks for one. */
class PermissionViewModelRequestTest {
    private val noSync =
        object : SyncRepository {
            override val status = MutableStateFlow<SyncStatus>(SyncStatus.Idle(lastSuccessAt = null))

            override fun observeTypeStates() = flowOf(emptyMap<HealthDataType, TypeSyncState>())

            override suspend fun sync(trigger: SyncTrigger): SyncReport = error("not used")
        }

    @Test
    fun `given a card grant then only data types are requested`() {
        var asked: HealthPermissionRequest? = null
        val access =
            object : HealthAccessRepository by FakeHealthAccessRepository() {
                override fun permissionsToRequest(request: HealthPermissionRequest): Set<String> {
                    asked = request
                    return emptySet()
                }
            }

        PermissionViewModel(access, RequestSyncUseCase(noSync)).allPermissions()

        assertFalse(asked!!.includeBackground)
        assertFalse(asked!!.includeHistory)
    }

    @Test
    fun `given the background banner then the background permission is requested`() {
        var asked: HealthPermissionRequest? = null
        val access =
            object : HealthAccessRepository by FakeHealthAccessRepository() {
                override fun permissionsToRequest(request: HealthPermissionRequest): Set<String> {
                    asked = request
                    return emptySet()
                }
            }

        PermissionViewModel(access, RequestSyncUseCase(noSync)).backgroundPermissions()

        kotlin.test.assertTrue(asked!!.includeBackground)
    }
}
