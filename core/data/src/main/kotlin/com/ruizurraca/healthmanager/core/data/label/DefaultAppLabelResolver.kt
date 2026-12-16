package com.ruizurraca.healthmanager.core.data.label

import android.content.pm.PackageManager

/**
 * Reads a label through [AppInfoLookup] and falls back to the package name. It never widens package
 * visibility to make a label nicer: without `QUERY_ALL_PACKAGES`, invisible origins are normal.
 */
class DefaultAppLabelResolver(
    private val lookup: AppInfoLookup,
) : AppLabelResolver {
    override fun labelFor(packageName: String): String =
        try {
            lookup.labelOf(packageName).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            packageName
        }
}
