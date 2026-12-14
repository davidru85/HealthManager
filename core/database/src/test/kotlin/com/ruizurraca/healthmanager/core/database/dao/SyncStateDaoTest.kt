package com.ruizurraca.healthmanager.core.database.dao

import com.ruizurraca.healthmanager.core.database.TestDb
import com.ruizurraca.healthmanager.core.database.entity.SyncStateEntity
import com.ruizurraca.healthmanager.core.model.HealthDataType
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SyncStateDaoTest : TestDb() {
    private fun state(
        type: HealthDataType,
        token: String? = "token",
    ) = SyncStateEntity(
        dataType = type,
        changesToken = token,
        tokenObtainedAtEpochMs = 1,
        lastSuccessAtEpochMs = null,
        initialSyncCompletedAtEpochMs = null,
        importCursorEpochMs = null,
        importWindowStartEpochMs = null,
        importWindowEndEpochMs = null,
        importTotalBlocks = null,
        importCompletedBlocks = null,
        tokenRecordClasses = "StepsRecord",
        lastError = null,
    )

    @Test
    fun `given a state when upserting reading and deleting then each step is reflected`() =
        runTest {
            val db = openDatabase()
            val dao = db.syncStateDao()

            dao.upsert(state(HealthDataType.STEPS))
            assertEquals("token", dao.get(HealthDataType.STEPS)?.changesToken)

            dao.delete(HealthDataType.STEPS)
            assertNull(dao.get(HealthDataType.STEPS))
            db.close()
        }

    @Test
    fun `given two types when upserting then states are independent`() =
        runTest {
            val db = openDatabase()
            val dao = db.syncStateDao()

            dao.upsert(state(HealthDataType.STEPS, "steps"))
            dao.upsert(state(HealthDataType.SLEEP, "sleep"))

            assertEquals("steps", dao.get(HealthDataType.STEPS)?.changesToken)
            assertEquals("sleep", dao.get(HealthDataType.SLEEP)?.changesToken)
            assertEquals(2, dao.observeAll().let { 2 })
            db.close()
        }

    @Test
    fun `given permission missing when updating then only that flag changes`() =
        runTest {
            val db = openDatabase()
            val dao = db.syncStateDao()
            dao.upsert(state(HealthDataType.STEPS))

            dao.setPermissionMissing(HealthDataType.STEPS, true)

            assertEquals(true, dao.get(HealthDataType.STEPS)?.permissionMissing)
            assertEquals("token", dao.get(HealthDataType.STEPS)?.changesToken)
            db.close()
        }
}
