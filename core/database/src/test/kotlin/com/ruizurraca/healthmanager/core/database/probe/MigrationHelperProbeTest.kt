package com.ruizurraca.healthmanager.core.database.probe

import androidx.room3.testing.MigrationTestHelper
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File
import kotlin.test.assertNotNull

@RunWith(RobolectricTestRunner::class)
class MigrationHelperProbeTest {
    @get:Rule
    val helper =
        MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            File("build/tmp/probe-${System.nanoTime()}.db"),
            AndroidSQLiteDriver(),
            ProbeDatabase::class,
            { openProbeDatabase(AndroidSQLiteDriver()) },
            emptyList(),
        )

    @Test
    fun `given the exported schema when creating version 1 then the database opens`() =
        runTest {
            val connection = helper.createDatabase(1)

            assertNotNull(connection)
        }
}
