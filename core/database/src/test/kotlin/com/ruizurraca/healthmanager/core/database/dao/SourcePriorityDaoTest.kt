package com.ruizurraca.healthmanager.core.database.dao

import com.ruizurraca.healthmanager.core.database.TestDb
import com.ruizurraca.healthmanager.core.database.entity.SourcePriorityEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class SourcePriorityDaoTest : TestDb() {
    @Test
    fun `given a new origin then it is appended at the end`() =
        runTest {
            val db = openDatabase()
            val dao = db.sourcePriorityDao()
            dao.upsert(listOf(SourcePriorityEntity("STEPS", "watch", 0)))

            val nextRank = (dao.maxRank("STEPS") ?: -1) + 1
            dao.upsert(listOf(SourcePriorityEntity("STEPS", "phone", nextRank)))

            assertEquals(listOf("watch", "phone"), dao.observe("STEPS").first())
            db.close()
        }

    @Test
    fun `given the same origin appended twice then one row remains`() =
        runTest {
            val db = openDatabase()
            val dao = db.sourcePriorityDao()

            dao.upsert(listOf(SourcePriorityEntity("STEPS", "watch", 0)))
            dao.upsert(listOf(SourcePriorityEntity("STEPS", "watch", 5)))

            assertEquals(listOf("watch"), dao.ordered("STEPS"))
            db.close()
        }

    @Test
    fun `given a reorder then ranks are rewritten without gaps`() =
        runTest {
            val db = openDatabase()
            val dao = db.sourcePriorityDao()
            dao.upsert(listOf(SourcePriorityEntity("STEPS", "watch", 0), SourcePriorityEntity("STEPS", "phone", 1)))

            dao.clear("STEPS")
            dao.upsert(listOf(SourcePriorityEntity("STEPS", "phone", 0), SourcePriorityEntity("STEPS", "watch", 1)))

            assertEquals(listOf("phone", "watch"), dao.observe("STEPS").first())
            db.close()
        }

    @Test
    fun `given two types then each has its own order`() =
        runTest {
            val db = openDatabase()
            val dao = db.sourcePriorityDao()
            dao.upsert(
                listOf(
                    SourcePriorityEntity("STEPS", "watch", 0),
                    SourcePriorityEntity("WEIGHT", "scale", 0),
                ),
            )

            assertEquals(listOf("watch"), dao.ordered("STEPS"))
            assertEquals(listOf("scale"), dao.ordered("WEIGHT"))
            db.close()
        }
}
