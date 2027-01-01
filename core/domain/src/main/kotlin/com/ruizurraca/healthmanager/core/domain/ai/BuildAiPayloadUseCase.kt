package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.repository.SettingsRepository
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.UnitSystem
import com.ruizurraca.healthmanager.core.model.ai.AiBudget
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import kotlinx.coroutines.flow.first
import java.time.Clock
import java.time.ZoneId
import java.time.temporal.ChronoUnit

/** Builds what an AI request carries for one screen (ADR-040). It reads Room once and never syncs. */
class BuildAiPayloadUseCase(
    private val data: AiDataSources,
    private val settings: SettingsRepository,
    private val units: UnitSystemResolver,
    private val locale: LocaleProvider,
    private val clock: Clock,
    private val zone: () -> ZoneId,
) {
    suspend operator fun invoke(
        scope: AiScope,
        budget: AiBudget,
    ): AiPayload {
        val now = clock.instant().atZone(zone())
        val today = now.toLocalDate()
        val time = now.toLocalTime().truncatedTo(ChronoUnit.MINUTES)
        val unit = units.resolve(settings.settings.first().unitsOverride, locale.region())
        val stats = AiStatsBuilder(data, zone(), unit, today)
        val items = AiItemPayloads(data, zone(), unit, budget, today, time)
        val payload =
            when (scope) {
                AiScope.Dashboard ->
                    dashboard(AiWindows.dashboard(today, budget), unit).copy(dashboardStats = stats.dashboard())
                is AiScope.TypeTrend ->
                    stats.trend(scope.type, trend(scope, AiWindows.trend(today, budget), unit))
                is AiScope.StepsDay -> items.stepsDay(scope)
                is AiScope.SleepNight -> items.sleepNight(scope)
                is AiScope.ExerciseSessionScope -> items.exerciseSession(scope)
                is AiScope.HeartRateDayScope -> items.heartRateDay(scope)
                is AiScope.WeightEntryScope -> items.weightEntry(scope)
            } ?: AiPayload(scope, AiPeriod(today, today), unit)
        val includesToday = today in payload.period.from..payload.period.to
        return payload.copy(asOf = time.takeIf { includesToday && payload.hasData })
    }

    private suspend fun dashboard(
        period: AiPeriod,
        unit: UnitSystem,
    ): AiPayload =
        HealthDataType.entries.fold(AiPayload(AiScope.Dashboard, period, unit)) { payload, type ->
            payload.with(data, type, period, zone())
        }

    /** The last 90 days go one row each; anything older becomes weekly rows. */
    private suspend fun trend(
        scope: AiScope.TypeTrend,
        period: AiPeriod,
        unit: UnitSystem,
    ): AiPayload {
        val dailyFrom = maxOf(period.from, period.to.minusDays(AiWindows.DAILY_DAYS - 1L))
        val daily = AiPayload(scope, period, unit).with(data, scope.type, AiPeriod(dailyFrom, period.to), zone())
        if (dailyFrom == period.from) return daily
        val older =
            AiPayload(
                scope,
                period,
                unit,
            ).with(data, scope.type, AiPeriod(period.from, dailyFrom.minusDays(1)), zone())
        return daily.copy(weeks = AiWeeklyRollup.of(older.perDay(scope.type)))
    }
}
