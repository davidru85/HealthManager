# ADR-024: Hourly aggregates are stored in Room

- **Status:** Proposed
- **Date:** 2026-12-19
- **Deciders:** project owner (P12-01)
- **Context task:** P12-01

## Context

Two phase-12 screens need per-hour data that nothing stores today:

- **Steps day detail** draws one bar per hour of a day, a running-total line and the peak hour.
- **Calories list** shows one card per local clock hour, never one per record.

The project has one hard rule about these two types (definition, non-negotiable principle 6): values come
from the Health Connect **aggregate**, never from summing `steps_record` or `calories_record`. The existing
tables hold a daily aggregate (`daily_steps`, `daily_calories`) and the raw records; neither answers
"how many steps between 09:00 and 10:00" without either a per-hour Health Connect call at render time (slow,
needs the SDK from the UI, fails offline) or a local sum of records (forbidden and wrong: overlapping
sources would double-count).

Two alternatives were rejected before this ADR:

- **Aggregate on demand** every time the detail opens: one SDK call per screen open, a network-less but
  still expensive path, and it breaks the "Room is the UI's single source of truth" rule.
- **Sum the raw records locally**: forbidden by principle 6 and wrong across sources.

## Decision

Store hour buckets in Room, in two tables, written only by the sync engine:

```sql
hourly_steps(local_date, hour 0..23, total, computed_at_epoch_ms)          primary key (local_date, hour)
hourly_calories(local_date, hour 0..23, total_kcal NULL, active_kcal NULL, computed_at_epoch_ms)
                                                                           primary key (local_date, hour)
```

1. Values come from Health Connect `aggregateGroupByDuration` with a one-hour `Duration` slicer and
   `LocalDateTime` ranges (never `Instant`, never `Period`), through `HealthConnectDataSource.aggregateHourly`.
2. A dirty day recomputes its daily row **and** its hours in the same flow: one aggregate call per contiguous
   group of at most 31 days, then one write transaction that deletes the group's hours and inserts the new
   ones. A hour with no bucket loses its row; a real zero is stored as `0`.
3. A one-shot backfill after the migration fills the window each screen reads (calories 30 days, the rest of
   the covered types 365), in chunks of at most 30 days, newest first, resumable, honouring the existing
   quota and retry handling.
4. The schema goes from version 1 to version 2 with a real `Migration(1, 2)`, its test and the exported
   `2.json`. No destructive fallback. `1.json` is never edited.
5. Type deletion, a full wipe and the retention worker delete the hours with the rest of the type's data.

## Rationale

- Room stays the single source of truth: the screens read Room, never Health Connect.
- The aggregate is computed once per dirty day, by the component that already owns aggregation, in the same
  transaction boundary that already exists.
- The cost is bounded: two narrow tables, keyed by day and hour, 24 rows per active day at most.

## Consequences

- The engine gains one call per drain, not one per hour.
- The schema version moves to 2 earlier than a "first distributed build" would have forced; SC-70 records
  that in-place editing of the schema stops here.
- A day that Health Connect reports without buckets has no hourly rows: the steps detail hides its chart
  rather than drawing zeros, and the calories list shows no card for that hour.
- DST days may not have 24 buckets. V-13 records what the device returns; if two buckets map to the same
  (`local_date`, `hour`) the implementation stops and asks rather than summing them.

## Verification

- `Migration1To2Test` upgrades a seeded version-1 database and asserts both tables, their keys and indices.
- `HourlyDayWriterTest` asserts one aggregate call per group, bucket-to-hour mapping, deletion of stale
  hours and a real zero preserved.
- `verifyProjectRules -Phm.migrations=true` proves `1.json` and `2.json` are consecutive and that the
  migration and its test exist.
- V-13 (device, DST) and V-14 (SDK bucket boundaries) record the observations this ADR cannot prove in a JVM
  test.
