package com.ruizurraca.healthmanager.core.database.access

import com.ruizurraca.healthmanager.core.database.TestDb
import com.ruizurraca.healthmanager.core.database.entity.DailyStepsEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LazyDatabaseAccessTest : TestDb() {
    @Test
    fun `given an opener when reading twice then the database is opened once`() =
        runTest {
            var opens = 0
            val db = openDatabase()
            val access =
                LazyDatabaseAccess(
                    DatabaseOpener {
                        opens += 1
                        db
                    },
                )

            access.read { it.stepsDao().countRecords() }
            access.read { it.stepsDao().countRecords() }

            assertEquals(1, opens)
            db.close()
        }

    @Test
    fun `given a write block then it is committed`() =
        runTest {
            val db = openDatabase()
            val access = LazyDatabaseAccess(DatabaseOpener { db })
            val day = LocalDate.of(2026, 12, 15)

            access.write { it.stepsDao().upsertDaily(listOf(DailyStepsEntity(day, 10, 1))) }

            assertEquals(1, access.observe { it.stepsDao().observeDaily(day, day) }.first().size)
            db.close()
        }

    @Test
    fun `given a failing opener then the failure is propagated`() =
        runTest {
            val access = LazyDatabaseAccess(DatabaseOpener { error("disk on fire") })

            assertFailsWith<IllegalStateException> { access.read { it.stepsDao().countRecords() } }
        }
}
