package com.ruizurraca.healthmanager.core.data.repository

import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseDuplicateResolver
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateDayResolver
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepDuplicateResolver
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightDuplicateResolver
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.time.LocalDate

/**
 * Re-runs the duplicate rules for a whole type after its source order changed.
 *
 * A reorder only rewrites ranks; every stored day was flagged under the old order, so the winners
 * have to be recomputed or the screen keeps showing the record the user just demoted. The pass runs
 * under the coordinator's exclusive lock, so it never interleaves with a sync writing the same rows.
 */
class SourcePriorityRecomputer(
    private val coordinator: SyncCoordinator,
    private val databaseAccess: DatabaseAccess,
    private val weightResolver: WeightDuplicateResolver,
    private val exerciseResolver: ExerciseDuplicateResolver,
    private val sleepResolver: SleepDuplicateResolver,
    private val heartRateResolver: HeartRateDayResolver,
) {
    suspend fun recompute(type: HealthDataType) {
        coordinator.runExclusive {
            // The four resolvers chunk their own queries; 30 days per call keeps each pass bounded.
            storedDays(type).chunked(DAYS_PER_PASS).forEach { days ->
                val requested = days.toSet()
                when (type) {
                    HealthDataType.WEIGHT -> weightResolver.resolve(requested)
                    HealthDataType.EXERCISE -> exerciseResolver.resolve(requested)
                    HealthDataType.SLEEP -> sleepResolver.resolve(requested)
                    HealthDataType.HEART_RATE -> heartRateResolver.resolve(requested)
                    HealthDataType.STEPS, HealthDataType.CALORIES -> Unit
                }
            }
        }
    }

    private suspend fun storedDays(type: HealthDataType): List<LocalDate> =
        databaseAccess.read { db ->
            when (type) {
                HealthDataType.WEIGHT -> db.weightDao().distinctDates()
                HealthDataType.EXERCISE -> db.exerciseDao().distinctDates()
                HealthDataType.SLEEP -> db.sleepDao().distinctDates()
                HealthDataType.HEART_RATE -> db.heartRateDao().distinctDates()
                HealthDataType.STEPS, HealthDataType.CALORIES -> emptyList()
            }
        }

    private companion object {
        const val DAYS_PER_PASS = 30
    }
}
