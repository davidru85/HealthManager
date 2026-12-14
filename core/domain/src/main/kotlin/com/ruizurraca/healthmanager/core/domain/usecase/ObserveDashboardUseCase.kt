package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveDashboardUseCase(
    private val observeToday: ObserveTodayUseCase,
    private val syncRepository: SyncRepository,
    private val healthAccessRepository: HealthAccessRepository,
) {
    operator fun invoke(): Flow<DashboardState> =
        combine(
            observeToday(),
            syncRepository.status,
            healthAccessRepository.observePermissionState(),
        ) { today, status, permission ->
            DashboardState(
                today = today,
                lastSuccessAt = status.lastSuccessAt,
                syncStatus = status,
                degradedMode = degradedMode(permission.backgroundGranted, permission.backgroundFeatureAvailable),
            )
        }

    private fun degradedMode(
        backgroundGranted: Boolean,
        featureAvailable: Boolean,
    ): DegradedMode =
        when {
            !featureAvailable -> DegradedMode.BACKGROUND_UNAVAILABLE
            !backgroundGranted -> DegradedMode.BACKGROUND_PERMISSION_MISSING
            else -> DegradedMode.NONE
        }
}
