package com.ruizurraca.healthmanager.feature.calories

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.usecase.CaloriesSummary
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.model.DailyCalories
import com.ruizurraca.healthmanager.core.model.ImportProgress
import com.ruizurraca.healthmanager.core.model.TypePhase
import com.ruizurraca.healthmanager.core.model.UnitSystem
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The calorie rules: total is primary, active secondary, the two never mix, and a real zero is not
 * "no data". Each is a distinct way a card can lie to the user.
 */
class CaloriesCardMapperTest {
    private val today = LocalDate.of(2026, 12, 15)
    private val mapper =
        CaloriesCardMapper(
            Formatters(
                object : com.ruizurraca.healthmanager.core.domain.format.LocaleProvider {
                    override fun locale(): Locale = Locale.US

                    override fun region(): String? = "US"
                },
                deviceZone = { ZoneId.of("UTC") },
            ),
        )

    private fun day(
        total: Double?,
        active: Double?,
    ) = DailyCalories(
        date = today,
        totalKcal = total,
        activeKcal = active,
        computedAt = Instant.EPOCH,
    )

    private fun card(
        summary: CaloriesSummary?,
        phase: TypePhase = TypePhase.UP_TO_DATE,
        progress: ImportProgress? = null,
    ) = TypeCard(content = summary, phase = phase, importProgress = progress, lastSuccessAt = Instant.EPOCH)

    private fun content(state: CaloriesCardUiState): CaloriesContent? =
        when (state) {
            is CaloriesCardUiState.Content -> state.content
            is CaloriesCardUiState.Importing -> state.content
            is CaloriesCardUiState.PermissionMissing -> state.cached
            else -> null
        }

    @Test
    fun `given total only then total is formatted and active is null`() {
        val state = mapper.map(card(CaloriesSummary(today = day(500.0, null), recent = emptyList())))

        assertEquals("500", content(state)?.total)
        assertNull(content(state)?.active)
    }

    @Test
    fun `given active only then total stays null and active is shown`() {
        val state = mapper.map(card(CaloriesSummary(today = day(null, 200.0), recent = emptyList())))

        // Active is never promoted into the total.
        assertNull(content(state)?.total)
        assertEquals("200", content(state)?.active)
    }

    @Test
    fun `given both then they are shown separately, never summed`() {
        val state = mapper.map(card(CaloriesSummary(today = day(500.0, 200.0), recent = emptyList())))

        assertEquals("500", content(state)?.total)
        assertEquals("200", content(state)?.active)
    }

    @Test
    fun `given a stored zero then it renders zero, not NoData`() {
        val state = mapper.map(card(CaloriesSummary(today = day(0.0, null), recent = emptyList())))

        // "No data" and "0 kcal" are different facts.
        assertEquals("0", content(state)?.total)
        assertTrue(state is CaloriesCardUiState.Content)
    }

    @Test
    fun `given no summary at all then the card is NoData`() {
        val state = mapper.map(card(null))

        assertEquals(CaloriesCardUiState.NoData, state)
    }

    @Test
    fun `given a permission missing with cache then the cached values are kept`() {
        val state =
            mapper.map(
                card(CaloriesSummary(today = day(500.0, null), recent = emptyList()), TypePhase.PERMISSION_MISSING),
            )

        assertTrue(state is CaloriesCardUiState.PermissionMissing)
        assertEquals("500", (state as CaloriesCardUiState.PermissionMissing).cached?.total)
    }

    @Test
    fun `given a permission missing without cache then there is no cached value`() {
        val state = mapper.map(card(null, TypePhase.PERMISSION_MISSING))

        assertTrue(state is CaloriesCardUiState.PermissionMissing)
        assertNull((state as CaloriesCardUiState.PermissionMissing).cached)
    }

    @Test
    fun `given importing with cache then the content is kept beside the progress`() {
        val state =
            mapper.map(
                card(
                    CaloriesSummary(today = day(500.0, null), recent = emptyList()),
                    TypePhase.IMPORTING,
                    ImportProgress(completedBlocks = 2, totalBlocks = 5),
                ),
            )

        assertTrue(state is CaloriesCardUiState.Importing)
        assertEquals("500", (state as CaloriesCardUiState.Importing).content?.total)
        assertEquals(2, state.progress.completedBlocks)
    }

    @Test
    fun `given importing without progress then the card is Loading instead of a partial state`() {
        val state = mapper.map(card(null, TypePhase.IMPORTING, progress = null))

        assertEquals(CaloriesCardUiState.Loading, state)
    }

    @Test
    fun `given a failure with cache then the cached content is shown`() {
        val state = mapper.map(card(CaloriesSummary(today = day(500.0, null), recent = emptyList()), TypePhase.FAILED))

        assertEquals("500", content(state)?.total)
    }
}
