package com.ruizurraca.healthmanager

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** SC-26: backups stay enabled, but they are governed by our extraction rules. */
@RunWith(RobolectricTestRunner::class)
class ManifestBackupTest {
    private fun applicationInfo() =
        ApplicationProvider
            .getApplicationContext<Context>()
            .packageManager
            .getApplicationInfo(
                ApplicationProvider.getApplicationContext<Context>().packageName,
                PackageManager.GET_META_DATA,
            )

    @Test
    fun `given the manifest then backups are allowed`() {
        // allowBackup=false was the rejected alternative: it breaks device transfer entirely.
        assertEquals(true, applicationInfo().flags and android.content.pm.ApplicationInfo.FLAG_ALLOW_BACKUP != 0)
    }

    /**
     * The two rule attributes are declared in the manifest source rather than read from
     * `ApplicationInfo`: Robolectric does not populate them, and a test that silently read `null`
     * would pass for the wrong reason.
     */
    @Test
    fun `given the manifest then our extraction rules are the ones used`() {
        val manifest = manifestText()

        assertTrue(manifest.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""))
    }

    @Test
    fun `given the manifest then no legacy full-backup-content is declared`() {
        assertFalse(manifestText().contains("fullBackupContent"))
    }

    private fun manifestText(): String = java.io.File("src/main/AndroidManifest.xml").readText()
}
