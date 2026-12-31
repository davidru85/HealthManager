package com.ruizurraca.healthmanager

import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Ten health read permissions, and POST_NOTIFICATIONS kept separate from them. */
@RunWith(RobolectricTestRunner::class)
class ManifestPermissionsTest {
    private fun requested(): List<String> {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        return context.packageManager
            .getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions
            ?.toList()
            .orEmpty()
    }

    @Test
    fun `given the manifest then it requests exactly ten health permissions`() {
        val health = requested().filter { it.startsWith("android.permission.health.") }

        assertThat(health.size).isEqualTo(10)
    }

    @Test
    fun `given the manifest then POST_NOTIFICATIONS is requested and separate`() {
        val permissions = requested()

        assertThat(permissions.contains("android.permission.POST_NOTIFICATIONS")).isTrue()
        assertThat(permissions.none { it == "android.permission.POST_NOTIFICATIONS.health" }).isTrue()
    }

    @Test
    fun `given the manifest then INTERNET is declared for the consented AI path`() {
        // ADR-037: the only reason the app may declare it.
        assertThat(requested().contains("android.permission.INTERNET")).isTrue()
    }
}
