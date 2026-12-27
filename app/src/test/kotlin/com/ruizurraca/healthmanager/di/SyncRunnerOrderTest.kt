package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.data.sync.SyncEngine
import com.ruizurraca.healthmanager.core.data.sync.SyncPasses
import com.ruizurraca.healthmanager.core.data.sync.TypeSyncer
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.TypeSyncResult
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals

/**
 * ADR-031's order is the whole point of the pass: every today read must happen before the first
 * import block of the first type, or the dashboard waits for the last type again.
 */
class SyncRunnerOrderTest {
    private val zone = ZoneId.of("UTC")
    private val now = Instant.parse("2026-12-15T12:00:00Z")

    private class OrderingSyncer(
        override val type: HealthDataType,
        private val events: MutableList<String>,
    ) : TypeSyncer {
        override val requiredPermissions: Set<String> = emptySet()

        override suspend fun sync(trigger: String): TypeSyncResult {
            events += "sync:$type"
            return TypeSyncResult.Synced(upserted = 0, deleted = 0, daysRecomputed = 0)
        }

        override suspend fun readWindow(window: TimeWindow) {
            events += "read:$type"
        }
    }

    @Test
    fun `given a run when it starts then today is read before any import block`() =
        runTest {
            val events = mutableListOf<String>()
            val engine =
                SyncEngine(
                    syncers =
                        listOf(
                            OrderingSyncer(HealthDataType.STEPS, events),
                            OrderingSyncer(HealthDataType.SLEEP, events),
                        ),
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                    permissions = { emptySet() },
                    availability = { true },
                )
            val passes =
                SyncPasses(
                    engine = engine,
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                    zone = { zone },
                    recentReads =
                        com.ruizurraca.healthmanager.core.testing.fakes
                            .FakeRecentReadStore(),
                    syncState =
                        com.ruizurraca.healthmanager.core.data.sync
                            .SyncStateStore(neverAccess()),
                    historyGranted = { false },
                )

            passes.today()
            engine.syncAll("manual")

            val firstSync = events.indexOfFirst { it.startsWith("sync:") }
            val lastRead = events.indexOfLast { it.startsWith("read:") }
            assertEquals(listOf("read:STEPS", "read:SLEEP", "sync:STEPS", "sync:SLEEP"), events)
            assertTrue(lastRead < firstSync, events.toString())
        }

    private fun neverAccess() =
        object : com.ruizurraca.healthmanager.core.database.access.DatabaseAccess {
            override suspend fun <T> read(
                block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
            ): T = throw UnsupportedOperationException("no database in this test")

            override suspend fun <T> write(
                block: suspend (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> T,
            ): T = throw UnsupportedOperationException("no database in this test")

            override fun <T> observe(
                query: (com.ruizurraca.healthmanager.core.database.HealthDatabase) -> kotlinx.coroutines.flow.Flow<T>,
            ): kotlinx.coroutines.flow.Flow<T> = throw UnsupportedOperationException("no database in this test")
        }

    private fun assertTrue(
        condition: Boolean,
        message: String,
    ) = kotlin.test.assertTrue(condition, message)
}
