package com.ruizurraca.healthmanager.feature.heartrate

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.HeartRateSummary
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.HeartRateDaily
import com.ruizurraca.healthmanager.core.model.TypePhase
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Heart rate's rules: only today is the headline, a single bound never leaves a dangling separator, and
 * an older day is not shown as today's average.
 */
class HeartRateCardMapperTest {
    private val today = LocalDate.of(2026, 12, 15)
    private val mapper =
        HeartRateCardMapper(
            Formatters(
                object : LocaleProvider {
                    override fun locale(): Locale = Locale.US

                    override fun region(): String? = "US"
                },
                deviceZone = { ZoneId.of("UTC") },
            ),
        )

    private fun daily(
        date: LocalDate = today,
        min: Int? = 60,
        avg: Int? = 72,
        max: Int? = 90,
        resting: Int? = null,
    ) = HeartRateDaily(
        date = date,
        minBpm = min,
        avgBpm = avg,
        maxBpm = max,
        restingBpm = resting,
        samplesCount = if (avg == null) 0 else 1,
        computedAt = Instant.EPOCH,
    )

    private fun card(
        summary: HeartRateSummary?,
        phase: TypePhase = TypePhase.UP_TO_DATE,
    ) = TypeCard(content = summary, phase = phase, importProgress = null, lastSuccessAt = Instant.EPOCH)

    private fun content(state: HeartRateCardUiState): HeartRateContent? =
        when (state) {
            is HeartRateCardUiState.Content -> state.content
            else -> null
        }

    @Test
    fun `given an average today then it is formatted with the locale grouping`() {
        val state = mapper.map(card(HeartRateSummary(today = daily(avg = 72), recent = emptyList())))

        assertEquals("72", content(state)?.average)
    }

    @Test
    fun `given no average today then the headline is null, not an older value`() {
        val state =
            mapper.map(
                card(
                    HeartRateSummary(
                        today = null,
                        recent = listOf(daily(date = today.minusDays(3), avg = 88)),
                    ),
                ),
            )

        // Showing yesterday's average as today's would be a lie with a plausible number.
        assertNull(content(state)?.average)
    }

    @Test
    fun `given both bounds then both are carried for the range`() {
        val state = mapper.map(card(HeartRateSummary(today = daily(min = 60, max = 90), recent = emptyList())))

        assertEquals("60", content(state)?.minimum)
        assertEquals("90", content(state)?.maximum)
    }

    @Test
    fun `given only a minimum then the maximum stays null so no separator dangles`() {
        val state = mapper.map(card(HeartRateSummary(today = daily(min = 60, max = null), recent = emptyList())))

        assertEquals("60", content(state)?.minimum)
        assertNull(content(state)?.maximum)
    }

    @Test
    fun `given no bounds then both are null`() {
        val state = mapper.map(card(HeartRateSummary(today = daily(min = null, max = null), recent = emptyList())))

        assertNull(content(state)?.minimum)
        assertNull(content(state)?.maximum)
    }

    @Test
    fun `given a resting value then it is carried separately`() {
        val state = mapper.map(card(HeartRateSummary(today = daily(resting = 58), recent = emptyList())))

        assertEquals("58", content(state)?.resting)
    }

    @Test
    fun `given no resting value then it stays null`() {
        val state = mapper.map(card(HeartRateSummary(today = daily(resting = null), recent = emptyList())))

        assertNull(content(state)?.resting)
    }

    @Test
    fun `given no summary at all then the card is NoData`() {
        val state = mapper.map(card(null))

        assertEquals(HeartRateCardUiState.NoData, state)
    }

    @Test
    fun `given a permission missing with cache then the cached content is kept`() {
        val state =
            mapper.map(
                card(HeartRateSummary(today = daily(avg = 72), recent = emptyList()), TypePhase.PERMISSION_MISSING),
            )

        assertTrue(state is HeartRateCardUiState.PermissionMissing)
        assertEquals("72", (state as HeartRateCardUiState.PermissionMissing).cached?.average)
    }

    @Test
    fun `given an old summary outside retention then it is still valid input`() {
        // Retention reduces detail, not the daily summary; the mapper must not filter it out.
        val old = today.minusDays(400)
        val state = mapper.map(card(HeartRateSummary(today = daily(date = old, avg = 70), recent = emptyList())))

        // `today` is not this day, so the headline is null, but the summary is not discarded as NoData.
        assertTrue(state is HeartRateCardUiState.Content)
    }
}
