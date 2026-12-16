package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEmpty
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** The syncer's order and its permission-driven class set, against a real state store. */
@RunWith(RobolectricTestRunner::class)
class CaloriesSyncerWiringTest {
    private val now = Instant.parse("2026-12-15T00:00:00Z")

    private fun db(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun access(database: HealthDatabase) =
        object : DatabaseAccess {
            override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

            override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

            override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
        }

    private class Source(
        private val changesPages: List<HcChangesPage> = emptyList(),
    ) : com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource by FailingSource() {
        val tokenClasses = mutableListOf<Set<HcRecordClass>>()
        var readCalls = 0

        override suspend fun changesToken(
            type: HealthDataType,
            recordClasses: Set<HcRecordClass>,
        ): String {
            tokenClasses += recordClasses
            return "token"
        }

        override suspend fun read(
            type: HealthDataType,
            window: TimeWindow,
            pageToken: String?,
            recordClasses: Set<HcRecordClass>,
        ): HcRecordsPage {
            readCalls += 1
            return HcRecordsPage(emptyList(), null)
        }

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): HcChangesPage = changesPages.firstOrNull() ?: HcChangesPage(emptyList(), emptyList(), "t2", false, false)
    }

    private fun syncer(
        database: HealthDatabase,
        source: Source,
        granted: Set<String>,
        applied: MutableList<Int> = mutableListOf(),
        drained: MutableList<List<java.time.LocalDate>> = mutableListOf(),
    ) = CaloriesSyncer(
        dataSource = source,
        store = SyncStateStore(access(database)),
        applyPage = { _, cursor ->
            cursor?.let { applied += it.completedBlocks }
            applied()
        },
        drainDays = {
            drained += it
            it.size
        },
        mapper = SyncExceptionMapper { },
        clock = Clock.fixed(now, ZoneOffset.UTC),
        grantedPermissions = { granted },
    )

    @Test
    fun `given only the total permission then the token asks for the total class only`() =
        runTest {
            val database = db()
            val source = Source()
            val syncer = syncer(database, source, setOf(CaloriesSyncer.PERMISSION_READ_TOTAL))

            syncer.sync("manual")

            assertThat(source.tokenClasses.single()).isEqualTo(setOf(HcRecordClass.CALORIES_TOTAL))
            database.close()
        }

    @Test
    fun `given both permissions then the token asks for both classes`() =
        runTest {
            val database = db()
            val source = Source()
            val syncer =
                syncer(
                    database,
                    source,
                    setOf(CaloriesSyncer.PERMISSION_READ_TOTAL, CaloriesSyncer.PERMISSION_READ_ACTIVE),
                )

            syncer.sync("manual")

            assertThat(source.tokenClasses.single())
                .isEqualTo(setOf(HcRecordClass.CALORIES_TOTAL, HcRecordClass.CALORIES_ACTIVE))
            database.close()
        }

    @Test
    fun `given a fresh state then the initial import runs its blocks`() =
        runTest {
            val database = db()
            val applied = mutableListOf<Int>()
            val syncer = syncer(database, Source(), setOf(CaloriesSyncer.PERMISSION_READ_TOTAL), applied = applied)

            syncer.sync("manual")

            assertThat(applied).isNotEmpty()
            assertThat(applied.last()).isEqualTo(applied.size)
            database.close()
        }

    @Test
    fun `given a stored token then the incremental path reads changes and drains its days`() =
        runTest {
            val database = db()
            val access = access(database)
            val store = SyncStateStore(access)
            store.markInitialCompleted(HealthDataType.CALORIES, now)
            database.syncStateDao().upsert(
                database.syncStateDao().get(HealthDataType.CALORIES)!!.copy(changesToken = "stored"),
            )
            val drained = mutableListOf<List<java.time.LocalDate>>()
            val syncer =
                CaloriesSyncer(
                    dataSource = Source(),
                    store = store,
                    applyPage = { _, _ -> applied(java.time.LocalDate.of(2026, 12, 14)) },
                    drainDays = {
                        drained += it
                        it.size
                    },
                    mapper = SyncExceptionMapper { },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                    grantedPermissions = { setOf(CaloriesSyncer.PERMISSION_READ_TOTAL) },
                )

            syncer.sync("manual")

            assertThat(drained.flatten()).isEqualTo(listOf(java.time.LocalDate.of(2026, 12, 14)))
            database.close()
        }

    @Test
    fun `given a revoked permission then the state records it instead of a generic failure`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            val syncer =
                CaloriesSyncer(
                    dataSource =
                        object : HealthConnectDataSource by FailingSource() {
                            override suspend fun changesToken(
                                type: HealthDataType,
                                recordClasses: Set<HcRecordClass>,
                            ): String = throw SecurityException("revoked")
                        },
                    store = store,
                    applyPage = { _, _ -> applied() },
                    drainDays = { dayCount(it) },
                    mapper = SyncExceptionMapper { },
                    clock = Clock.fixed(now, ZoneOffset.UTC),
                    grantedPermissions = { setOf(CaloriesSyncer.PERMISSION_READ_TOTAL) },
                )

            runCatching { syncer.sync("manual") }

            assertThat(store.get(HealthDataType.CALORIES)?.permissionMissing).isEqualTo(true)
            database.close()
        }
}
