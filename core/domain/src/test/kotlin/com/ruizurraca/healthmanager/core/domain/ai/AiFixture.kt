package com.ruizurraca.healthmanager.core.domain.ai

import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.testing.FakeClock
import com.ruizurraca.healthmanager.core.testing.fakes.FakeCaloriesRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeExerciseRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeHeartRateRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSettingsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeSleepRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeStepsRepository
import com.ruizurraca.healthmanager.core.testing.fakes.FakeWeightRepository
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale

/** Today is 2026-12-31 in a UTC zone unless a test says otherwise. */
internal class AiFixture(
    now: String = "2026-12-31T12:00:00Z",
    zone: ZoneId = ZoneOffset.UTC,
    region: String = "ES",
) {
    val steps = FakeStepsRepository()
    val calories = FakeCaloriesRepository()
    val weight = FakeWeightRepository()
    val heartRate = FakeHeartRateRepository()
    val sleep = FakeSleepRepository()
    val exercise = FakeExerciseRepository()
    val settings = FakeSettingsRepository()

    val build =
        BuildAiPayloadUseCase(
            data = AiDataSources(steps, calories, weight, heartRate, sleep, exercise),
            settings = settings,
            units = UnitSystemResolver(),
            locale =
                object : LocaleProvider {
                    override fun locale(): Locale = Locale.ENGLISH

                    override fun region(): String = region
                },
            clock = FakeClock(Instant.parse(now)),
            zone = { zone },
        )
}
