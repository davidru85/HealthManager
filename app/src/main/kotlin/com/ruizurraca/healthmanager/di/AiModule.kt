package com.ruizurraca.healthmanager.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.ruizurraca.healthmanager.core.ai.SystemLanguageDetector
import com.ruizurraca.healthmanager.core.ai.aiProviders
import com.ruizurraca.healthmanager.core.data.ai.AiConsentRepositoryImpl
import com.ruizurraca.healthmanager.core.data.ai.EncryptedAiKeyStore
import com.ruizurraca.healthmanager.core.data.di.IoDispatcher
import com.ruizurraca.healthmanager.core.database.key.AI_KEYS_ALIAS
import com.ruizurraca.healthmanager.core.database.key.AndroidKeystoreCrypto
import com.ruizurraca.healthmanager.core.domain.ai.AiConsentRepository
import com.ruizurraca.healthmanager.core.domain.ai.AiDataSources
import com.ruizurraca.healthmanager.core.domain.ai.AiKeyStore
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

    /**
     * One object is both the store Settings writes through and the provider the cloud clients read from, so a key
     * saved is a key used without a second cache (P19-20). Its keys are encrypted with their own Keystore alias.
     */
    @Provides
    @Singleton
    fun aiKeyStore(dataStore: DataStore<Preferences>): EncryptedAiKeyStore =
        EncryptedAiKeyStore(dataStore, AndroidKeystoreCrypto(AI_KEYS_ALIAS))

    @Provides
    fun keyStore(store: EncryptedAiKeyStore): AiKeyStore = store

    @Provides
    @Singleton
    fun providers(
        keys: EncryptedAiKeyStore,
        clock: Clock,
        guard: ReportLanguageGuard,
    ): List<@JvmSuppressWildcards AiProvider> = aiProviders(keys, clock, guard)
}
