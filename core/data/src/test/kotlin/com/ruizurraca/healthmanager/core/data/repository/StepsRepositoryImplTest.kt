package com.ruizurraca.healthmanager.core.data.repository

import androidx.sqlite.driver.AndroidSQLiteDriver
import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseAccess
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class StepsRepositoryImplTest {
    private val day13 = LocalDate.of(2026, 12, 13)
    private val day15 = LocalDate.of(2026, 12, 15)

    private fun database(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    private fun repository(db: HealthDatabase): StepsRepositoryImpl =
        StepsRepositoryImpl(LazyDatabaseAccess(DatabaseOpener { db }), Dispatchers.Unconfined)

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

            repository(db).observeDaily(day13..day15).test {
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

            repository(db).observeDaily(day13..day15).test {
                assertEquals(emptyList(), awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given the same data written twice then no duplicate emission`() =
        runTest {
            val db = database()
            val repository = repository(db)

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
}
