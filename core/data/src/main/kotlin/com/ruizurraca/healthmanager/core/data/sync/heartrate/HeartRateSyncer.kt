package com.ruizurraca.healthmanager.core.data.sync.heartrate

import android.database.sqlite.SQLiteFullException
import android.os.RemoteException
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.readAll
import com.ruizurraca.healthmanager.core.domain.sync.ImportPlanner
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.io.IOException
import java.time.Clock
import java.time.Duration

/**
 * Heart-rate sync: the series header and its samples are stored as one block, then each dirty day
 * gets the per-minute dedup and its summary. Resting heart rate is a separate class.
 */
class HeartRateSyncer(
    private val dataSource: HealthConnectDataSource,
    private val store: SyncStateStore,
    private val applySamples: suspend (
        com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage,
    ) -> Set<java.time.LocalDate>,
    private val resolveDays: suspend (Set<java.time.LocalDate>) -> Unit,
    private val mapper: SyncExceptionMapper,
    private val clock: Clock,
    private val historyRange: suspend () -> Duration = { DEFAULT_HISTORY },
    private val historyGranted: suspend () -> Boolean = { false },
) : TypeSyncer {
    override val type: HealthDataType = HealthDataType.HEART_RATE

    override val requiredPermissions: Set<String> = setOf(PERMISSION_READ_HEART_RATE)

    override suspend fun sync(trigger: String) {
        try {
            val stored = store.get(type)
            if (stored?.initialSyncCompletedAtEpochMs == null) initialImport() else incremental()
            store.markSuccess(type, clock.instant())
        } catch (error: SecurityException) {
            store.markPermissionMissing(type, missing = true)
            throw error
        } catch (error: IOException) {
            store.markFailure(type, mapper.map(error))
            throw error
        } catch (error: RemoteException) {
            store.markFailure(type, mapper.map(error))
            throw error
        } catch (error: SQLiteFullException) {
            store.markFailure(type, mapper.map(error))
            throw error
        }
    }

    private suspend fun initialImport() {
        val classes = setOf(HcRecordClass.HEART_RATE, HcRecordClass.RESTING_HEART_RATE)
        dataSource.changesToken(type, classes)
        val range = effectiveWindow(historyRange(), historyGranted())
        val windowEnd = clock.instant()
        val windowStart = windowEnd.minus(range)

        val dirty = mutableSetOf<java.time.LocalDate>()
        ImportPlanner.blocks(windowStart, windowEnd, ImportPlanner.totalBlocks(range)).forEach { block ->
            // Every page of the block: the series and samples would otherwise stop at 1000.
            dataSource.readAll(type, TimeWindow(block.start, block.end), classes) { page ->
                dirty += applySamples(page)
            }
        }
        resolveAndClear(dirty)
        store.markInitialCompleted(type, clock.instant())
    }

    private suspend fun incremental() {
        val dirty = mutableSetOf<java.time.LocalDate>()
        // Changes carry ids only; the sample payload is re-read for the affected window on demand by
        // the day resolver, so here the dirty days come from what the applier reports.
        val page =
            dataSource.read(
                type,
                TimeWindow(clock.instant().minus(DAY), clock.instant()),
                null,
                setOf(HcRecordClass.HEART_RATE),
            )
        dirty += applySamples(page)
        resolveAndClear(dirty)
    }

    private suspend fun resolveAndClear(dirty: Set<java.time.LocalDate>) {
        val queued = store.pendingDirtyDays(type)
        val days = dirty + queued
        if (days.isNotEmpty()) {
            resolveDays(days)
            store.clearDirtyDays(type, days.sorted())
        }
    }

    companion object {
        const val PERMISSION_READ_HEART_RATE: String = "android.permission.health.READ_HEART_RATE"

        private val DAY: Duration = Duration.ofDays(1)
        private val DEFAULT_HISTORY: Duration = Duration.ofDays(30)

        fun effectiveWindow(
            configured: Duration,
            historyGranted: Boolean,
        ): Duration = if (historyGranted) configured else minOf(configured, DEFAULT_HISTORY)
    }
}
