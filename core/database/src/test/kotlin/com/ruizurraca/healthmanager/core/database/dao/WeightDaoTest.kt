package com.ruizurraca.healthmanager.core.database.dao

import com.ruizurraca.healthmanager.core.database.TestDb
import com.ruizurraca.healthmanager.core.database.entity.WeightRecordEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WeightDaoTest : TestDb() {
    private val day = LocalDate.of(2026, 12, 15)

    private fun record(
        id: String,
        time: Long = 1_000,
        duplicateOf: String? = null,
    ) = WeightRecordEntity(
        hcId = id,
        timeEpochMs = time,
        zoneOffsetSeconds = 0,
        weightKg = 72.4,
        originPackage = "com.test.watch",
        lastModifiedEpochMs = 5,
        localDate = day,
        duplicateOf = duplicateOf,
    )

    @Test
    fun `given duplicates flagged then only non duplicates are observed`() =
        runTest {
            val db = openDatabase()
            db.weightDao().upsertRecords(listOf(record("winner"), record("dup", duplicateOf = "winner")))

            val entries = db.weightDao().observeEntries(day, day).first()

            assertEquals(listOf("winner"), entries.map { it.hcId })
            db.close()
        }

    @Test
    fun `given several entries then the latest non duplicate is observed`() =
        runTest {
            val db = openDatabase()
            db.weightDao().upsertRecords(listOf(record("older", time = 1_000), record("newer", time = 2_000)))

            assertEquals(
                "newer",
                db
                    .weightDao()
                    .observeLatest()
                    .first()
                    ?.hcId,
            )
            db.close()
        }

    @Test
    fun `given no entries then the latest is null`() =
        runTest {
            val db = openDatabase()

            assertNull(db.weightDao().observeLatest().first())
            db.close()
        }

    @Test
    fun `given duplicates when clearing then all candidates become visible again`() =
        runTest {
            val db = openDatabase()
            db.weightDao().upsertRecords(listOf(record("winner"), record("dup", duplicateOf = "winner")))

            db.weightDao().clearDuplicates(listOf("winner", "dup"))
            db.weightDao().markDuplicate("dup", "winner")

            assertEquals(
                1,
                db
                    .weightDao()
                    .observeEntries(day, day)
                    .first()
                    .size,
            )
            db.close()
        }

    @Test
    fun `given a version query then the local date is exposed as both bounds`() =
        runTest {
            val db = openDatabase()
            db.weightDao().upsertRecords(listOf(record("a")))

            val version = db.weightDao().findVersions(listOf("a")).single()

            assertEquals(day, version.localDateStart)
            assertEquals(day, version.localDateEnd)
            db.close()
        }
}
