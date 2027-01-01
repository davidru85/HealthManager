package com.ruizurraca.healthmanager.di

import android.app.LocaleManager
import android.content.Context
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId
import javax.inject.Singleton

/** The one place a real locale is read (AGENTS.md allows exactly one). */
@Module
@InstallIn(SingletonComponent::class)
object LocaleModule {
    @Provides
    @Singleton
    fun localeProvider(
        @ApplicationContext context: Context,
    ): LocaleProvider = SystemLocaleProvider { context.getSystemService(LocaleManager::class.java).systemLocales }

    @Provides
    @Singleton
    fun formatters(
        localeProvider: LocaleProvider,
        deviceZone: @JvmSuppressWildcards () -> ZoneId,
    ): Formatters = Formatters(localeProvider, deviceZone)

    @Provides
    @Singleton
    fun unitSystemResolver(): UnitSystemResolver = UnitSystemResolver()
}
