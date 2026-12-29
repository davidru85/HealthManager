package com.ruizurraca.healthmanager.feature.weight

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.domain.format.UnitSystemResolver
import com.ruizurraca.healthmanager.core.domain.usecase.TypeCard
import com.ruizurraca.healthmanager.core.domain.usecase.WeightSummary
import com.ruizurraca.healthmanager.core.model.TypePhase
import java.time.LocalDate
import kotlin.math.abs

/**
 * The weight rules:
 *
 * - the latest non-duplicate entry supplies the value and its date; `today` comes from the caller so
 *   the label is testable around month, year and DST boundaries.
 * - the trend compares with the previous entry. Its direction comes from the exact sign, so 0.0 kg is
 *   UNCHANGED rather than a rounding artefact. The screen shows an icon as well as the arrow, so it is
 *   never colour alone.
 * - no previous entry means no trend, not a zero trend.
 */
class WeightCardMapper(
    private val formatters: Formatters,
    private val units: UnitSystemResolver,
    private val unitsOverride: com.ruizurraca.healthmanager.core.model.UnitSystem?,
    private val region: String?,
    private val today: LocalDate,
) {
    fun map(card: TypeCard<WeightSummary>): WeightCardUiState {
        val content = card.content?.let { toContent(it) }
        return when (card.phase) {
            TypePhase.PERMISSION_MISSING -> WeightCardUiState.PermissionMissing(cached = content)
            // Saved data stays on screen exactly as it is while the import runs behind it.
            TypePhase.IMPORTING -> importingOf(card, content)

            TypePhase.FAILED ->
                content?.let { WeightCardUiState.Content(it) }
                    ?: WeightCardUiState.Failed(
                        card.lastError ?: com.ruizurraca.healthmanager.core.model.SyncFailure
                            .Unexpected("Unknown"),
                    )
            TypePhase.NEVER_SYNCED ->
                content?.let { WeightCardUiState.Content(it) } ?: WeightCardUiState.NotSynced
            TypePhase.UP_TO_DATE ->
                content?.let { WeightCardUiState.Content(it) } ?: WeightCardUiState.NoData
        }
    }

    private fun toContent(summary: WeightSummary): WeightContent? {
        val latest = summary.latest ?: return null
        val unitSystem = units.resolve(unitsOverride, region)
        val delta = summary.previous?.let { latest.kg - it.kg }
        return WeightContent(
            value = formatters.formatWeight(latest.kg, unitSystem),
            date =
                when (latest.localDate) {
                    today -> WeightDate.Today
                    today.minusDays(1) -> WeightDate.Yesterday
                    else -> WeightDate.Absolute(formatters.dates.shortDate(latest.localDate))
                },
            trend =
                delta?.let {
                    val magnitude = formatters.formatWeight(abs(it), unitSystem)
                    WeightTrend(
                        magnitude = magnitude,
                        direction =
                            when {
                                // The arrow must agree with the figure beside it.
                                magnitude == formatters.formatWeight(0.0, unitSystem) -> TrendDirection.UNCHANGED
                                it > 0.0 -> TrendDirection.UP
                                it < 0.0 -> TrendDirection.DOWN
                                else -> TrendDirection.UNCHANGED
                            },
                    )
                },
        )
    }

    private fun importingOf(
        card: TypeCard<WeightSummary>,
        content: WeightContent?,
    ): WeightCardUiState =
        content?.let { WeightCardUiState.Content(it) }
            ?: card.importProgress?.let { WeightCardUiState.Importing(it, null) }
            ?: WeightCardUiState.Loading
}
