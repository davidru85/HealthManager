package com.ruizurraca.healthmanager.feature.sleep

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.LocaleProvider
import com.ruizurraca.healthmanager.core.domain.usecase.SleepSessionDuration
import com.ruizurraca.healthmanager.core.domain.usecase.SleepSummary
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.SleepNight
import com.ruizurraca.healthmanager.core.model.SleepStageType
import com.ruizurraca.healthmanager.core.model.TypePhase
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Sleep's rules: only tonight's wake date is the headline, stages appear only when every session
 * reported them, and naps never enter the asleep total.
 */
class SleepCardMapperTest {
    private val mapper =
        SleepCardMapper(
            Formatters(
                object : LocaleProvider {
                    override fun locale(): Locale = Locale.US

                    override fun region(): String? = "US"
                },
                deviceZone = { ZoneId.of("UTC") },
            ),
        )

    private val now = java.time.Instant.parse("2026-12-16T07:00:00Z")

    private fun night(
        asleep: Duration = Duration.ofHours(7).plusMinutes(30),
        hasStages: Boolean = true,
        deep: Duration = Duration.ofMinutes(90),
        rem: Duration = Duration.ofMinutes(80),
    ) = SleepNight(
        wakeDate = java.time.LocalDate.of(2026, 12, 16),
        start = now.minus(asleep),
        end = now,
        inBed = asleep,
        asleep = asleep,
        awake = Duration.ZERO,
        stageTotals = if (hasStages) mapOf(SleepStageType.DEEP to deep, SleepStageType.REM to rem) else emptyMap(),
        hasStages = hasStages,
        sessionIds = listOf("s1"),
    )

    private fun card(
        summary: SleepSummary?,
        phase: TypePhase = TypePhase.UP_TO_DATE,
    ) = TypeCard(content = summary, phase = phase, importProgress = null, lastSuccessAt = Instant.EPOCH)

    private fun content(state: SleepCardUiState): SleepContent? =
        when (state) {
            is SleepCardUiState.Content -> state.content
            else -> null
        }

    @Test
    fun `given a night with stages then the asleep time and the breakdown are shown`() {
        val state = mapper.map(card(SleepSummary(lastNight = night(), napsToday = emptyList())))

        assertEquals("7 h 30 min", content(state)?.asleep)
        assertEquals("1 h 30 min", content(state)?.stages?.deep)
        assertEquals("1 h 20 min", content(state)?.stages?.rem)
    }

    @Test
    fun `given a night without stages then there is no breakdown at all`() {
        val state = mapper.map(card(SleepSummary(lastNight = night(hasStages = false), napsToday = emptyList())))

        // A zero breakdown would read as "no deep sleep", which is a different claim.
        assertNull(content(state)?.stages)
        assertEquals("7 h 30 min", content(state)?.asleep)
    }

    @Test
    fun `given a real zero deep stage then the breakdown shows zero`() {
        val state =
            mapper.map(
                card(
                    SleepSummary(
                        lastNight = night(deep = Duration.ZERO, rem = Duration.ofMinutes(80)),
                        napsToday = emptyList(),
                    ),
                ),
            )

        assertEquals("0 min", content(state)?.stages?.deep)
    }

    @Test
    fun `given no night then the headline is null, never an earlier night's value`() {
        val state = mapper.map(card(SleepSummary(lastNight = null, napsToday = emptyList())))

        assertEquals(SleepCardUiState.NoData, state)
    }

    @Test
    fun `given naps then they are summed separately`() {
        val state =
            mapper.map(
                card(
                    SleepSummary(
                        lastNight = night(),
                        napsToday =
                            listOf(
                                SleepSessionDuration(Duration.ofMinutes(40)),
                                SleepSessionDuration(Duration.ofMinutes(20)),
                            ),
                    ),
                ),
            )

        assertEquals(2, content(state)?.naps?.count)
        assertEquals("1 h 0 min", content(state)?.naps?.totalDuration)
    }

    @Test
    fun `given a night and naps then the headline excludes the naps`() {
        val state =
            mapper.map(
                card(
                    SleepSummary(
                        lastNight = night(asleep = Duration.ofHours(7)),
                        napsToday = listOf(SleepSessionDuration(Duration.ofMinutes(40))),
                    ),
                ),
            )

        // Naps never enter the asleep total.
        assertEquals("7 h 0 min", content(state)?.asleep)
        assertEquals(1, content(state)?.naps?.count)
    }

    @Test
    fun `given no night and no naps then the card is NoData`() {
        val state = mapper.map(card(SleepSummary(lastNight = null, napsToday = emptyList())))

        assertEquals(SleepCardUiState.NoData, state)
    }

    @Test
    fun `given no summary at all then the card is NoData`() {
        assertEquals(SleepCardUiState.NoData, mapper.map(card(null)))
    }

    @Test
    fun `given a permission missing with cache then the cached content is kept`() {
        val state = mapper.map(card(SleepSummary(night(), emptyList()), TypePhase.PERMISSION_MISSING))

        assertTrue(state is SleepCardUiState.PermissionMissing)
        assertEquals("7 h 30 min", (state as SleepCardUiState.PermissionMissing).cached?.asleep)
    }

    @Test
    fun `given importing without progress then the card is Loading`() {
        val state = mapper.map(card(SleepSummary(night(), emptyList()), TypePhase.IMPORTING))

        assertEquals(SleepCardUiState.Loading, state)
    }
}
