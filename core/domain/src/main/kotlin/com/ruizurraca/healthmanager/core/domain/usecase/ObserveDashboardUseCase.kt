package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.HealthAccessRepository
import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.TypePhase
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
            syncRepository.observeTypeStates(),
        ) { today, status, permission, types ->
            DashboardState(
                today = today,
                // The persisted per-type rows are the only success that survives process death: the
                // in-memory status is born null, which showed "not synced yet" after every restart.
                // The page is as fresh as its least recently synced permitted type: the newest one
                // hid a type that had not synced for days (sleep 48 h behind under steps synced now).
                lastSuccessAt =
                    types.values
                        .filter { it.phase != TypePhase.PERMISSION_MISSING }
                        .mapNotNull { it.lastSuccessAt }
                        .minOrNull() ?: status.lastSuccessAt,
                syncStatus = status,
                degradedMode = degradedMode(permission.backgroundGranted, permission.backgroundFeatureAvailable),
                // P17-01: the dashboard is one surface over the permitted types it represents.
                cache = QuietRefreshPolicy.dashboardCache(types, permission.grantedTypes),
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
