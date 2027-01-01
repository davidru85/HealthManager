package com.ruizurraca.healthmanager.di

import android.os.LocaleList
import com.ruizurraca.healthmanager.core.domain.format.DefaultLocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import java.util.Locale

/** [systemLocales] is the phone's own list, which the app's translations do not reorder. */
class SystemLocaleProvider(
    private val systemLocales: () -> LocaleList,
) : LocaleProvider by DefaultLocaleProvider() {
    override fun deviceLocale(): Locale {
        val locales = systemLocales()
        return if (locales.isEmpty) locale() else locales[0]
    }
}
