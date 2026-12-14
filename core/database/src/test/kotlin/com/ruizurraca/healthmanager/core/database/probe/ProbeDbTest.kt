package com.ruizurraca.healthmanager.core.database.probe

import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class ProbeDbTest {
    @Test
    fun `given an injected driver when inserting and reading a probe row then the row round-trips`() =
        runTest {
            val database = openProbeDatabase(AndroidSQLiteDriver())

            database.probeDao().insert(ProbeEntity(id = 1, name = "probe"))
            val stored = database.probeDao().findById(1)

            assertEquals("probe", stored?.name)
            database.close()
        }
}
