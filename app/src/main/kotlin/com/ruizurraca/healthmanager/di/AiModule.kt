package com.ruizurraca.healthmanager.di

import android.content.Context
import com.ruizurraca.healthmanager.BuildConfig
import com.ruizurraca.healthmanager.ai.BuildConfigAiKeyProvider
import com.ruizurraca.healthmanager.core.ai.SystemLanguageDetector
import com.ruizurraca.healthmanager.core.ai.aiProviders
import com.ruizurraca.healthmanager.core.data.ai.AiConsentRepositoryImpl
import com.ruizurraca.healthmanager.core.data.di.IoDispatcher
import com.ruizurraca.healthmanager.core.domain.ai.AiConsentRepository
import com.ruizurraca.healthmanager.core.domain.ai.AiDataSources
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyProvider
import com.ruizurraca.healthmanager.core.domain.ai.AiProvider
import com.ruizurraca.healthmanager.core.domain.ai.BuildAiPayloadUseCase
import com.ruizurraca.healthmanager.core.domain.ai.GenerateAiReportUseCase
import com.ruizurraca.healthmanager.core.domain.ai.ReportLanguageGuard
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.repository.CaloriesRepository
import com.ruizurraca.healthmanager.core.domain.repository.ExerciseRepository
import com.ruizurraca.healthmanager.core.domain.repository.HeartRateRepository
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.domain.repository.SleepRepository
import com.ruizurraca.healthmanager.core.domain.repository.StepsRepository
import com.ruizurraca.healthmanager.core.domain.repository.WeightRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import java.time.Clock
import java.time.ZoneId
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AiModule {
    @Provides
    @Singleton
    fun consent(impl: AiConsentRepositoryImpl): AiConsentRepository = impl

    @Provides
    fun dataSources(
        steps: StepsRepository,
        calories: CaloriesRepository,
        weight: WeightRepository,
        heartRate: HeartRateRepository,
        sleep: SleepRepository,
        exercise: ExerciseRepository,
    ): AiDataSources = AiDataSources(steps, calories, weight, heartRate, sleep, exercise)

    @Provides
    fun buildPayload(
        data: AiDataSources,
        settings: SettingsRepository,
        units: UnitSystemResolver,
        locale: LocaleProvider,
        clock: Clock,
        deviceZone: @JvmSuppressWildcards () -> ZoneId,
    ): BuildAiPayloadUseCase = BuildAiPayloadUseCase(data, settings, units, locale, clock, deviceZone)

    @Provides
    fun generateReport(
        providers: List<@JvmSuppressWildcards AiProvider>,
        build: BuildAiPayloadUseCase,
        consent: AiConsentRepository,
        guard: ReportLanguageGuard,
    ): GenerateAiReportUseCase = GenerateAiReportUseCase(providers, build, consent, guard)

    @Provides
    @Singleton
    fun languageGuard(
        @ApplicationContext context: Context,
        @IoDispatcher io: CoroutineDispatcher,
    ): ReportLanguageGuard = ReportLanguageGuard(SystemLanguageDetector(context, io))

    @Provides
    @Singleton
    fun aiKeys(): AiKeyProvider =
        BuildConfigAiKeyProvider(BuildConfig.GEMINI_API_KEY, BuildConfig.OPENAI_API_KEY, BuildConfig.OPENROUTER_API_KEY)

    @Provides
    @Singleton
    fun providers(
        keys: AiKeyProvider,
        clock: Clock,
        guard: ReportLanguageGuard,
    ): List<@JvmSuppressWildcards AiProvider> = aiProviders(keys, clock, guard)
}
