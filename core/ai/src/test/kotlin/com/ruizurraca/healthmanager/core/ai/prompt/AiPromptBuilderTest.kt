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
    ) {
        val golden = checkNotNull(javaClass.getResource("/prompts/$name.txt")) { "missing golden $name" }.readText()

        assertThat(builder.build(payload, "English") + "\n").isEqualTo(golden)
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

    @Test
    fun `given the dashboard scope then the prompt matches its golden file`() = assertGolden("dashboard", dashboard)

    @Test
    fun `given a type trend then the prompt matches its golden file`() =
        assertGolden(
            "type_trend",
            payload(AiScope.TypeTrend(HealthDataType.STEPS), LocalDate.of(2026, 1, 1)).copy(
                steps = listOf(AiSteps(day, 498)),
                weeks = listOf(AiWeek(LocalDate.of(2026, 1, 5), 6, 8_400.0)),
            ),
        )

    @Test
    fun `given a steps day then the prompt matches its golden file`() =
        assertGolden(
            "steps_day",
            payload(AiScope.StepsDay(day)).copy(
                steps = listOf(AiSteps(day, 8_515)),
                stepsHourly = listOf(AiHourlySteps(15, 8_515)),
            ),
        )

    @Test
    fun `given a night then the prompt matches its golden file`() =
        assertGolden(
            "sleep_night",
            payload(AiScope.SleepNight("secret-id")).copy(
                sleep = listOf(night.copy(stageMinutes = emptyMap())),
                stages = listOf(AiSleepStageBlock(SleepStageGroup.DEEP, time("00:31"), 18)),
                heartRateWindow = window,
            ),
        )

    @Test
    fun `given an exercise session then the prompt matches its golden file`() =
        assertGolden(
            "exercise_session",
            payload(AiScope.ExerciseSessionScope("secret-id")).copy(
                exercise = listOf(AiExercise(day, time("13:05"), "exercise_type_running", 40)),
                heartRateWindow = window,
            ),
        )

    @Test
    fun `given a heart-rate day then nulls are omitted as in its golden file`() =
        assertGolden(
            "heart_rate_day",
            payload(AiScope.HeartRateDayScope(day)).copy(
                heartRateDaily = listOf(AiHeartRateDay(day, null, 66, null, null)),
                heartRateHourly = listOf(AiHeartRateHour(7, 50, 62, 88)),
            ),
        )

    @Test
    fun `given a weight entry then the prompt matches its golden file`() =
        assertGolden(
            "weight_entry",
            payload(AiScope.WeightEntryScope("secret-id"), LocalDate.of(2026, 10, 2)).copy(
                weight = listOf(AiWeight(day, time("09:15"), 100.8)),
            ),
        )

    @Test
    fun `given a scope with an id then the id never appears`() {
        val prompt = builder.build(payload(AiScope.SleepNight("secret-id")), "English")

        assertThat(prompt).doesNotContain("secret-id")
    }

    @Test
    fun `given another language then the rules ask for it`() {
        assertThat(builder.build(dashboard, "Spanish")).contains("Write everything in Spanish.")
    }

    @Test
    fun `given another source then its text is used`() {
        val other = AiPromptBuilder { name -> "text of $name" }

        assertThat(other.build(dashboard, "English")).startsWith("text of dashboard.txt\n\ntext of base.txt")
    }

    @Test
    fun `given a missing file then the builder fails naming it`() {
        assertFailure { ClasspathPromptSource().read("absent.txt") }.messageContains("absent.txt")
    }
}
