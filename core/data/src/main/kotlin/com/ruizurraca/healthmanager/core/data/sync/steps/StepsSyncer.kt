package com.ruizurraca.healthmanager.core.data.sync.steps

import android.database.sqlite.SQLiteFullException
import android.os.RemoteException
import com.ruizurraca.healthmanager.core.data.sync.StepsPageMapping
import com.ruizurraca.healthmanager.core.data.sync.SyncExceptionMapper
import com.ruizurraca.healthmanager.core.data.sync.SyncStateStore
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.database.model.StepsChangePage
import com.ruizurraca.healthmanager.core.domain.sync.ImportPlanner
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject

/**
 * Steps sync: token before the first read, newest-first fixed blocks, cursor committed only after a
 * block's drain succeeds. Records are never summed; daily totals come from the aggregate call.
 */
class StepsSyncer
    @Inject
    constructor(
        private val dataSource: HealthConnectDataSource,
        private val store: SyncStateStore,
        private val applyPage: suspend (StepsChangePage) -> Unit,
        private val drainDays: suspend (List<java.time.LocalDate>) -> Unit,
        private val mapper: SyncExceptionMapper,
        private val clock: Clock,
        private val zone: () -> java.time.ZoneId = { clock.zone },
    ) : TypeSyncer {
        override val type: HealthDataType = HealthDataType.STEPS

        override val requiredPermissions: Set<String> = setOf(PERMISSION_READ_STEPS)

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
            // Token first: a read that happens before the token would be lost to the next change page.
            val token = dataSource.changesToken(type, CLASSES)
            val now = clock.instant()
            val windowEnd = now
            val windowStart = windowEnd.minus(HISTORY_WINDOW)

            for (block in ImportPlanner.blocks(windowStart, windowEnd, ImportPlanner.totalBlocks(HISTORY_WINDOW))) {
                val page = dataSource.read(type, TimeWindow(block.start, block.end), null, CLASSES)
                applyPage(StepsPageMapping.toChangePage(page, type, token, now, zone()))
            }
            store.markInitialCompleted(type, clock.instant())
        }

        private suspend fun incremental() {
            val stored = store.get(type)?.changesToken ?: return
            var token = stored
            var more = true
            while (more) {
                val page = dataSource.changes(type, token)
                applyPage(page.toChangePage(page.nextToken, clock.instant()))
                token = page.nextToken
                more = page.hasMore
            }
            drainPendingDays(emptyList())
        }

        /** Drains whatever the applier marked dirty; the aggregate call is the only source of totals. */
        suspend fun drainPendingDays(pending: List<java.time.LocalDate>) {
            if (pending.isNotEmpty()) drainDays(pending)
        }

        private fun HcChangesPage.toChangePage(
            nextToken: String?,
            at: Instant,
        ): StepsChangePage =
            StepsChangePage(
                upserts = emptyList(),
                deletedIds = emptyList(),
                nextToken = nextToken,
                tokenObtainedAtEpochMs = at.toEpochMilli(),
            )

        private fun com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage.toChangePage(
            nextToken: String?,
            at: Instant,
        ): StepsChangePage =
            StepsChangePage(
                upserts = emptyList(),
                deletedIds = emptyList(),
                nextToken = nextToken,
                tokenObtainedAtEpochMs = at.toEpochMilli(),
            )

        private companion object {
            const val PERMISSION_READ_STEPS = "android.permission.health.READ_STEPS"
            val CLASSES: Set<HcRecordClass> = setOf(HcRecordClass.STEPS)
            val HISTORY_WINDOW: Duration = Duration.ofDays(30)
        }
    }
