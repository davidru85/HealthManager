package com.ruizurraca.healthmanager.core.database

import kotlinx.coroutines.test.runTest
import org.junit.Test

/**
 * The exported version-1 schema must build a database the current entities validate against.
 *
 * This is the baseline: it proves the committed `1.json` is what the code expects, so a later
 * entity edit that forgets the schema cannot pass unnoticed. At version 1 there is no migration to
 * run and no migration test to write.
 */
class Schema1ExportedTest : MigrationTestBase() {
    @Test
    fun `given the exported version 1 then it creates the current schema`() =
        runTest {
            helper.createDatabase(1).close()
        }
}
