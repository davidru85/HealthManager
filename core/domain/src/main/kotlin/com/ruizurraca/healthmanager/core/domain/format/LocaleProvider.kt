package com.ruizurraca.healthmanager.core.domain.format

import java.util.Locale

/**
 * The current locale and region, injected. Nothing in this package reads `Locale.getDefault()`:
 * a formatter that did would be untestable and would silently follow the process, not the user.
 */
interface LocaleProvider {
    fun locale(): Locale

    /**
     * The phone's first preferred language, whether or not the app is translated into it. [locale] follows the
     * app's translations, so on a phone set to French and then Spanish it is Spanish.
     */
    fun deviceLocale(): Locale = locale()

    fun region(): String?
}
