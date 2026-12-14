package com.ruizurraca.healthmanager.core.database.dao

import com.ruizurraca.healthmanager.core.database.TestDb
import com.ruizurraca.healthmanager.core.database.entity.DirtyDayEntity
import com.ruizurraca.healthmanager.core.database.removeChunked
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class DirtyDayDaoTest : TestDb() {
    @Test
    fun `given the same day enqueued twice then one row`() =
        runTest {
            val db = openDatabase()
            val dao = db.dirtyDayDao()
            val day = LocalDate.of(2026, 12, 15)

            dao.enqueue(listOf(DirtyDayEntity(HealthDataType.STEPS, day, 1)))
            dao.enqueue(listOf(DirtyDayEntity(HealthDataType.STEPS, day, 2)))

            assertEquals(listOf(day), dao.pending(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given days for two types then pending is per type`() =
        runTest {
            val db = openDatabase()
            val dao = db.dirtyDayDao()
            val stepsDay = LocalDate.of(2026, 12, 13)
            val sleepDay = LocalDate.of(2026, 12, 14)

            dao.enqueue(
                listOf(
                    DirtyDayEntity(HealthDataType.STEPS, stepsDay, 1),
                    DirtyDayEntity(HealthDataType.SLEEP, sleepDay, 1),
                ),
            )

            assertEquals(listOf(stepsDay), dao.pending(HealthDataType.STEPS))
            assertEquals(listOf(sleepDay), dao.pending(HealthDataType.SLEEP))
            db.close()
        }

    @Test
    fun `given 1200 dates when removing chunked then all are removed`() =
        runTest {
            val db = openDatabase()
            val dao = db.dirtyDayDao()
            val base = LocalDate.of(2020, 1, 1)
            val dates = (0 until 1200).map { base.plusDays(it.toLong()) }
            dao.enqueue(dates.map { DirtyDayEntity(HealthDataType.STEPS, it, 1) })

            dao.removeChunked(HealthDataType.STEPS, dates)

            assertEquals(emptyList(), dao.pending(HealthDataType.STEPS))
            db.close()
        }
}
