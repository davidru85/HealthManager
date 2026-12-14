package com.ruizurraca.healthmanager.core.testing

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** Deterministic record builders: fixed ids, fixed dates, no randomness (README §8). */

fun aStepsRecord(
    day: Int = 13,
    count: Long = 1000,
    startHour: Int = 10,
    durationMinutes: Int = 60,
    offsetSeconds: Int? = 0,
    origin: String = "com.test.watch",
    lastModified: Instant = TestDates.NOW,
    id: String = "steps-$day-$startHour",
): TestStepsRecord {
    val start = TestDates.atDay(day, hour = startHour)
    return TestStepsRecord(
        id = id,
        startTime = start,
        startOffsetSeconds = offsetSeconds,
        endTime = start.plusSeconds(durationMinutes * SECONDS_PER_MINUTE),
        endOffsetSeconds = offsetSeconds,
        originPackage = origin,
        lastModified = lastModified,
        count = count,
    )
}

fun aCaloriesRecord(
    kind: TestCaloriesKind = TestCaloriesKind.TOTAL,
    day: Int = 13,
    kcal: Double = 500.0,
    startHour: Int = 10,
    durationMinutes: Int = 60,
    offsetSeconds: Int? = 0,
    origin: String = "com.test.watch",
    lastModified: Instant = TestDates.NOW,
    id: String = "calories-$day-$startHour-${kind.name}",
): TestCaloriesRecord {
    val start = TestDates.atDay(day, hour = startHour)
    return TestCaloriesRecord(
        id = id,
        startTime = start,
        startOffsetSeconds = offsetSeconds,
        endTime = start.plusSeconds(durationMinutes * SECONDS_PER_MINUTE),
        endOffsetSeconds = offsetSeconds,
        originPackage = origin,
        lastModified = lastModified,
        kind = kind,
        kcal = kcal,
    )
}

fun anExerciseRecord(
    day: Int = 13,
    type: Int = 0,
    title: String? = null,
    startHour: Int = 10,
    durationMinutes: Int = 45,
    offsetSeconds: Int? = 0,
    origin: String = "com.test.watch",
    lastModified: Instant = TestDates.NOW,
    id: String = "exercise-$day-$startHour",
): TestExerciseRecord {
    val start = TestDates.atDay(day, hour = startHour)
    return TestExerciseRecord(
        id = id,
        startTime = start,
        startOffsetSeconds = offsetSeconds,
        endTime = start.plusSeconds(durationMinutes * SECONDS_PER_MINUTE),
        endOffsetSeconds = offsetSeconds,
        originPackage = origin,
        lastModified = lastModified,
        exerciseTypeCode = type,
        title = title,
        notes = null,
    )
}

fun aSleepRecord(
    wakeDay: Int = 15,
    startHour: Int = 23,
    startMinute: Int = 30,
    endHour: Int = 7,
    endMinute: Int = 15,
    stages: List<TestSleepStage> = emptyList(),
    origin: String = "com.test.watch",
    offsetSeconds: Int? = 0,
    lastModified: Instant = TestDates.NOW,
    id: String = "sleep-$wakeDay-$startHour",
): TestSleepRecord {
    val end = TestDates.atDay(wakeDay, hour = endHour, minute = endMinute)
    val startDay = if (startHour > endHour) wakeDay - 1 else wakeDay
    val start =
        TestDates
            .day(
                startDay,
            ).atTime(LocalTime.of(startHour, startMinute))
            .atOffset(ZoneOffset.UTC)
            .toInstant()
    return TestSleepRecord(
        id = id,
        startTime = start,
        startOffsetSeconds = offsetSeconds,
        endTime = end,
        endOffsetSeconds = offsetSeconds,
        originPackage = origin,
        lastModified = lastModified,
        title = null,
        stages = stages,
    )
}

fun aWeightRecord(
    day: Int = 15,
    hour: Int = 8,
    minute: Int = 0,
    kg: Double = 72.4,
    offsetSeconds: Int? = 0,
    origin: String = "com.test.watch",
    lastModified: Instant = TestDates.NOW,
    id: String = "weight-$day-$hour-$minute",
): TestWeightRecord =
    TestWeightRecord(
        id = id,
        time = TestDates.atDay(day, hour = hour, minute = minute),
        offsetSeconds = offsetSeconds,
        originPackage = origin,
        lastModified = lastModified,
        kg = kg,
    )

fun aHeartRateRecord(
    day: Int = 15,
    startHour: Int = 10,
    samples: List<Pair<Int, Int>> = listOf(FIRST_MINUTE to DEFAULT_BPM),
    offsetSeconds: Int? = 0,
    origin: String = "com.test.watch",
    lastModified: Instant = TestDates.NOW,
    id: String = "heart-$day-$startHour",
): TestHeartRateRecord {
    val start = TestDates.atDay(day, hour = startHour)
    return TestHeartRateRecord(
        id = id,
        time = start,
        offsetSeconds = offsetSeconds,
        originPackage = origin,
        lastModified = lastModified,
        samples =
            samples.map { (minute, bpm) ->
                TestHeartRateSample(start.plusSeconds(minute * SECONDS_PER_MINUTE), bpm)
            },
    )
}

fun aRestingHeartRateRecord(
    day: Int = 15,
    bpm: Int = 55,
    hour: Int = 7,
    offsetSeconds: Int? = 0,
    origin: String = "com.test.watch",
    lastModified: Instant = TestDates.NOW,
    id: String = "resting-$day-$hour",
): TestRestingHeartRateRecord =
    TestRestingHeartRateRecord(
        id = id,
        time = TestDates.atDay(day, hour = hour),
        offsetSeconds = offsetSeconds,
        originPackage = origin,
        lastModified = lastModified,
        bpm = bpm,
    )

private const val SECONDS_PER_MINUTE = 60L
private const val FIRST_MINUTE = 0
private const val DEFAULT_BPM = 60
