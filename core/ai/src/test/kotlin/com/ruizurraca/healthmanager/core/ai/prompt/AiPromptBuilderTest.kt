package com.ruizurraca.healthmanager.core.ai.prompt

import assertk.assertFailure
import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.doesNotContain
import assertk.assertions.isEqualTo
import assertk.assertions.messageContains
import assertk.assertions.startsWith
import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.SleepStageGroup
import com.ruizurraca.healthmanager.core.model.ai.AiCalories
import com.ruizurraca.healthmanager.core.model.ai.AiExercise
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateDay
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateHour
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateSegment
import com.ruizurraca.healthmanager.core.model.ai.AiHeartRateWindow
import com.ruizurraca.healthmanager.core.model.ai.AiHourlySteps
import com.ruizurraca.healthmanager.core.model.ai.AiPayload
import com.ruizurraca.healthmanager.core.model.ai.AiPeriod
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import com.ruizurraca.healthmanager.core.model.ai.AiSleep
import com.ruizurraca.healthmanager.core.model.ai.AiSleepStageBlock
import com.ruizurraca.healthmanager.core.model.ai.AiSteps
import com.ruizurraca.healthmanager.core.model.ai.AiWeek
import com.ruizurraca.healthmanager.core.model.ai.AiWeight
import com.ruizurraca.healthmanager.core.testing.fakes.ENGLISH
import com.ruizurraca.healthmanager.core.testing.fakes.SPANISH
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class AiPromptBuilderTest {
    private val day = LocalDate.of(2026, 12, 31)
    private val builder = AiPromptBuilder(ClasspathPromptSource())

    private fun payload(
        scope: AiScope,
        from: LocalDate = day,
    ) = AiPayload(scope, AiPeriod(from, day))

    private fun time(value: String) = LocalTime.parse(value)

    private fun assertGolden(
        name: String,
        payload: AiPayload,
        compact: Boolean = false,
    ) {
        val golden = checkNotNull(javaClass.getResource("/prompts/$name.txt")) { "missing golden $name" }.readText()

        assertThat(builder.build(payload, ENGLISH, compact) + "\n").isEqualTo(golden)
    }

    private val window =
        AiHeartRateWindow(
            minBpm = 62,
            avgBpm = 78,
            maxBpm = 103,
            minAt = time("13:58"),
            maxAt = time("13:31"),
            segments = listOf(AiHeartRateSegment(time("13:05"), 70, 79, 90)),
        )

    private val night =
        AiSleep(
            wakeDate = day,
            bedTime = time("23:47"),
            wakeTime = time("09:42"),
            inBedMinutes = 595,
            asleepMinutes = 572,
            stageMinutes = mapOf(SleepStageGroup.DEEP to 76L, SleepStageGroup.REM to 146L),
            napMinutes = 0,
        )

    private val dashboard =
        payload(AiScope.Dashboard, LocalDate.of(2026, 10, 3)).copy(
            steps = listOf(AiSteps(day, 498)),
            calories = listOf(AiCalories(day, 2_100.0, 51.0)),
            weight = listOf(AiWeight(LocalDate.of(2026, 12, 19), time("09:15"), 100.8)),
            heartRateDaily = listOf(AiHeartRateDay(day, 48, 66, 131, 54)),
            sleep = listOf(night),
            exercise = listOf(AiExercise(day, time("18:48"), "exercise_type_walking", 62)),
        )

    /** One payload per file under `screens/`. */
    private val screens: Map<String, AiPayload> by lazy {
        mapOf(
            "dashboard" to dashboard,
            "trend_steps" to
                payload(AiScope.TypeTrend(HealthDataType.STEPS), LocalDate.of(2026, 1, 1)).copy(
                    steps = listOf(AiSteps(day, 498)),
                    weeks = listOf(AiWeek(LocalDate.of(2026, 1, 5), 6, 8_400.0)),
                ),
            "trend_calories" to
                payload(
                    AiScope.TypeTrend(HealthDataType.CALORIES),
                    LocalDate.of(2026, 1, 1),
                ).copy(calories = listOf(AiCalories(day, 2_100.0, 51.0))),
            "trend_heart_rate" to
                payload(
                    AiScope.TypeTrend(HealthDataType.HEART_RATE),
                    LocalDate.of(2026, 1, 1),
                ).copy(heartRateDaily = listOf(AiHeartRateDay(day, 48, 66, 131, 54))),
            "trend_sleep" to
                payload(AiScope.TypeTrend(HealthDataType.SLEEP), LocalDate.of(2026, 1, 1)).copy(sleep = listOf(night)),
            "trend_weight" to
                payload(
                    AiScope.TypeTrend(HealthDataType.WEIGHT),
                    LocalDate.of(2026, 1, 1),
                ).copy(weight = listOf(AiWeight(day, time("09:15"), 100.8))),
            "trend_exercise" to
                payload(
                    AiScope.TypeTrend(HealthDataType.EXERCISE),
                    LocalDate.of(2026, 1, 1),
                ).copy(exercise = listOf(AiExercise(day, time("18:48"), "exercise_type_walking", 62))),
            "steps_day" to
                payload(AiScope.StepsDay(day)).copy(
                    steps = listOf(AiSteps(day, 8_515)),
                    stepsHourly = listOf(AiHourlySteps(15, 8_515)),
                ),
            "sleep_night" to
                payload(AiScope.SleepNight("secret-id")).copy(
                    sleep = listOf(night.copy(stageMinutes = emptyMap())),
                    stages = listOf(AiSleepStageBlock(SleepStageGroup.DEEP, time("00:31"), 18)),
                    heartRateWindow = window,
                ),
            "sleep_nap" to
                payload(AiScope.SleepNight("secret-id")).copy(
                    sleep = listOf(night.copy(stageMinutes = emptyMap(), isNap = true)),
                ),
            "exercise_session" to
                payload(AiScope.ExerciseSessionScope("secret-id")).copy(
                    exercise = listOf(AiExercise(day, time("13:05"), "exercise_type_running", 40)),
                    heartRateWindow = window,
                ),
            "heart_rate_day" to
                payload(AiScope.HeartRateDayScope(day)).copy(
                    heartRateDaily = listOf(AiHeartRateDay(day, null, 66, null, null)),
                    heartRateHourly = listOf(AiHeartRateHour(7, 50, 62, 88)),
                ),
            "weight_entry" to
                payload(AiScope.WeightEntryScope("secret-id"), LocalDate.of(2026, 10, 2)).copy(
                    weight = listOf(AiWeight(day, time("09:15"), 100.8)),
                ),
        )
    }

    @Test
    fun `given each screen then the prompt matches its golden file`() =
        screens.forEach { (name, payload) -> assertGolden(name, payload) }

    @Test
    fun `given each screen on the phone then the compact prompt matches its golden file`() =
        screens.forEach { (name, payload) -> assertGolden("compact/$name", payload, compact = true) }

    @Test
    fun `given a nap then the nap text is used`() {
        val prompt = builder.build(screens.getValue("sleep_nap"), ENGLISH)

        assertThat(prompt).contains("Screen: one nap.")
        assertThat(prompt).doesNotContain("General guidance (")
    }

    @Test
    fun `given heart-rate and weight scopes then no general guidance is included`() {
        listOf("trend_heart_rate", "heart_rate_day", "trend_weight", "weight_entry").forEach {
            assertThat(builder.build(screens.getValue(it), ENGLISH)).doesNotContain("General guidance (")
        }
    }

    @Test
    fun `given any request then no placeholder is left`() {
        screens.values.forEach {
            listOf(false, true).forEach { compact ->
                assertThat(builder.build(it, ENGLISH, compact)).doesNotContain("{language}")
            }
        }
    }

    @Test
    fun `given a scope with an id then the id never appears`() {
        val prompt = builder.build(payload(AiScope.SleepNight("secret-id")), ENGLISH)

        assertThat(prompt).doesNotContain("secret-id")
    }

    @Test
    fun `given another language then the rules ask for it`() {
        assertThat(builder.build(dashboard, SPANISH)).contains("Write every text of the answer in Spanish (Spain),")
    }

    @Test
    fun `given another source then its text is used`() {
        val other = AiPromptBuilder { name -> "text of $name" }

        assertThat(other.build(dashboard, ENGLISH)).startsWith("text of base.txt\n\ntext of screens/dashboard.txt")
    }

    @Test
    fun `given a missing file then the builder fails naming it`() {
        assertFailure { ClasspathPromptSource().read("absent.txt") }.messageContains("absent.txt")
    }

    /** The brief text and the detail are two instructions in every request (P20-02, ADR-045). */
    @Test
    fun `given each screen then the prompt asks for a summary and for the detailed assessment`() {
        listOf(false, true).forEach { compact ->
            screens.forEach { (name, payload) ->
                val prompt = builder.build(payload, ENGLISH, compact)

                assertThat(prompt).contains("\"summary\"")
                assertThat(prompt).contains("assessment")
                assertThat(prompt).contains("at most 200 characters")
            }
        }
    }

    /** A compact answer must not teach the model a wrong topic with its own example. */
    @Test
    fun `given the compact format then it carries no fixed topic example and the same enums`() {
        val compact = builder.build(screens.getValue("dashboard"), ENGLISH, compact = true)

        assertThat(compact).doesNotContain("""{"topic":"sleep",""")
        assertThat(compact).contains("higher, same, lower, unknown")
    }

    /** Few steps at 03:00 may be a phone on the table, not a person lying awake: no prompt may claim otherwise. */
    @Test
    fun `given any prompt then it never describes waking hours as a measured fact`() {
        screens.forEach { (name, payload) ->
            val prompt = builder.build(payload, ENGLISH)

            assertThat(prompt).doesNotContain("in waking hours")
            assertThat(prompt).doesNotContain("your waking hours")
        }
    }

    /** A population figure may arrive only through "General guidance", never as a rule of its own. */
    @Test
    fun `given a shape without guidance then the prompt states no population figure`() {
        listOf("heart_rate_day", "trend_heart_rate", "trend_weight", "weight_entry", "sleep_nap").forEach { name ->
            val prompt = builder.build(screens.getValue(name), ENGLISH)

            assertThat(prompt).doesNotContain("7 hours or more")
            assertThat(prompt).doesNotContain("150 minutes")
            assertThat(prompt).doesNotContain("adults aged")
        }
    }

    @Test
    fun `given a shape without guidance then the prompt never mentions the reference`() {
        listOf("heart_rate_day", "trend_heart_rate", "trend_weight", "weight_entry", "sleep_nap").forEach { name ->
            assertThat(builder.build(screens.getValue(name), ENGLISH)).doesNotContain("General guidance (")
        }
    }

    @Test
    fun `given a nap, a heart-rate or a weight report then no training zone is taught`() {
        listOf("sleep_nap", "heart_rate_day", "trend_heart_rate", "trend_weight", "weight_entry").forEach { name ->
            assertThat(builder.build(screens.getValue(name), ENGLISH)).doesNotContain("training zone")
        }
    }

    @Test
    fun `given either size then the request ends ordering the reader's language, after the data`() {
        listOf(false, true).forEach { compact ->
            val prompt = builder.build(screens.getValue("sleep_night"), SPANISH, compact)
            val order = prompt.substringAfterLast("\nDATA:\n").substringAfter("\n\n").replace("\n", " ")

            assertThat(order).contains("Spanish (Spain) (español (España))")
            assertThat(order).contains("and in no other language")
        }
    }
}
