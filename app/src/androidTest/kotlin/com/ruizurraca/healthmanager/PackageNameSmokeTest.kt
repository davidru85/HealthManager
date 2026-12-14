package com.ruizurraca.healthmanager

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

class PackageNameSmokeTest {
    @Test
    fun givenTheDebugBuild_whenReadingThePackageName_thenItMatches() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext

        assertEquals("com.ruizurraca.healthmanager.debug", context.packageName)
    }
}
