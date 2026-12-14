package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.model.SyncStatus
import java.time.Instant
import java.time.LocalDate

data class DashboardState(
    val today: LocalDate,
    val lastSuccessAt: Instant?,
    val syncStatus: SyncStatus,
    val degradedMode: DegradedMode,
)
