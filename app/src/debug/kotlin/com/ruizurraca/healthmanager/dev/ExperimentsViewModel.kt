package com.ruizurraca.healthmanager.dev

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.HealthPermissions
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

/**
 * Drives the experiment screen. Every line it writes is a count, a type name, an exception class
 * name or a boolean: never a value, an id, a date, a changes token or a page token.
 */
@HiltViewModel
class ExperimentsViewModel
    @Inject
    constructor(
        private val dataSource: HealthConnectDataSource,
        private val faults: DebugFaultController,
        private val stateEditor: DebugSyncStateEditor,
        private val engine: com.ruizurraca.healthmanager.core.data.sync.SyncEngine,
        private val stateStore: com.ruizurraca.healthmanager.core.data.sync.SyncStateStore,
        private val clock: Clock,
        private val database: com.ruizurraca.healthmanager.core.database.HealthDatabase,
    ) : ViewModel() {
        private val _log = MutableStateFlow<List<String>>(emptyList())
        val log: StateFlow<List<String>> = _log

        /** Held in memory only; the screen shows booleans, never the token itself. */
        private var stepsToken: String? = null

        private fun append(line: String) {
            _log.value = _log.value + line
        }

        private fun run(
            label: String,
            block: suspend () -> String,
        ) {
            viewModelScope.launch {
                val line =
                    try {
                        "$label: ${block()}"
                    } catch (t: Throwable) {
                        if (t is kotlinx.coroutines.CancellationException) throw t
                        // A bench that swallows the message cannot diagnose anything: the type plus
                        // the message, never the stack, and only in the debug-only screen.
                        val detail = t.message?.take(180)?.replace('\n', ' ')
                        "$label: ${t::class.java.simpleName}" + (detail?.let { " — $it" } ?: "")
                    }
                append(line)
            }
        }

        fun showGranted() =
            run("granted") {
                val granted = dataSource.grantedPermissions()
                "${granted.size} of ${HealthPermissions.all().size}"
            }

        fun availability() =
            run("availability") {
                dataSource.availability().toString()
            }

        fun tokenSteps() =
            run("token steps") {
                val token = dataSource.changesToken(HealthDataType.STEPS, setOf(HcRecordClass.STEPS))
                val hadOne = stepsToken != null
                stepsToken = token
                "present=true changed=${hadOne && token != stepsToken}"
            }

        fun changes() =
            run("changes") {
                val token = stepsToken ?: return@run "no token yet"
                if (faults.consumeTokenInvalidation()) return@run "invalidation armed for next call (no call made)"
                val page = dataSource.changes(HealthDataType.STEPS, token)
                stepsToken = page.nextToken
                "upserts=${page.upserts.size} deletions=${page.deletedIds.size} " +
                    "hasMore=${page.hasMore} expired=${page.tokenExpired}"
            }

        fun readStepsLast30Days() =
            run("read 30d") {
                val page = dataSource.read(HealthDataType.STEPS, window(30), null, setOf(HcRecordClass.STEPS))
                "records=${page.records.size}"
            }

        fun readStepsLast60Days() =
            run("read 60d") {
                val page = dataSource.read(HealthDataType.STEPS, window(60), null, setOf(HcRecordClass.STEPS))
                "records=${page.records.size}"
            }

        fun aggregateStepsLast7Days() =
            run("aggregate 7d") {
                val today = LocalDate.now(clock)
                val buckets =
                    dataSource.aggregateDaily(
                        HealthDataType.STEPS,
                        today.minusDays(6)..today,
                        setOf(HcRecordClass.STEPS),
                    )
                "buckets=${buckets.size}"
            }

        fun requestPermissions(): Set<String> = HealthPermissions.all()

        fun recordGranted(granted: Set<String>) {
            append("granted result: ${granted.size} of ${HealthPermissions.all().size}")
        }

        /**
         * V-04a: schedules a background read 15 s out so the tester can press Home. The exception, if any,
         * is reported by class name only.
         */
        fun readInBackgroundAfter15s() {
            viewModelScope.launch {
                append("read in 15s: scheduled; press Home now")
                delay(15_000)
                val outcome =
                    runCatching {
                        dataSource.read(HealthDataType.STEPS, window(1), null, setOf(HcRecordClass.STEPS))
                    }
                outcome.exceptionOrNull()?.let { append("read in 15s: ${it::class.java.name}") }
                    ?: append("read in 15s: no exception")
            }
        }

        /**
         * V-04b: bounded quota probe. Stops at the first exception; never raises the bound silently.
         */
        fun quotaLoop() {
            viewModelScope.launch {
                val today = LocalDate.now(clock)
                for (call in 1..QUOTA_LOOP_BOUND) {
                    val outcome =
                        runCatching {
                            dataSource.aggregateDaily(
                                HealthDataType.STEPS,
                                today..today,
                                setOf(HcRecordClass.STEPS),
                            )
                        }
                    val error = outcome.exceptionOrNull()
                    if (error != null) {
                        append("quota loop: failed after $call calls: ${error::class.java.name}")
                        return@launch
                    }
                }
                append("quota loop: $QUOTA_LOOP_BOUND calls, no exception")
            }
        }

        /**
         * The canonical report as one debug line: what ran with its counts, what was skipped and why,
         * and what failed. It is a debug surface, so it names types and counts only, never values.
         */
        private fun summary(report: com.ruizurraca.healthmanager.core.model.SyncReport): String {
            val synced =
                report.results.filterValues {
                    it is com.ruizurraca.healthmanager.core.model.TypeSyncResult.Synced
                }
            val skipped =
                report.results.filterValues {
                    it is com.ruizurraca.healthmanager.core.model.TypeSyncResult.Skipped
                }
            val failed =
                report.results.filterValues {
                    it is com.ruizurraca.healthmanager.core.model.TypeSyncResult.Failed
                }
            return "synced=${synced.keys.map { it.name }.sorted()} " +
                "skipped=${skipped.keys.map { it.name }.sorted()} " +
                "failed=${failed.keys.map { it.name }.sorted()}"
        }

        /** P5-12: runs the real engine once and reports counts only. */
        fun syncStepsNow() =
            run("sync steps") {
                val report = engine.syncAll("manual")
                summary(report)
            }

        /** P5-05: calories go through the same engine; the button only changes the trigger. */
        fun syncCalories() =
            run("sync calories") {
                val report = engine.syncAll("manual")
                summary(report)
            }

        fun showCaloriesState() =
            run("calories state") {
                val state = stateStore.get(HealthDataType.CALORIES)
                val local = database.caloriesDao().countRecords()
                val days =
                    database.caloriesDao().observeDailySnapshot(
                        listOf(
                            LocalDate.now(clock).minusDays(30),
                            LocalDate.now(clock),
                        ),
                    )
                val withTotal = days.count { it.totalKcal != null }
                val withActive = days.count { it.activeKcal != null }
                "tokenPresent=${state?.changesToken != null} lastSuccess=${state?.lastSuccessAtEpochMs != null} " +
                    "failures=${state?.consecutiveFailures ?: 0} localRecords=$local " +
                    "dailyRows=${days.size} withTotal=$withTotal withActive=$withActive"
            }

        /** P5-12: the stored state, as booleans and counts; never the token text. */
        fun showState() =
            run("state") {
                val state = stateStore.get(HealthDataType.STEPS)
                // The remote read needs the permission; the local counts are exactly what must still
                // be readable after a revoke, so a failed read is reported as unknown, not as a crash.
                val remote =
                    runCatching {
                        dataSource.read(HealthDataType.STEPS, window(30), null, setOf(HcRecordClass.STEPS)).records.size
                    }.getOrNull()
                // Local counts, not remote ones: idempotence is a property of the local tables.
                val local = database.stepsDao().countRecords()
                val dailyRows =
                    database.stepsDao().countDaily(
                        window(30).start.atZone(clock.zone).toLocalDate(),
                        LocalDate.now(clock),
                    )
                val remoteLabel = remote?.toString() ?: "denied"
                "tokenPresent=${state?.changesToken != null} lastSuccess=${state?.lastSuccessAtEpochMs != null} " +
                    "failures=${state?.consecutiveFailures ?: 0} remote30=$remoteLabel localRecords=$local " +
                    "dailyRows=$dailyRows"
            }

        /** P5-12: wipes the local steps cache so the next run is an initial sync again. */
        fun wipeLocalSteps() =
            run("wipe steps") {
                stateStore.clear(HealthDataType.STEPS)
                "steps state cleared"
            }

        fun armSyncFailure() {
            faults.armSyncFailure()
            append("armed: next sync IOException")
        }

        fun armTokenInvalidation() {
            faults.armTokenInvalidation()
            append("armed: steps token invalidation")
        }

        fun setLastSuccess25DaysAgo() =
            run("age state") {
                stateEditor.setLastSuccessDaysAgo(HealthDataType.STEPS, 25, clock.instant())
                "steps lastSuccessAt set 25d ago"
            }

        fun resetOverrides() {
            faults.reset()
            append("overrides reset")
        }

        fun faultSnapshot(): String = faults.snapshot()

        private fun window(days: Long): TimeWindow {
            val end = clock.instant()
            return TimeWindow(start = end.minusSeconds(days * SECONDS_PER_DAY), end = end)
        }

        private companion object {
            /** P4-08 V-04b: the bound is fixed by the protocol; do not raise it without asking. */
            const val QUOTA_LOOP_BOUND = 5_000
            const val SECONDS_PER_DAY = 86_400L
        }
    }
