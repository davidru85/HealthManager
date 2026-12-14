package com.ruizurraca.healthmanager

import android.content.pm.PackageManager
import android.content.res.XmlResourceParser
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class ManifestDefaultsTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun `given the debug build when reading the package name then it carries the debug suffix`() {
        val packageName = context.packageName

        assertEquals("com.ruizurraca.healthmanager.debug", packageName)
    }

    @Test
    fun `given the manifest when reading the application info then the Hilt application is declared`() {
        val applicationInfo =
            context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.GET_META_DATA,
            )

        assertEquals(HealthManagerApplication::class.java.name, applicationInfo.name)
        assertTrue(RuntimeEnvironment.getApplication() is HealthManagerApplication)
    }

    @Test
    fun `given the backup rules when reading the xml then the database and datastore are excluded`() {
        val parser: XmlResourceParser = context.resources.getXml(R.xml.data_extraction_rules)
        val excludes = mutableListOf<Pair<String, String>>()
        while (parser.eventType != XmlResourceParser.END_DOCUMENT) {
            if (parser.eventType == XmlResourceParser.START_TAG && parser.name == "exclude") {
                excludes += parser.getAttributeValue(null, "domain") to parser.getAttributeValue(null, "path")
            }
            parser.next()
        }

        assertTrue(excludes.any { it == "database" to "." })
        assertTrue(excludes.any { it == "file" to "datastore" })
    }

    @Test
    fun `given the merged manifest when listing permissions then no internet or health permission is declared yet`() {
        val permissions =
            context.packageManager
                .getPackageInfo(
                    context.packageName,
                    PackageManager.GET_PERMISSIONS,
                ).requestedPermissions
                .orEmpty()

        assertFalse(permissions.any { it == "android.permission.INTERNET" })
        assertFalse(permissions.any { it.startsWith("android.permission.health.") })
    }
}
