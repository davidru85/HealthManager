package com.ruizurraca.healthmanager.core.domain.usecase

import com.ruizurraca.healthmanager.core.domain.repository.SyncRepository
import com.ruizurraca.healthmanager.core.model.DATA_TYPE_ORDER
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SyncFailure
import com.ruizurraca.healthmanager.core.model.SyncStatus
import com.ruizurraca.healthmanager.core.model.TypePhase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import java.time.Instant

/** One row of the settings list: a type, its phase and whether it is the one running. */
data class SyncOverviewRow(
    val type: HealthDataType,
    val phase: TypePhase,
    val lastSuccessAt: Instant?,
    val lastFailure: SyncFailure?,
    val isRunning: Boolean,
    /** Non-null while a first import is running, so the row can say "week 2 of 5". */
    val importProgress: com.ruizurraca.healthmanager.core.model.ImportProgress? = null,
)

/**
 * The six types in `DATA_TYPE_ORDER`, each with its stored phase and the running flag.
 *
 * A type is running only while the status names it in `pending`: a type that already finished must
 * not look busy just because another one is still working. A type with no stored state is
 * `NEVER_SYNCED`, never a fabricated success.
 */
class ObserveSyncOverviewUseCase(
    private val syncRepository: SyncRepository,
) {
    operator fun invoke(): Flow<List<SyncOverviewRow>> =
        combine(syncRepository.observeTypeStates(), syncRepository.status) { states, status ->
            DATA_TYPE_ORDER.map { type ->
                val state = states[type]
                SyncOverviewRow(
                    type = type,
                    phase = state?.phase ?: TypePhase.NEVER_SYNCED,
                    lastSuccessAt = state?.lastSuccessAt,
                    lastFailure = state?.lastError,
                    isRunning = status is SyncStatus.Running && type in status.pending,
                    importProgress = state?.importProgress,
                )
            }
        }.distinctUntilChanged()
}
