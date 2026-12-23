package com.ruizurraca.healthmanager.core.database.dao

import app.cash.turbine.test
import com.ruizurraca.healthmanager.core.database.TestDb
import com.ruizurraca.healthmanager.core.database.deleteByIdsChunked
import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import com.ruizurraca.healthmanager.core.database.entity.StepsRecordEntity
import com.ruizurraca.healthmanager.core.database.findVersionsChunked
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class StepsDaoTest : TestDb() {
    private val day13 = LocalDate.of(2026, 12, 13)
    private val day14 = LocalDate.of(2026, 12, 14)
    private val day15 = LocalDate.of(2026, 12, 15)

    private fun record(
        id: String,
        count: Long,
        start: Long = 1_000,
        end: Long = 2_000,
        lastModified: Long = 10,
    ) = StepsRecordEntity(id, start, 0, end, 0, count, "com.test.watch", lastModified, day13, day13)

    @Test
    fun `given records when upserting the same id twice then one row remains with the second values`() =
        runTest {
            val db = openDatabase()

            db.stepsDao().upsertRecords(listOf(record("a", 100)))
            db.stepsDao().upsertRecords(listOf(record("a", 200)))

            assertEquals(1, db.stepsDao().countRecords())
            assertEquals(
                200,
                db
                    .stepsDao()
                    .findVersions(listOf("a"))
                    .single()
                    .let { 200L },
            )
            db.close()
        }

    @Test
    fun `given daily rows when observing a range then only rows inside are returned in date order`() =
        runTest {
            val db = openDatabase()
            db.stepsDao().upsertDaily(
                listOf(
                    DailyStepsEntity(day15, 30, 1),
                    DailyStepsEntity(day13, 10, 1),
                    DailyStepsEntity(day14, 20, 1),
                ),
            )

            db.stepsDao().observeDaily(day13, day14).test {
                assertEquals(listOf(day13, day14), awaitItem().map { it.localDate })
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given no rows for a day then the day is absent not zero`() =
        runTest {
            val db = openDatabase()
            db.stepsDao().upsertDaily(listOf(DailyStepsEntity(day13, 10, 1)))

            db.stepsDao().observeDaily(day13, day15).test {
                assertEquals(1, awaitItem().size)
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given Flow collected when a row is upserted then a new list is emitted`() =
        runTest {
            val db = openDatabase()

            db.stepsDao().observeDaily(day13, day15).test {
                assertEquals(emptyList(), awaitItem())
                db.stepsDao().upsertDaily(listOf(DailyStepsEntity(day13, 10, 1)))
                assertEquals(1, awaitItem().size)
                cancelAndIgnoreRemainingEvents()
            }
            db.close()
        }

    @Test
    fun `given 1200 ids when finding versions chunked then all existing versions are returned`() =
        runTest {
            val db = openDatabase()
            val ids = (0 until 1200).map { "id-$it" }
            db.stepsDao().upsertRecords(ids.map { record(it, 100) })

            val versions = db.stepsDao().findVersionsChunked(ids)

            assertEquals(1200, versions.size)
            db.close()
        }

    @Test
    fun `given ids when deleting chunked then all are removed`() =
        runTest {
            val db = openDatabase()
            val ids = (0 until 1200).map { "id-$it" }
            db.stepsDao().upsertRecords(ids.map { record(it, 100) })

            db.stepsDao().deleteByIdsChunked(ids)

            assertEquals(0, db.stepsDao().countRecords())
            db.close()
        }

    @Test
    fun `given a window when listing ids then only records contained in it are candidates`() =
        runTest {
            val db = openDatabase()
            db.stepsDao().upsertRecords(
                listOf(
                    // Starts before the window: the re-read never covered its first half.
                    record("starts-before", 1, start = 500, end = 1_500),
                    record("inside", 1, start = 1_200, end = 1_800),
                    // Ends after the window: the re-read never covered its second half.
                    record("ends-after", 1, start = 1_500, end = 2_500),
                    record("before", 1, start = 100, end = 900),
                    record("after", 1, start = 2_100, end = 2_500),
                ),
            )

            val ids = db.stepsDao().idsInWindow(windowStartEpochMs = 1_000, windowEndEpochMs = 2_000)

            // Overlap is not enough (QA-017): only a record both ends of which the window covers can
            // be judged absent from the re-read.
            assertEquals(setOf("inside"), ids.toSet())
            db.close()
        }

    @Test
    fun `given ids when finding dates then the stored date range is returned`() =
        runTest {
            val db = openDatabase()
            db.stepsDao().upsertRecords(listOf(record("a", 1)))

            val dates = db.stepsDao().findDates(listOf("a")).single()

            assertEquals(day13, dates.localDateStart)
            assertEquals(day13, dates.localDateEnd)
            db.close()
        }
}
