package com.ruizurraca.healthmanager.core.data.label

import android.content.pm.PackageManager

/**
 * The one `PackageManager` operation labels need. Narrowing it to an interface keeps the resolver
 * unit-testable: `PackageManager` is an abstract class with hundreds of members, so faking it would
 * mean stubbing most of the Android SDK.
 */
fun interface AppInfoLookup {
    /** Throws [PackageManager.NameNotFoundException] when the app is not visible. */
    fun labelOf(packageName: String): CharSequence
}

/** The production lookup: reads the label through the real `PackageManager`. */
class PackageManagerAppInfoLookup(
    private val packageManager: PackageManager,
) : AppInfoLookup {
    override fun labelOf(packageName: String): CharSequence =
        packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager)
}
