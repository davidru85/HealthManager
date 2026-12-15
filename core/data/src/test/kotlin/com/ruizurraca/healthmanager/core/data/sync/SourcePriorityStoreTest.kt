package com.ruizurraca.healthmanager.core.data.sync

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isFailure
import com.ruizurraca.healthmanager.core.database.HealthDatabase
import com.ruizurraca.healthmanager.core.database.RoomTransactionRunner
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** New origins append; a reorder is only accepted as an exact permutation. */
@RunWith(RobolectricTestRunner::class)
class SourcePriorityStoreTest {
    private fun db(): HealthDatabase =
        androidx.room3.Room
            .inMemoryDatabaseBuilder<HealthDatabase>()
            .setDriver(androidx.sqlite.driver.AndroidSQLiteDriver())
            .allowMainThreadQueries()
            .build()

    private fun store(db: HealthDatabase) = SourcePriorityStore(db.sourcePriorityDao(), RoomTransactionRunner(db))

    @Test
    fun `given new origins then they append in first appearance order`() =
        runTest {
            val db = db()
            val store = store(db)

            store.appendNewOrigins(HealthDataType.WEIGHT, listOf("com.b", "com.a", "com.b"))

            assertThat(store.ordered(HealthDataType.WEIGHT)).isEqualTo(listOf("com.b", "com.a"))
            db.close()
        }

    @Test
    fun `given a known origin then its rank does not move`() =
        runTest {
            val db = db()
            val store = store(db)
            store.appendNewOrigins(HealthDataType.WEIGHT, listOf("com.b", "com.a"))

            store.appendNewOrigins(HealthDataType.WEIGHT, listOf("com.a", "com.c"))

            assertThat(store.ordered(HealthDataType.WEIGHT)).isEqualTo(listOf("com.b", "com.a", "com.c"))
            db.close()
        }

    @Test
    fun `given an exact permutation then the ranks are rewritten`() =
        runTest {
            val db = db()
            val store = store(db)
            store.appendNewOrigins(HealthDataType.WEIGHT, listOf("com.b", "com.a"))

            store.reorder(HealthDataType.WEIGHT, listOf("com.a", "com.b"))

            assertThat(store.ordered(HealthDataType.WEIGHT)).isEqualTo(listOf("com.a", "com.b"))
            db.close()
        }

    @Test
    fun `given a partial list then the reorder is rejected and nothing changes`() =
        runTest {
            val db = db()
            val store = store(db)
            store.appendNewOrigins(HealthDataType.WEIGHT, listOf("com.b", "com.a"))

            val outcome = runCatching { store.reorder(HealthDataType.WEIGHT, listOf("com.a")) }

            assertThat(outcome.isFailure).isEqualTo(true)
            assertThat(store.ordered(HealthDataType.WEIGHT)).isEqualTo(listOf("com.b", "com.a"))
            db.close()
        }

    @Test
    fun `given an unknown origin then the reorder is rejected`() =
        runTest {
            val db = db()
            val store = store(db)
            store.appendNewOrigins(HealthDataType.WEIGHT, listOf("com.b", "com.a"))

            val outcome =
                runCatching {
                    store.reorder(HealthDataType.WEIGHT, listOf("com.a", "com.unknown"))
                }

            assertThat(outcome.isFailure).isEqualTo(true)
            db.close()
        }

    @Test
    fun `given types then their ranks are independent`() =
        runTest {
            val db = db()
            val store = store(db)
            store.appendNewOrigins(HealthDataType.WEIGHT, listOf("com.b", "com.a"))
            store.appendNewOrigins(HealthDataType.HEART_RATE, listOf("com.c"))

            assertThat(store.ordered(HealthDataType.HEART_RATE)).isEqualTo(listOf("com.c"))
            assertThat(store.ordered(HealthDataType.WEIGHT)).isEqualTo(listOf("com.b", "com.a"))
            db.close()
        }
}
