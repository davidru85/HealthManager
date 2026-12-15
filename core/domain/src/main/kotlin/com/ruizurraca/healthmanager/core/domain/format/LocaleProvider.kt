package com.ruizurraca.healthmanager.core.domain.format

import java.util.Locale

/**
 * The current locale and region, injected. Nothing in this package reads `Locale.getDefault()`:
 * a formatter that did would be untestable and would silently follow the process, not the user.
 */
interface LocaleProvider {
    fun locale(): Locale

    fun region(): String?
}
