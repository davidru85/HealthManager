package com.ruizurraca.healthmanager.core.domain.repository

/**
 * Turns an origin package into text a person can read.
 *
 * It is a domain port because a feature may not touch `PackageManager`, and because the honest
 * fallback (the package name, when the app is not visible under Android 11+ package visibility) is
 * a product decision, not an Android detail.
 */
interface AppLabelRepository {
    fun labelFor(packageName: String): String
}
