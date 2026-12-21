package com.ruizurraca.healthmanager.core.database.dao

import androidx.room3.Room
import androidx.sqlite.driver.AndroidSQLiteDriver
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.entity.HourlyCaloriesEntity
import com.ruizurraca.healthmanager.core.database.entity.HourlyStepsEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The hourly table contract: keyed by (date, hour), nullable calories, and deletes scoped to a date. */
@RunWith(RobolectricTestRunner::class)
class HourlyDaoTest {
    private lateinit var database: HealthDatabase
    private lateinit var dao: HourlyDao

    private val day = LocalDate.of(2026, 12, 15)
    private val nextDay = day.plusDays(1)

    @Before
    fun setUp() {
        database =
            Room
                .inMemoryDatabaseBuilder<HealthDatabase>()
                .setDriver(AndroidSQLiteDriver())
                .allowMainThreadQueries()
                .build()
        dao = database.hourlyDao()
    }

    @After
    fun tearDown() = database.close()

    private fun steps(
        hour: Int,
        total: Long,
        date: LocalDate = day,
    ) = HourlyStepsEntity(
        bucketStartEpochMs = date.atTime(hour, 0).toInstant(java.time.ZoneOffset.UTC).toEpochMilli(),
        localDate = date,
        hour = hour,
        utcOffsetSeconds = 0,
        total = total,
        computedAtEpochMs = 1,
    )

    @Test
    fun `given rows on two hours when observing the day then they come back in hour order`() =
        runTest {
            dao.upsertSteps(listOf(steps(9, 800), steps(0, 120), steps(23, 40)))

            val rows = dao.observeStepsOn(day).first()

            assertEquals(listOf(0, 9, 23), rows.map { it.hour })
        }

    @Test
    fun `given the same date and hour twice when upserting then the row is replaced not duplicated`() =
        runTest {
            dao.upsertSteps(listOf(steps(9, 800)))
            dao.upsertSteps(listOf(steps(9, 1200)))

            val rows = dao.observeStepsOn(day).first()

            assertEquals(1, rows.size)
            assertEquals(1200L, rows.single().total)
        }

    @Test
    fun `given a real zero hour then it is stored as a zero and not dropped`() =
        runTest {
            dao.upsertSteps(listOf(steps(9, 0)))

            assertEquals(listOf(0L), dao.observeStepsOn(day).first().map { it.total })
        }

    @Test
    fun `given calories with only an active value then total is null and active is present`() =
        runTest {
            dao.upsertCalories(
                listOf(
                    HourlyCaloriesEntity(
                        bucketStartEpochMs =
                            day.atTime(13, 0).toInstant(java.time.ZoneOffset.UTC).toEpochMilli(),
                        localDate = day,
                        hour = 13,
                        utcOffsetSeconds = 0,
                        totalKcal = null,
                        activeKcal = 45.0,
                        computedAtEpochMs = 1,
                    ),
                ),
            )

            val row = dao.observeCalories(day, day).first().single()

            assertNull(row.totalKcal)
            assertEquals(45.0, row.activeKcal)
        }

    @Test
    fun `given rows on three dates when deleting one date then only that date disappears`() =
        runTest {
            val dates = listOf(day.minusDays(1), day, nextDay)
            dao.upsertSteps(dates.map { steps(5, 10, it) })

            dao.deleteSteps(listOf(day))

            val remaining =
                dao
                    .observeSteps(dates.min(), dates.max())
                    .first()
                    .map { it.localDate }
                    .distinct()
            assertEquals(setOf(day.minusDays(1), nextDay), remaining.toSet())
        }

    @Test
    fun `given a range when observing then only the dates inside it are returned`() =
        runTest {
            dao.upsertSteps(listOf(steps(1, 1, day.minusDays(5)), steps(1, 1, day), steps(1, 1, nextDay)))

            val rows = dao.observeSteps(day, nextDay).first()

            assertEquals(2, rows.size)
            assertTrue(rows.none { it.localDate == day.minusDays(5) })
        }

    @Test
    fun `given no rows then the counts are zero`() =
        runTest {
            assertEquals(0, dao.countSteps())
            assertEquals(0, dao.countCalories())
        }
}
