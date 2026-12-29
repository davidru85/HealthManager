package com.ruizurraca.healthmanager

import android.content.pm.PackageManager
import androidx.core.content.pm.PackageInfoCompat
import androidx.test.core.app.ApplicationProvider
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertTrue

/**
 * POT-001 / ADR-028 with the versionCode floor of ADR-035: the packaged `versionCode` must beat every
 * build a device may already carry.
 *
 * The previous app (v1) ended at `versionCode = 2` / `versionName = "1.0.1"` (v1 `app/build.gradle.kts`,
 * commit `fcc8466`, bumped by `99c874ba`); nothing was ever uploaded to Play, so 2 is the ceiling that
 * matters. A build at or below it is refused by Android with `INSTALL_FAILED_VERSION_DOWNGRADE` on a
 * phone still holding that v1 build, which breaks the "installs as an update" promise.
 *
 * The assertion is the invariant, not the number: a later deployment raises `versionCode` again
 * (ADR-028) and must keep this green. The value is read from the merged manifest the test package was
 * built with, so a change to `app/build.gradle.kts` alone cannot satisfy it.
 */
@RunWith(RobolectricTestRunner::class)
class PackagedVersionCodeTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test
    fun `given the packaged app when reading its versionCode then it installs over the last v1 build`() {
        val versionCode =
            PackageInfoCompat.getLongVersionCode(
                context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_META_DATA),
            )

        assertTrue(
            versionCode > LAST_V1_VERSION_CODE,
            "versionCode $versionCode does not beat the last v1 build ($LAST_V1_VERSION_CODE): " +
                "a device carrying v1 rejects it with INSTALL_FAILED_VERSION_DOWNGRADE",
        )
    }

    private companion object {
        /** v1 `app/build.gradle.kts` at `fcc8466`; the highest value any device can be carrying. */
        const val LAST_V1_VERSION_CODE = 2L
    }
}
