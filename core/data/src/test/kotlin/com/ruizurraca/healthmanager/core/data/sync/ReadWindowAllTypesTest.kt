package com.ruizurraca.healthmanager.core.data.sync

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.data.sync.calories.CaloriesSyncer
import com.ruizurraca.healthmanager.core.data.sync.exercise.ExerciseSyncer
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateApplier
import com.ruizurraca.healthmanager.core.data.sync.heartrate.HeartRateSyncer
import com.ruizurraca.healthmanager.core.data.sync.sleep.SleepSyncer
import com.ruizurraca.healthmanager.core.data.sync.steps.StepsSyncer
import com.ruizurraca.healthmanager.core.data.sync.weight.WeightSyncer
import com.ruizurraca.healthmanager.core.database.CaloriesChangeApplier
import com.ruizurraca.healthmanager.core.database.ExerciseChangeApplier
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.database.SleepChangeApplier
import com.ruizurraca.healthmanager.core.database.StepsChangeApplier
import com.ruizurraca.healthmanager.core.database.WeightChangeApplier
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.healthconnect.HcAvailability
import com.ruizurraca.healthmanager.core.healthconnect.HealthConnectDataSource
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcCaloriesRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcExerciseRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcHeartRateSample
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordClass
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcRecordsPage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcSleepRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcSleepStage
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcStepsRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.HcWeightRecord
import com.ruizurraca.healthmanager.core.healthconnect.dto.TimeWindow
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SleepStageType
import com.ruizurraca.healthmanager.core.testing.TestDates
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.Clock
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.assertEquals

/**
 * ADR-031's read-only window read, once per syncer. What matters is identical everywhere: today's
 * record reaches Room, and the read leaves neither a changes token nor an import cursor behind beyond
 * the token it has to store when the type has none.
 */
@RunWith(RobolectricTestRunner::class)
class ReadWindowAllTypesTest {
    private val zone = ZoneId.of("UTC")
    private val clock = Clock.fixed(TestDates.NOW, ZoneOffset.UTC)
    private val window = TimeWindow(TestDates.TODAY.atStartOfDay(zone).toInstant(), TestDates.NOW)
    private val nowMs = TestDates.NOW.toEpochMilli()
    private val mapper = SyncExceptionMapper(SyncLogger { })

    private fun db(): HealthDatabase =
        Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun access(database: HealthDatabase) =
        object : DatabaseAccess {
            override suspend fun <T> read(block: suspend (HealthDatabase) -> T): T = block(database)

            override suspend fun <T> write(block: suspend (HealthDatabase) -> T): T = block(database)

            override fun <T> observe(query: (HealthDatabase) -> Flow<T>): Flow<T> = query(database)
        }

    /** One record of the class the caller asks for, dated today. */
    private fun source(record: HcRecord) =
        object : HealthConnectDataSource by FailingSource() {
            var reads = 0
            var tokens = 0

            override suspend fun availability() = HcAvailability.AVAILABLE

            override suspend fun grantedPermissions(): Set<String> = emptySet()

            override suspend fun changesToken(
                type: HealthDataType,
                recordClasses: Set<HcRecordClass>,
            ): String {
                tokens++
                return "fresh"
            }

            override suspend fun read(
                type: HealthDataType,
                window: TimeWindow,
                pageToken: String?,
                recordClasses: Set<HcRecordClass>,
            ): HcRecordsPage {
                reads++
                return HcRecordsPage(listOf(record), null)
            }
        }

    private fun start(n: Int = 9): java.time.Instant = TestDates.atDay(15, hour = n)

    private fun stepsRecord() =
        HcStepsRecord(
            id = "steps-1",
            lastModified = TestDates.NOW,
            originPackage = "com.test",
            start = start(),
            startOffsetSeconds = 0,
            end = start(10),
            endOffsetSeconds = 0,
            count = 1000,
        )

    @Test
    fun `given today's steps record when the window is read then it is stored`() =
        runTest {
            val database = db()
            try {
                val syncer =
                    StepsSyncer(
                        dataSource = source(stepsRecord()),
                        store = SyncStateStore(access(database)),
                        applyPage = { page, cursor ->
                            StepsChangeApplier(
                                RoomTransactionRunner(database),
                                database.stepsDao(),
                                database.dirtyDayDao(),
                                database.syncStateDao(),
                            ) { nowMs }.apply(page, cursor = cursor)
                        },
                        drainDays = { days ->
                            database.dirtyDayDao().remove(HealthDataType.STEPS, days)
                            days.size
                        },
                        mapper = mapper,
                        clock = clock,
                        zone = { zone },
                    )

                syncer.readWindow(window)

                assertEquals(1, database.stepsDao().countRecords())
            } finally {
                database.close()
            }
        }

