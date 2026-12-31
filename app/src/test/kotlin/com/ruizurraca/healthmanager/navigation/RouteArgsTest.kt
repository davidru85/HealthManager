package com.ruizurraca.healthmanager.navigation

import com.ruizurraca.healthmanager.core.model.HealthDataType
import com.ruizurraca.healthmanager.core.model.ai.AiScope
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Every route builder and the date parser, including ids that need encoding. */
@RunWith(RobolectricTestRunner::class)
class RouteArgsTest {
    @Test
    fun `given a date then the steps day route round trips as ISO`() {
        val date = LocalDate.of(2026, 12, 15)

        assertEquals("steps/2026-12-15", Routes.stepsDay(date))
        assertEquals(date, Routes.parseDate("2026-12-15"))
    }

    @Test
    fun `given an id with a space and a slash then the detail route encodes it`() {
        val id = "a b/c"

        assertEquals("sleep/a%20b%2Fc", Routes.sleepDetail(id))
        assertEquals("exercise/a%20b%2Fc", Routes.exerciseDetail(id))
        assertEquals("weight/a%20b%2Fc", Routes.weightDetail(id))
    }

    @Test
    fun `given an invalid date then the parser returns null and never throws`() {
        assertNull(Routes.parseDate("not-a-date"))
        assertNull(Routes.parseDate(null))
    }

    @Test
    fun `given every route constant then its template matches its builder`() {
        assertEquals("steps/{date}", Routes.STEPS_DAY)
        assertEquals("sleep/{sessionId}", Routes.SLEEP_DETAIL)
        assertEquals("exercise/{sessionId}", Routes.EXERCISE_DETAIL)
        assertEquals("heartrate/{date}", Routes.HEART_RATE_DAY)
        assertEquals("weight/{weightId}", Routes.WEIGHT_DETAIL)
    }

    @Test
    fun `given a scope then the report route names it`() {
        val date = LocalDate.of(2026, 12, 15)

        assertEquals("insights/dashboard", Routes.insights(AiScope.Dashboard))
        assertEquals("insights/trend?key=STEPS", Routes.insights(AiScope.TypeTrend(HealthDataType.STEPS)))
        assertEquals("insights/steps?key=2026-12-15", Routes.insights(AiScope.StepsDay(date)))
        assertEquals("insights/heartrate?key=2026-12-15", Routes.insights(AiScope.HeartRateDayScope(date)))
        assertEquals("insights/sleep?key=a%20b%2Fc", Routes.insights(AiScope.SleepNight("a b/c")))
        assertEquals("insights/exercise?key=a%26b", Routes.insights(AiScope.ExerciseSessionScope("a&b")))
        assertEquals("insights/weight?key=a%23b", Routes.insights(AiScope.WeightEntryScope("a#b")))
    }
}
