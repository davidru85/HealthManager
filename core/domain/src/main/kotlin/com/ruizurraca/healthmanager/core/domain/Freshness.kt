package com.ruizurraca.healthmanager.core.domain

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

/** Age of the last successful sync, with the 24-hour stale boundary (strictly greater is stale). */
sealed interface Freshness {
    data object Never : Freshness

    data class Fresh(
        val age: Duration,
    ) : Freshness

    data class Stale(
        val age: Duration,
    ) : Freshness
}

sealed interface AgeBucket {
    data object JustNow : AgeBucket

    data class Minutes(
        val n: Int,
    ) : AgeBucket

    data class Hours(
        val n: Int,
    ) : AgeBucket

    data class Days(
        val n: Int,
    ) : AgeBucket
}

class FreshnessEvaluator(
    private val clock: Clock,
) {
    fun evaluate(lastSuccessAt: Instant?): Freshness {
        if (lastSuccessAt == null) return Freshness.Never
        val age = Duration.between(lastSuccessAt, clock.instant())
        val clamped = if (age.isNegative) Duration.ZERO else age
        return if (clamped > DomainConstants.STALE_AFTER) Freshness.Stale(clamped) else Freshness.Fresh(clamped)
    }
}

fun Duration.toAgeBucket(): AgeBucket =
    when {
        this < ONE_MINUTE -> AgeBucket.JustNow
        this < ONE_HOUR -> AgeBucket.Minutes(toMinutes().toInt())
        this < ONE_DAY -> AgeBucket.Hours(toHours().toInt())
        else -> AgeBucket.Days(toDays().toInt())
    }

/** Milliseconds from [now] to the next local midnight in [zone]; strictly positive and DST-aware. */
fun millisUntilNextLocalMidnight(
    now: Instant,
    zone: ZoneId,
): Long {
    val zoned = now.atZone(zone)
    var nextMidnight: ZonedDateTime = zoned.toLocalDate().plusDays(1).atStartOfDay(zone)
    if (!nextMidnight.isAfter(zoned)) {
        nextMidnight = zoned.toLocalDate().plusDays(2).atStartOfDay(zone)
    }
    return Duration.between(zoned, nextMidnight).toMillis()
}

private val ONE_MINUTE: Duration = Duration.ofMinutes(1)
private val ONE_HOUR: Duration = Duration.ofHours(1)
private val ONE_DAY: Duration = Duration.ofDays(1)
