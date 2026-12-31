// detekt 1.23.8 (Kotlin 2.0) cannot resolve suspend calls compiled with Kotlin 2.3 and reports every function
// whose only suspension point is one of them. detekt 2.0 does not; remove this with that migration.
@file:Suppress("RedundantSuspendModifier")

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
        val today = clock.instant().atZone(zone()).toLocalDate()
        val unit = units.resolve(settings.settings.first().unitsOverride, locale.region())
        return when (scope) {
            AiScope.Dashboard -> dashboard(AiWindows.dashboard(today, budget), unit)
            is AiScope.TypeTrend -> trend(scope, AiWindows.trend(today, budget), unit)
            is AiScope.StepsDay -> items(unit, budget).stepsDay(scope)
            is AiScope.SleepNight -> items(unit, budget).sleepNight(scope)
            is AiScope.ExerciseSessionScope -> items(unit, budget).exerciseSession(scope)
            is AiScope.HeartRateDayScope -> items(unit, budget).heartRateDay(scope)
            is AiScope.WeightEntryScope -> items(unit, budget).weightEntry(scope)
        } ?: AiPayload(scope, AiPeriod(today, today), unit)
    }

    private fun items(
        unit: UnitSystem,
        budget: AiBudget,
    ) = AiItemPayloads(data, zone(), unit, budget)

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
