package com.ruizurraca.healthmanager.navigation

import org.junit.Test
import kotlin.test.assertTrue

/**
 * DESIGN §14.8: predictive back needs `android:enableOnBackInvokedCallback="true"` on `<application>`, or
 * the system never starts the seek and the app shows a plain back. The manifest source is read rather
 * than `ApplicationInfo`: Robolectric does not populate the flag, and a test that read a default would
 * pass for the wrong reason (`ManifestBackupTest` reads its two attributes the same way).
 */
class PredictiveBackManifestTest {
    @Test
    fun `given the manifest then predictive back is enabled`() {
        val manifest = java.io.File("app/src/main/AndroidManifest.xml")
        // The JVM tests of `:app` run with the module as the working directory in some tasks and the
        // repository root in others, so both are tried rather than guessing one.
        val text =
            manifest.takeIf { it.isFile }?.readText()
                ?: java.io.File("src/main/AndroidManifest.xml").readText()

        assertTrue(
            text.contains("android:enableOnBackInvokedCallback=\"true\""),
            "the application element must declare android:enableOnBackInvokedCallback=\"true\"",
        )
    }
}
