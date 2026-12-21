# ADR-027: The day's resting heart rate is the mean of its readings

- **Status:** Accepted
- **Date:** 2026-12-21
- **Deciders:** project owner (answered in session, 2026-12-21)
- **Context task:** P5-14

## Context

Health Connect exposes resting heart rate as its own record type, one reading per measurement. The app
asks for it only when `READ_RESTING_HEART_RATE` is granted (optional), maps it to `HcRestingHeartRateRecord`,
and stopped there: `HeartRateApplier` kept only heart-rate series and `HeartRateDayResolver` wrote
`restingBpm = null` in every `daily_heart_rate` row. The value was read and discarded, so the card's resting
line could never appear, and the Play declaration for the permission described nothing.

P5-14 was blocked on one product question: **which reading represents the day** — latest, lowest, mean, or
first? That decides what a health number means, so it is the owner's to answer, not the implementer's.

## Decision

1. **The day's resting value is the mean of every resting reading stored for that day**, computed half-up
   with exact integer arithmetic: `(2*sum + n) / (2*n)`, the same formula the daily sample mean uses.
2. A day with resting readings and no samples still gets a `daily_heart_rate` row: `restingBpm` set, the
   min/avg/max columns null and `samplesCount = 0`. A day with neither is deleted, as before.
3. Readings are stored in `resting_heart_rate_record`, keyed by their Health Connect id, each with its own
   `local_date` from its offset (device zone only when the offset is null). An incoming reading older than
   the stored one is skipped, exactly like a series; a deletion carries only the id, so the row's day is
   read before it goes and marked dirty.
4. Resting readings are not deduplicated across origins: every stored reading counts once. The per-minute
   dedup is a sample rule; a resting reading has no minute to share.

## Rationale

The owner's answer, recorded: the mean. A single resting reading moves by several beats with posture,
caffeine or a bad night, while a day of readings answers for the day; the mean is also the only rule of the
four that uses every measurement the platform stored, so a reading that arrives late changes the day
slightly instead of being ignored.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Latest reading | The most volatile of the four; one measurement taken while sitting still decides the day |
| Lowest reading | Biased downward by any single artifact, and it makes the value depend on how many readings exist |
| First reading | Arbitrary: the order of the day's readings says nothing about which one represents it |
| Drop the permission and the value | Leaves a granted permission that shows nothing, and removes a number the card was designed to show |

## Consequences

- The value moves when a late reading arrives, because the mean includes it. That is intended: it is a
  day's value, not a snapshot.
- A day whose readings are all deleted loses its resting value; if it has no samples either, its row goes.
- The mean can land on a value between two readings, which a user cannot have measured. It is a summary,
  like the daily average, and is presented as one ("Resting 58").
- The card, the heart-rate list and the heart-rate day detail read `restingBpm` through the existing
  mappers. The detail gained one line and a resting-only branch: without them it opened from a resting-only
  list card and said "No readings this day" over a day whose resting value the list had just shown.

## Verification

- `HeartRateRestingMeanTest`: three readings of 52, 58 and 63 answer **58** (latest would be 63, lowest and
  first 52); 60 and 61 answer 61 (half-up); a day with samples and resting carries both; deleting the only
  reading removes the row.
- `HeartRateDayMapperTest`: a resting-only day maps to the resting value with no average, range or count.
- `HeartRateDayScreenTest`: that day draws the resting line and neither the chart nor the "no readings" line.
- Mutation: replacing the mean with the latest reading fails the test (`expected:<58> but was:<63>`), and
  dropping the resting value from the detail mapper fails it with `expected:<"58 bpm"> but was:<null>`.
