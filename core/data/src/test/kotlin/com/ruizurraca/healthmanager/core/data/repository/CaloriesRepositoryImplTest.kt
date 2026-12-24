package com.ruizurraca.healthmanager.core.data.repository

import androidx.sqlite.driver.AndroidSQLiteDriver
import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.access.DatabaseOpener
import com.ruizurraca.healthmanager.core.database.access.LazyDatabaseAccess
import com.ruizurraca.healthmanager.core.database.entity.DailyCaloriesEntity
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@RunWith(RobolectricTestRunner::class)
class CaloriesRepositoryImplTest {
    private val day = LocalDate.of(2026, 12, 15)

    private fun database(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(AndroidSQLiteDriver())
            .build()

    @Test
    fun `given a day with only active calories then the domain keeps a null total`() =
        runTest {
            val db = database()
            db.caloriesDao().upsertDaily(listOf(DailyCaloriesEntity(day, null, 480.0, 1)))

            CaloriesRepositoryImpl(LazyDatabaseAccess(DatabaseOpener { db }), StandardTestDispatcher(testScheduler))
                .observeDaily(day..day)
                .test {
                    val row = awaitItem().single()
                    assertNull(row.totalKcal)
                    assertEquals(480.0, row.activeKcal)
                    cancelAndIgnoreRemainingEvents()
                }
            db.close()
        }

    @Test
    fun `given no rows then no zero rows are fabricated`() =
        runTest {
            val db = database()

            CaloriesRepositoryImpl(LazyDatabaseAccess(DatabaseOpener { db }), StandardTestDispatcher(testScheduler))
                .observeDaily(day..day)
                .test {
                    assertEquals(emptyList(), awaitItem())
                    cancelAndIgnoreRemainingEvents()
                }
            db.close()
        }
}
