package com.ruizurraca.healthmanager

import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
class ManifestPermissionsTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    private val healthPermissions =
        context.packageManager
            .getPackageInfo(
                context.packageName,
                PackageManager.GET_PERMISSIONS,
            ).requestedPermissions
            .orEmpty()
            .filter { it.startsWith("android.permission.health.") }
            .toSet()

    @Test
    fun `given the app manifest when reading requested permissions then exactly ten health permissions exist`() {
        val expected =
            setOf(
                "android.permission.health.READ_STEPS",
                "android.permission.health.READ_EXERCISE",
                "android.permission.health.READ_SLEEP",
                "android.permission.health.READ_WEIGHT",
                "android.permission.health.READ_HEART_RATE",
                "android.permission.health.READ_RESTING_HEART_RATE",
                "android.permission.health.READ_TOTAL_CALORIES_BURNED",
                "android.permission.health.READ_ACTIVE_CALORIES_BURNED",
                "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND",
                "android.permission.health.READ_HEALTH_DATA_HISTORY",
            )

        assertEquals(expected, healthPermissions)
    }

    @Test
    fun `given the app manifest when reading health permissions then none is a write permission`() {
        assertFalse(healthPermissions.any { it.contains("WRITE_") })
    }

    @Test
    fun `given the app manifest when reading permissions then INTERNET is not requested`() {
        val requested =
            context.packageManager
                .getPackageInfo(
                    context.packageName,
                    PackageManager.GET_PERMISSIONS,
                ).requestedPermissions
                .orEmpty()

        assertFalse(requested.contains("android.permission.INTERNET"))
    }

    @Test
    fun `given the package manager when resolving the rationale action then MainActivity is found`() {
        val intent = Intent("androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE")

        val resolved: List<ResolveInfo> = context.packageManager.queryIntentActivities(intent, 0)

        assertTrue(resolved.any { it.activityInfo.name == MainActivity::class.java.name })
    }

    @Test
    fun `given the alias when resolved then it targets MainActivity`() {
        val intent =
            Intent("android.intent.action.VIEW_PERMISSION_USAGE")
                .addCategory("android.intent.category.HEALTH_PERMISSIONS")

        val resolved: List<ResolveInfo> = context.packageManager.queryIntentActivities(intent, 0)

        assertTrue(resolved.any { it.activityInfo.targetActivity == MainActivity::class.java.name })
    }
}
