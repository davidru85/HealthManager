package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

/**
 * Re-runs the duplicate rules for a type after its source order changed.
 *
 * A reorder only rewrites ranks; every stored day was flagged under the old order, so the winners
 * have to be recomputed or the screen keeps showing the record the user just demoted. The pass runs
 * under the coordinator's exclusive lock, so it never interleaves with a sync writing the same rows.
 *
 * Heart rate stops at the detail window (ADR-011): a day older than the 30-day retention keeps only
 * 5-minute buckets, and the per-bucket origin selection does not depend on the rank order, so
 * rewriting that history would change nothing while destroying the retained detail's provenance.
 */
class SourcePriorityRecomputer(
    private val coordinator: SyncCoordinator,
    private val databaseAccess: DatabaseAccess,
    private val resolvers: DuplicateResolvers,
    private val clock: java.time.Clock,
    private val zone: () -> java.time.ZoneId,
) {
    suspend fun recompute(type: HealthDataType) {
        coordinator.runExclusive {
            // The four resolvers chunk their own queries; 30 days per call keeps each pass bounded.
            storedDays(type).chunked(DAYS_PER_PASS).forEach { days ->
                val requested = days.toSet()
                when (type) {
                    HealthDataType.WEIGHT -> resolvers.weight.resolve(requested)
                    HealthDataType.EXERCISE -> resolvers.exercise.resolve(requested)
                    HealthDataType.SLEEP -> resolvers.sleep.resolve(requested)
                    HealthDataType.HEART_RATE -> resolvers.heartRate.resolve(requested)
                    HealthDataType.STEPS, HealthDataType.CALORIES -> Unit
                }
            }
        }
    }

    /**
     * The days a reorder may rewrite: only those inside the detail window (ADR-011, SYNC_ENGINE
     * step 71). Older days are kept as buckets, whose per-bucket origin selection is deterministic
     * and does not depend on the rank order, so recomputing them would rewrite history for nothing.
     */
    private suspend fun storedDays(type: HealthDataType): List<LocalDate> {
        val oldest =
            clock
                .instant()
                .atZone(zone())
                .toLocalDate()
                .minusDays(
                    com.ruizurraca.healthmanager.core.domain.DomainConstants.HR_DETAIL_RETENTION
                        .toDays(),
                )
        return databaseAccess
            .read { db ->
                when (type) {
                    HealthDataType.WEIGHT -> db.weightDao().distinctDates()
                    HealthDataType.EXERCISE -> db.exerciseDao().distinctDates()
                    HealthDataType.SLEEP -> db.sleepDao().distinctDates()
                    HealthDataType.HEART_RATE -> db.heartRateDao().distinctDates()
                    HealthDataType.STEPS, HealthDataType.CALORIES -> emptyList()
                }
            }.filter { day -> type != HealthDataType.HEART_RATE || !day.isBefore(oldest) }
    }

    private companion object {
        const val DAYS_PER_PASS = 30
    }
}
