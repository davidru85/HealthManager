package com.ruizurraca.healthmanager.core.data.legacy

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class LegacyDatabaseCleanerTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun `given a v1 database when cleaning then the file is gone`() =
        runBlocking {
            val path = context.getDatabasePath(LegacyDatabaseCleaner.LEGACY_DATABASE)
            path.parentFile?.mkdirs()
            SQLiteDatabase.openOrCreateDatabase(path, null).close()
            assertTrue(path.exists())

            LegacyDatabaseCleaner(context).deleteLegacyDatabase()

            assertFalse(path.exists())
        }

    @Test
    fun `given no v1 database when cleaning then it stays idempotent`() =
        runBlocking {
            val cleaner = LegacyDatabaseCleaner(context)

            cleaner.deleteLegacyDatabase()
            cleaner.deleteLegacyDatabase()

            assertFalse(context.getDatabasePath(LegacyDatabaseCleaner.LEGACY_DATABASE).exists())
        }
}
