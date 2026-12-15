package com.ruizurraca.healthmanager.di

import com.ruizurraca.healthmanager.core.domain.format.DefaultLocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** The one place a real locale is read (AGENTS.md allows exactly one). */
@Module
@InstallIn(SingletonComponent::class)
object LocaleModule {
    @Provides
    @Singleton
    fun localeProvider(): LocaleProvider = DefaultLocaleProvider()

    @Provides
    @Singleton
    fun formatters(localeProvider: LocaleProvider): Formatters = Formatters(localeProvider)

    @Provides
    @Singleton
    fun unitSystemResolver(): UnitSystemResolver = UnitSystemResolver()
}
