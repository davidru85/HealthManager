package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEmpty
import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseSyncer
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcChangesPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcExerciseRecord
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
import java.time.LocalDate
import java.time.ZoneOffset

/** The token asks for the exercise class, the import runs, and the dirty days reach the resolver. */
@RunWith(RobolectricTestRunner::class)
class ExerciseSyncerTest {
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

    private fun session() =
        HcExerciseRecord(
            id = "e1",
            lastModified = Instant.parse("2026-12-14T09:00:00Z"),
            originPackage = "com.watch",
            start = Instant.parse("2026-12-14T08:00:00Z"),
            startOffsetSeconds = 0,
            end = Instant.parse("2026-12-14T09:00:00Z"),
            endOffsetSeconds = 0,
            exerciseTypeCode = 56,
            title = "Run",
            notes = null,
        )

    private class Source(
        private val records: List<com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord> = emptyList(),
        private val changes: HcChangesPage? = null,
    ) : HealthConnectDataSource by FailingSource() {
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
            return HcRecordsPage(records, null)
        }

        override suspend fun changes(
            type: HealthDataType,
            token: String,
        ): HcChangesPage = changes ?: HcChangesPage(emptyList(), emptyList(), "t2", false, false)
    }

    @Test
    fun `given exercise then the token asks for the exercise class`() =
        runTest {
            val database = db()
            val source = Source()
            ExerciseSyncer(
                source,
                SyncStateStore(access(database)),
                applyPage = { _, _ -> applied() },
                resolveDuplicates = { },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(now, ZoneOffset.UTC),
            ).sync("manual")

            assertThat(source.tokenClasses.single()).isEqualTo(setOf(HcRecordClass.EXERCISE))
            database.close()
        }

    @Test
    fun `given an imported session then it reaches the applier with both spanned dates`() =
        runTest {
            val database = db()
            val applied = mutableListOf<Int>()
            ExerciseSyncer(
                Source(records = listOf(session())),
                SyncStateStore(access(database)),
                applyPage = { page, _ ->
                    applied += page.upserts.size
                    applied(*page.upserts.flatMap { listOf(it.localDateStart, it.localDateEnd) }.toTypedArray())
                },
                resolveDuplicates = { },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(now, ZoneOffset.UTC),
            ).sync("manual")

            assertThat(applied).isNotEmpty()
            assertThat(applied.last()).isEqualTo(1)
            database.close()
        }

    @Test
    fun `given a dirty day then the resolver receives it`() =
        runTest {
            val database = db()
            val resolved = mutableSetOf<LocalDate>()
            ExerciseSyncer(
                Source(),
                SyncStateStore(access(database)),
                applyPage = { _, _ -> applied(LocalDate.of(2026, 12, 14)) },
                resolveDuplicates = { resolved += it },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(now, ZoneOffset.UTC),
            ).sync("manual")

            assertThat(resolved).isEqualTo(setOf(LocalDate.of(2026, 12, 14)))
            database.close()
        }

    @Test
    fun `given a revoked permission then the state records it`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            val revoked =
                object : HealthConnectDataSource by FailingSource() {
                    override suspend fun changesToken(
                        type: HealthDataType,
                        recordClasses: Set<HcRecordClass>,
                    ): String = throw SecurityException("revoked")
                }
            ExerciseSyncer(
                revoked,
                store,
                applyPage = { _, _ -> applied() },
                resolveDuplicates = { },
                mapper = SyncExceptionMapper { },
                clock = Clock.fixed(now, ZoneOffset.UTC),
            ).let { runCatching { it.sync("manual") } }

            assertThat(store.get(HealthDataType.EXERCISE)?.permissionMissing).isEqualTo(true)
            database.close()
        }

    @Test
    fun `given an io failure then the state counts it`() =
        runTest {
            val database = db()
            val store = SyncStateStore(access(database))
            val failing =
                object : HealthConnectDataSource by FailingSource() {
                    override suspend fun changesToken(
                        type: HealthDataType,
                        recordClasses: Set<HcRecordClass>,
                    ): String = throw java.io.IOException("offline")
                }
            ExerciseSyncer(
                failing,
                store,
                applyPage = { _, _ -> applied() },
                resolveDuplicates = { },
                mapper = SyncExceptionMapper { com.ruizurraca.healthmanager.core.model.SyncFailure.Transient },
                clock = Clock.fixed(now, ZoneOffset.UTC),
            ).let { runCatching { it.sync("manual") } }

            assertThat(store.get(HealthDataType.EXERCISE)?.consecutiveFailures).isEqualTo(1)
            database.close()
        }
}
