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
import java.time.Clock
import java.time.Instant

/**
 * One row of the settings list: a type, its phase and whether it is the one running. P17-02: the
 * running flag is filtered by the quiet-refresh rule for an automatic run, so a row says "Syncing…"
 * only when the surface shows it; a run the user started is always shown.
 */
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
 * `NEVER_SYNCED`, never a fabricated success. P17-02: an automatic run over a recent cache is not
 * shown on a row either, using that type's own cached state and timestamp.
 */
class ObserveSyncOverviewUseCase(
    private val syncRepository: SyncRepository,
    private val clock: Clock,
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
                    isRunning =
                        type in (status as? SyncStatus.Running)?.pending.orEmpty() &&
                            QuietRefreshPolicy.showRunning(
                                status = status,
                                // The overview carries no row counts: a persisted success is the cache, the
                                // same aggregate the dashboard uses. A type that never succeeded keeps its
                                // existing visible running state.
                                cache =
                                    SurfaceCache(
                                        exists = state?.lastSuccessAt != null,
                                        lastSuccessAt = state?.lastSuccessAt,
                                    ),
                                clock = clock,
                            ),
                    importProgress = state?.importProgress,
                )
            }
        }.distinctUntilChanged()
}
