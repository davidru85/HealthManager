package com.ruizurraca.healthmanager.core.data.sync.weight

import android.database.sqlite.SQLiteFullException
import android.os.RemoteException
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.data.sync.readAll
import com.ruizurraca.healthmanager.core.database.model.CursorUpdate
import com.ruizurraca.healthmanager.core.database.model.WeightChangePage
import com.ruizurraca.healthmanager.core.domain.sync.ImportPlanner
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant

/**
 * Weight sync. There is no aggregate: the rows are the samples, and duplicates are flagged rather
 * than dropped, so a priority change can promote one later without re-reading Health Connect.
 */
class WeightSyncer(
    private val dataSource: HealthConnectDataSource,
    private val store: SyncStateStore,
    private val applyPage: suspend (WeightChangePage, CursorUpdate?) -> Set<java.time.LocalDate>,
    private val resolveDuplicates: suspend (Set<java.time.LocalDate>) -> Unit,
    private val mapper: SyncExceptionMapper,
    private val clock: Clock,
    private val zone: () -> java.time.ZoneId = { clock.zone },
    private val historyRange: suspend () -> Duration = { DEFAULT_HISTORY },
    private val historyGranted: suspend () -> Boolean = { false },
) : TypeSyncer {
    override val type: HealthDataType = HealthDataType.WEIGHT

    override val requiredPermissions: Set<String> = setOf(PERMISSION_READ_WEIGHT)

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
        val classes = setOf(HcRecordClass.WEIGHT)
        val token = dataSource.changesToken(type, classes)
        val now = clock.instant()
        val range = effectiveWindow(historyRange(), historyGranted())
        val windowEnd = now
        val windowStart = windowEnd.minus(range)
        val total = ImportPlanner.totalBlocks(range)

        val stored = store.get(type)
        val resumedStart = stored?.importWindowStartEpochMs?.let { Instant.ofEpochMilli(it) } ?: windowStart
        val resumedEnd = stored?.importWindowEndEpochMs?.let { Instant.ofEpochMilli(it) } ?: windowEnd
        val resumedTotal = stored?.importTotalBlocks ?: total
        val completed = stored?.importCompletedBlocks ?: 0

        val dirty = mutableSetOf<java.time.LocalDate>()
        ImportPlanner.remaining(resumedStart, resumedEnd, completed, resumedTotal).forEachIndexed { offset, block ->
            dataSource.readAll(type, TimeWindow(block.start, block.end), classes) { page ->
                val isLast = page.nextPageToken == null
                dirty +=
                    applyPage(
                        WeightPageMapping.toChangePage(
                            page = page,
                            type = type,
                            nextToken = token,
                            now = now,
                            zone = zone(),
                            recordClasses = classes.map { it.name }.toSet(),
                        ),
                        // Only the final page advances the cursor.
                        if (isLast) {
                            CursorUpdate(
                                cursorStart = block.end,
                                windowStart = resumedStart,
                                windowEnd = resumedEnd,
                                completedBlocks = completed + offset + 1,
                                totalBlocks = resumedTotal,
                            )
                        } else {
                            null
                        },
                    )
            }
        }
        resolveAndDrain(dirty.toList())
        store.markInitialCompleted(type, clock.instant())
    }

    private suspend fun incremental() {
        val token = store.get(type)?.changesToken ?: return
        val classes = setOf(HcRecordClass.WEIGHT)
        var current = token
        var more = true
        val dirty = mutableSetOf<java.time.LocalDate>()
        while (more) {
            val page = dataSource.changes(type, current)
            dirty +=
                applyPage(
                    WeightPageMapping.changesToPage(
                        page = page,
                        type = type,
                        now = clock.instant(),
                        zone = zone(),
                        recordClasses = classes.map { it.name }.toSet(),
                    ),
                    null,
                )
            current = page.nextToken
            more = page.hasMore
        }
        resolveAndDrain(dirty.toList())
    }

    private suspend fun resolveAndDrain(pending: List<java.time.LocalDate>) {
        val queued = store.pendingDirtyDays(type)
        val days = (pending + queued).toSet()
        if (days.isNotEmpty()) {
            resolveDuplicates(days)
            store.clearDirtyDays(type, days.sorted())
        }
    }

    companion object {
        const val PERMISSION_READ_WEIGHT: String = "android.permission.health.READ_WEIGHT"

        private val DEFAULT_HISTORY: Duration = Duration.ofDays(30)

        /** The configured range, capped at 30 days only when history is not granted. */
        fun effectiveWindow(
            configured: Duration,
            historyGranted: Boolean,
        ): Duration = if (historyGranted) configured else minOf(configured, DEFAULT_HISTORY)
    }
}
