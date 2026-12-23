package com.ruizurraca.healthmanager.core.database.dao

import com.ruizurraca.healthmanager.core.database.TestDb
import com.ruizurraca.healthmanager.core.database.entity.CaloriesRecordEntity
import com.ruizurraca.healthmanager.core.database.entity.DailyCaloriesEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class CaloriesDaoTest : TestDb() {
    private val day13 = LocalDate.of(2026, 12, 13)

    private fun record(
        id: String,
        kind: String = "TOTAL",
        kcal: Double = 500.0,
        lastModified: Long = 5,
    ) = CaloriesRecordEntity(id, 100, 0, 200, 0, kcal, kind, "com.test.watch", lastModified, day13, day13)

    @Test
    fun `given the same id twice then the second values remain`() =
        runTest {
            val db = openDatabase()

            db.caloriesDao().upsertRecords(listOf(record("a", kcal = 100.0)))
            db.caloriesDao().upsertRecords(listOf(record("a", kcal = 200.0)))

            assertEquals(1, db.caloriesDao().countRecords())
            db.close()
        }

    @Test
    fun `given daily rows then the range is filtered and ordered`() =
        runTest {
            val db = openDatabase()
            db.caloriesDao().upsertDaily(
                listOf(
                    DailyCaloriesEntity(LocalDate.of(2026, 12, 15), 2000.0, 500.0, 1),
                    DailyCaloriesEntity(day13, 1900.0, null, 1),
                ),
            )

            val rows = db.caloriesDao().observeDaily(day13, day13).first()

            assertEquals(listOf(day13), rows.map { it.localDate })
            assertEquals(1900.0, rows.single().totalKcal)
            db.close()
        }

    @Test
    fun `given only active calories on a day then the total stays null`() =
        runTest {
            val db = openDatabase()
            db.caloriesDao().upsertDaily(listOf(DailyCaloriesEntity(day13, null, 480.0, 1)))

            val row =
                db
                    .caloriesDao()
                    .observeDaily(day13, day13)
                    .first()
                    .single()

            assertEquals(null, row.totalKcal)
            assertEquals(480.0, row.activeKcal)
            db.close()
        }

    @Test
    fun `given a window then a record it fully covers is listed`() =
        runTest {
            val db = openDatabase()
            // The row spans 100..200, so the window has to reach 200 to cover it (QA-017).
            db.caloriesDao().upsertRecords(listOf(record("a")))

            assertEquals(listOf("a"), db.caloriesDao().idsInWindow(50, 200))
            db.close()
        }

    @Test
    fun `given a window that only overlaps the record then it is not listed`() =
        runTest {
            val db = openDatabase()
            db.caloriesDao().upsertRecords(listOf(record("a")))

            // 100..200 sticks out past 150, so the re-read never saw its other half.
            assertEquals(emptyList(), db.caloriesDao().idsInWindow(50, 150))
            db.close()
        }
}
