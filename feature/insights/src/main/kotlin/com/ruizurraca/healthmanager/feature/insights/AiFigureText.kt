package com.ruizurraca.healthmanager.feature.insights

import com.ruizurraca.healthmanager.core.domain.format.Formatters
import com.ruizurraca.healthmanager.core.model.UnitSystem
import java.time.Duration
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** One way to write each kind of number, from values that are already in the reader's unit. */
internal class AiFigureText(
    private val format: Formatters,
) {
    fun steps(value: Double) = format.formatSteps(value.roundToLong())

    fun kcal(value: Double) = "${format.formatKcal(value)} kcal"

    fun bpm(value: Double) = "${format.formatBpm(value.roundToInt())} bpm"

    fun minutes(value: Double) = format.formatDuration(Duration.ofMinutes(value.roundToLong()))

    /** The facts are already in the reader's unit, so nothing is converted here. */
    fun weight(
        value: Double,
        unit: UnitSystem,
    ) = "${format.formatWeightValue(value, UnitSystem.METRIC)} ${format.weightUnit(unit)}"

    fun signedWeight(
        value: Double,
        unit: UnitSystem,
    ) = format.formatSignedWeight(value, UnitSystem.METRIC).substringBeforeLast(' ') + " " + format.weightUnit(unit)
}

internal fun tile(
    label: Int,
    value: Double?,
    text: (Double) -> String,
    difference: AiDifference? = null,
) = value?.let { AiTile(label, AiValue.Text(text(it)), difference) }

internal fun against(
    value: Double?,
    other: Double?,
    text: (Double) -> String,
    words: Words = Words.USUAL,
): AiDifference? {
    if (value == null || other == null) return null
    val apart = value - other
    val amount = text(abs(apart))
    return when {
        amount == text(0.0) -> AiDifference(null, words.same, "")
        apart > 0 -> AiDifference(true, words.more, amount)
        else -> AiDifference(false, words.less, amount)
    }
}

internal enum class Words(
    val more: Int,
    val less: Int,
    val same: Int,
) {
    USUAL(R.string.ai_more_than_usual, R.string.ai_less_than_usual, R.string.ai_same_as_usual),
    BEFORE(R.string.ai_more_than_before, R.string.ai_less_than_before, R.string.ai_same_as_before),
}
