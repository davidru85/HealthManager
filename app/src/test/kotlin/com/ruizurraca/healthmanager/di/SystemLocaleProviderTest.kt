package com.ruizurraca.healthmanager.di

import android.os.LocaleList
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Locale
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class SystemLocaleProviderTest {
    @Test
    fun `given a phone in French then Spanish then the device language is French`() {
        val provider = SystemLocaleProvider { LocaleList.forLanguageTags("fr-FR,es-ES") }

        assertEquals(Locale.forLanguageTag("fr-FR"), provider.deviceLocale())
    }

    @Test
    fun `given no system languages then the app's locale is used`() {
        val provider = SystemLocaleProvider { LocaleList.getEmptyLocaleList() }

        assertEquals(provider.locale(), provider.deviceLocale())
    }
}