    @Test
    fun `given today's calories record when the window is read then it is stored`() =
        runTest {
            val database = db()
            try {
                val record =
                    HcCaloriesRecord(
                        id = "calories-1",
                        lastModified = TestDates.NOW,
                        originPackage = "com.test",
                        start = start(),
                        startOffsetSeconds = 0,
                        end = start(10),
                        endOffsetSeconds = 0,
                        kcal = 300.0,
                        kind = com.ruizurraca.healthmanager.core.healthconnect.dto.CaloriesKind.TOTAL,
                    )
                val syncer =
                    CaloriesSyncer(
                        dataSource = source(record),
                        store = SyncStateStore(access(database)),
                        applyPage = { page, cursor ->
                            CaloriesChangeApplier(
                                RoomTransactionRunner(database),
                                database.caloriesDao(),
                                database.dirtyDayDao(),
                                database.syncStateDao(),
                            ) { nowMs }.apply(page, cursor = cursor)
                        },
                        drainDays = { days ->
                            database.dirtyDayDao().remove(HealthDataType.CALORIES, days)
                            days.size
                        },
                        mapper = mapper,
                        clock = clock,
                        zone = { zone },
                    )

                syncer.readWindow(window)

                assertEquals(1, database.caloriesDao().countRecords())
            } finally {
                database.close()
            }
        }

    @Test
    fun `given today's weight record when the window is read then it is stored`() =
        runTest {
            val database = db()
            try {
                val record =
                    HcWeightRecord(
                        id = "weight-1",
                        lastModified = TestDates.NOW,
                        originPackage = "com.test",
                        time = start(),
                        offsetSeconds = 0,
                        kg = 80.0,
                    )
                val syncer =
                    WeightSyncer(
                        dataSource = source(record),
                        store = SyncStateStore(access(database)),
                        applyPage = { page, cursor ->
                            WeightChangeApplier(
                                RoomTransactionRunner(database),
                                database.weightDao(),
                                database.dirtyDayDao(),
                                database.syncStateDao(),
                            ) { nowMs }.apply(page, cursor = cursor)
                        },
                        resolveDuplicates = { },
                        mapper = mapper,
                        clock = clock,
                        zone = { zone },
                    )

                syncer.readWindow(window)

                assertEquals(1, database.weightDao().countRecords())
            } finally {
                database.close()
            }
        }

    @Test
    fun `given today's sleep session when the window is read then it is stored`() =
        runTest {
            val database = db()
            try {
                val record =
                    HcSleepRecord(
                        id = "sleep-1",
                        lastModified = TestDates.NOW,
                        originPackage = "com.test",
                        start = TestDates.atDay(14, hour = 23),
                        startOffsetSeconds = 0,
                        end = TestDates.atDay(15, hour = 6),
                        endOffsetSeconds = 0,
                        title = null,
                        stages =
                            listOf(
                                HcSleepStage(
                                    start = TestDates.atDay(14, hour = 23),
                                    end = TestDates.atDay(15, hour = 6),
                                    type = SleepStageType.LIGHT,
                                ),
                            ),
                    )
                val syncer =
                    SleepSyncer(
                        dataSource = source(record),
                        store = SyncStateStore(access(database)),
                        applyPage = { page, cursor ->
                            SleepChangeApplier(
                                RoomTransactionRunner(database),
                                database.sleepDao(),
                                database.dirtyDayDao(),
                                database.syncStateDao(),
                            ) { nowMs }.apply(page, cursor = cursor)
                        },
                        resolveDuplicates = { },
                        mapper = mapper,
                        clock = clock,
                        zone = { zone },
                    )

                syncer.readWindow(window)

                assertEquals(1, database.sleepDao().countSessions())
            } finally {
                database.close()
            }
        }

    @Test
    fun `given today's exercise session when the window is read then it is stored`() =
        runTest {
            val database = db()
            try {
                val record =
                    HcExerciseRecord(
                        id = "exercise-1",
                        lastModified = TestDates.NOW,
                        originPackage = "com.test",
                        start = start(),
                        startOffsetSeconds = 0,
                        end = start(10),
                        endOffsetSeconds = 0,
                        exerciseTypeCode = 56,
                        title = null,
                        notes = null,
                    )
                val syncer =
                    ExerciseSyncer(
                        dataSource = source(record),
                        store = SyncStateStore(access(database)),
                        applyPage = { page, cursor ->
                            ExerciseChangeApplier(
                                RoomTransactionRunner(database),
                                database.exerciseDao(),
                                database.dirtyDayDao(),
                                database.syncStateDao(),
                            ) { nowMs }.apply(page, cursor = cursor)
                        },
                        resolveDuplicates = { },
                        mapper = mapper,
                        clock = clock,
                        zone = { zone },
                    )

                syncer.readWindow(window)

                assertEquals(1, database.exerciseDao().countRecords())
            } finally {
                database.close()
            }
        }

    @Test
    fun `given today's heart rate samples when the window is read then they are stored`() =
        runTest {
            val database = db()
            try {
                val record =
                    HcHeartRateRecord(
                        id = "hr-1",
                        lastModified = TestDates.NOW,
                        originPackage = "com.test",
                        start = start(),
                        startOffsetSeconds = 0,
                        end = start(10),
                        endOffsetSeconds = 0,
                        samples =
                            listOf(
                                HcHeartRateSample(start(), 60),
                                HcHeartRateSample(start(9).plusSeconds(60), 62),
                            ),
                    )
                val syncer =
                    HeartRateSyncer(
                        dataSource = source(record),
                        store = SyncStateStore(access(database)),
                        applySamples = { page ->
                            HeartRateApplier(
                                databaseAccess = access(database),
                                nowEpochMs = { nowMs },
                                zone = { zone },
                            ).apply(page)
                        },
                        resolveDays = { },
                        mapper = mapper,
                        clock = clock,
                    )

                syncer.readWindow(window)

                assertEquals(2, database.heartRateDao().countSamples())
            } finally {
                database.close()
            }
        }
}
