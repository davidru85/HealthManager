package com.ruizurraca.healthmanager.core.data.sync

import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.domain.DomainConstants
import com.ruizurraca.healthmanager.core.domain.repository.FullHistoryStore
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.first
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton

/**
 * How far back one type imports (ADR-030): 30 days until its list is opened, then the configured range.
 * The history permission cap is not applied here: each syncer's `effectiveWindow` already does it.
 */
@Singleton
class HistoryWindowPolicy
    @Inject
    constructor(
        private val settings: SettingsRepository,
        private val fullHistory: FullHistoryStore,
        private val store: SyncStateStore,
    ) {
        suspend fun rangeFor(type: HealthDataType): Duration {
            val configured = settings.settings.first().historyRange
            return if (isDeep(type)) configured else minOf(configured, DomainConstants.INITIAL_IMPORT_RANGE)
        }

        private suspend fun isDeep(type: HealthDataType): Boolean {
            val flagged = type in fullHistory.fullHistoryTypes()
            val covered = store.get(type)?.coveredRange()
            // A stored window longer than 30 days means the type was imported deep before this flag
            // existed: persist it now, because re-opening an import erases its bounds and without the
            // flag the very next read would fall back to 30 days.
            val inherited = covered != null && covered > DomainConstants.INITIAL_IMPORT_RANGE
            if (inherited) fullHistory.addFullHistoryType(type)
            return flagged || inherited
        }
    }

/** The span of the stored import window, or null when it has no bounds. */
fun SyncStateEntity.coveredRange(): Duration? {
    val start = importWindowStartEpochMs
    val end = importWindowEndEpochMs
    return if (start == null || end == null) null else Duration.ofMillis(end - start)
}
