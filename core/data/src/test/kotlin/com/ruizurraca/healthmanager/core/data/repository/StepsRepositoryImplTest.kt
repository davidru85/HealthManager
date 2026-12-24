package com.ruizurraca.healthmanager.core.data.repository

import androidx.sqlite.driver.AndroidSQLiteDriver
import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import com.ruizurraca.healthmanager.core.database.entity.SleepSessionEntity
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class StepsRepositoryImplTest {
    private val day13 = LocalDate.of(2026, 12, 13)
    private val day15 = LocalDate.of(2026, 12, 15)

    private fun database(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun repository(
        db: HealthDatabase,
        scheduler: kotlinx.coroutines.test.TestCoroutineScheduler,
    ): StepsRepositoryImpl =
        StepsRepositoryImpl(LazyDatabaseAccess(DatabaseOpener { db }), StandardTestDispatcher(scheduler))

    @Test
    fun `given rows in and out of range when observing then only the range is mapped`() =
        runTest {
            val db = database()
            db.stepsDao().upsertDaily(
                listOf(
                    DailyStepsEntity(day13, 10, 1),
                    DailyStepsEntity(day15, 30, 2),
                    DailyStepsEntity(LocalDate.of(2026, 12, 20), 99, 3),
                ),
            )

            repository(db, testScheduler).observeDaily(day13..day15).test {
                val days = awaitItem()
                assertEquals(listOf(day13, day15), days.map { it.date })
                assertEquals(30, days.last().total)
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given no rows then nothing is emitted as zero`() =
        runTest {
            val db = database()

            repository(db, testScheduler).observeDaily(day13..day15).test {
                assertEquals(emptyList(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given the same data written twice then no duplicate emission`() =
        runTest {
            val db = database()
            val repository = repository(db, testScheduler)

            repository.observeDaily(day13..day15).test {
                assertEquals(emptyList(), awaitItem())
                db.stepsDao().upsertDaily(listOf(DailyStepsEntity(day13, 10, 1)))
                assertEquals(1, awaitItem().size)
                db.stepsDao().upsertDaily(listOf(DailyStepsEntity(day13, 10, 1)))
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given an unrelated table changes then the steps flow does not re-emit`() =
        runTest {
            val db = database()
            val repository = repository(db, testScheduler)

            repository.observeDaily(day13..day15).test {
                assertEquals(emptyList(), awaitItem())
                db.stepsDao().upsertDaily(listOf(DailyStepsEntity(day13, 10, 1)))
                assertEquals(1, awaitItem().size)

                // A write to another type must not wake this card: each DAO has its own focused flow.
                db.sleepDao().upsertSessions(
                    listOf(
                        SleepSessionEntity(
                            hcId = "s1",
                            startEpochMs = 1,
                            startOffsetSeconds = 0,
                            endEpochMs = 2,
                            endOffsetSeconds = 0,
                            title = null,
                            originPackage = "com.test",
                            lastModifiedEpochMs = 1,
                            wakeDate = day13,
                            duplicateOf = null,
                        ),
                    ),
                )
                expectNoEvents()
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given a mapped emission then the mapping ran on the injected dispatcher`() =
        runTest {
            val db = database()
            val used =
                java.util.concurrent.atomic
                    .AtomicInteger()
            val recording =
                object : kotlinx.coroutines.CoroutineDispatcher() {
                    override fun dispatch(
                        context: kotlin.coroutines.CoroutineContext,
                        block: Runnable,
                    ) {
                        used.incrementAndGet()
                        // Run immediately so the assertion is about the call, not about scheduling.
                        block.run()
                    }
                }
            val repository = StepsRepositoryImpl(LazyDatabaseAccess(DatabaseOpener { db }), recording)

            repository.observeDaily(day13..day15).test {
                awaitItem()
                cancelAndIgnoreRemainingEvents()
            }

            // `flowOn(default)` must be the injected dispatcher, never Dispatchers.IO read statically.
            assertTrue(used.get() > 0)
            db.close()
        }
}
