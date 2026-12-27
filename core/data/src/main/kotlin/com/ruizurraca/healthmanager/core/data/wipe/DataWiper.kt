package com.ruizurraca.healthmanager.core.data.wipe

import android.util.Log
import androidx.room3.withWriteTransaction
import com.ruizurraca.healthmanager.core.data.sync.SyncCoordinator
import com.ruizurraca.healthmanager.core.data.work.ReminderScheduler
import com.ruizurraca.healthmanager.core.data.work.RetentionScheduler
import com.ruizurraca.healthmanager.core.data.work.SyncScheduler
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.domain.repository.DataLifecycleRepository
import com.ruizurraca.healthmanager.core.domain.repository.FullHistoryStore
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.repository.WipeResult
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.CancellationException

/**
 * Deletes everything the app stored. Four separate stores — Room, Preferences DataStore and three
 * WorkManager families — so the sequence is an order, not a transaction: there is no fabricated
 * rollback, and each failure leaves exactly what the steps before it wrote.
 *
 * The run takes the coordinator's mutex first, so an in-flight sync finishes before the tables are
 * dropped instead of writing into a half-emptied database.
 *
 * It never revokes Health Connect permissions, never touches the grants, and never deletes the
 * database file or rotates its key: the user asked to forget their data, not to lose access to it.
 */
class DataWiper
    @javax.inject.Inject
    constructor(
        private val coordinator: SyncCoordinator,
        private val databaseAccess: DatabaseAccess,
        private val settings: SettingsRepository,
        private val syncScheduler: SyncScheduler,
        private val reminderScheduler: ReminderScheduler,
        private val retentionScheduler: RetentionScheduler,
        private val fullHistory: FullHistoryStore,
        private val recentReads: com.ruizurraca.healthmanager.core.domain.repository.RecentReadStore,
    ) : DataLifecycleRepository {
        private companion object {
            const val TAG = "DataWiper"
        }

        override suspend fun wipeAllLocalData(): WipeResult =
            try {
                coordinator.runExclusive {
                    databaseAccess.write { it.clearAllTables() }
                    settings.resetToDefaults()
                    // Retention is cancelled too, even though it normally runs without the background
                    // permission: leaving it scheduled would re-derive buckets from a database the user
                    // just emptied.
                    syncScheduler.cancel()
                    reminderScheduler.cancel()
                    retentionScheduler.cancel()
                }
                WipeResult.SUCCESS
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: java.io.IOException) {
                // The throwable goes to the log, never its message alone: a path could describe
                // what the user was storing, and the log must not carry health data.
                Log.w(TAG, "wipe failed at the storage stage", error)
                WipeResult.FAILURE
            } catch (error: IllegalStateException) {
                Log.w(TAG, "wipe failed at the settings or scheduler stage", error)
                WipeResult.FAILURE
            } catch (error: android.database.sqlite.SQLiteException) {
                // The class only: the message can name a table, and a wipe that failed halfway must
                // report a failure rather than crash the settings screen.
                Log.w(TAG, "wipe failed: ${error::class.java.simpleName}")
                WipeResult.FAILURE
            }

        /**
         * Deletes one type, and only that type: `source_priority`, the other types, permissions, the key
         * and (except for the cleared prompt) the settings survive. Its own rows, its dirty days and its
         * `sync_state` go in one transaction, so a later grant re-runs a full initial import.
         */
        override suspend fun deleteLocalData(type: HealthDataType) {
            coordinator.runExclusive {
                databaseAccess.write { db ->
                    db.withWriteTransaction {
                        when (type) {
                            HealthDataType.STEPS -> {
                                db.typeWipeDao().clearStepsRecords()
                                db.typeWipeDao().clearDailySteps()
                                db.typeWipeDao().clearHourlySteps()
                            }

                            HealthDataType.CALORIES -> {
                                db.typeWipeDao().clearCaloriesRecords()
                                db.typeWipeDao().clearDailyCalories()
                                db.typeWipeDao().clearHourlyCalories()
                            }

                            HealthDataType.EXERCISE -> db.typeWipeDao().clearExercise()
                            HealthDataType.SLEEP -> db.typeWipeDao().clearSleep()
                            HealthDataType.WEIGHT -> db.typeWipeDao().clearWeight()
                            HealthDataType.HEART_RATE -> {
                                db.typeWipeDao().clearHeartRateSeries()
                                db.typeWipeDao().clearHeartRateBuckets()
                                db.typeWipeDao().clearDailyHeartRate()
                                db.typeWipeDao().clearRestingHeartRate()
                            }
                        }
                        db.dirtyDayDao().clear(type)
                        db.syncStateDao().delete(type)
                    }
                }
                fullHistory.removeFullHistoryType(type)
                // A wiped type must not look as if its previous 30 days were read today (ADR-031).
                recentReads.clear(type)
                // The backfill is one-shot: without this a later grant never refills the hourly rows.
                if (type == HealthDataType.STEPS || type == HealthDataType.CALORIES) {
                    settings.setHourlyBackfillCursor(type, null)
                    settings.setHourlyBackfillDone(false)
                }
            }
        }
    }
