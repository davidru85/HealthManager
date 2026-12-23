# ADR-024: Hourly aggregates are stored in Room

- **Status:** Accepted
- **Date:** 2026-12-19
- **Deciders:** project owner (P11-01)
- **Context task:** P11-01

## Context

Two phase-11 screens need per-hour data that nothing stores today:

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
hourly_steps(bucket_start_epoch_ms, local_date, hour 0..23, utc_offset_seconds, total, computed_at_epoch_ms)
                                                            primary key (bucket_start_epoch_ms), index (local_date)
hourly_calories(bucket_start_epoch_ms, local_date, hour 0..23, utc_offset_seconds, total_kcal NULL,
                active_kcal NULL, computed_at_epoch_ms)      primary key (bucket_start_epoch_ms), index (local_date)
```

**Amended 2026-12-20 by P11-08 (decision D-02).** The key is the bucket's **real start instant**, not the
wall-clock hour. `local_date`, `hour` and `utc_offset_seconds` are derived at write time from the offset Health
Connect returns with the bucket, and `local_date` keeps a non-unique index for the dashboard queries. The
original key `(local_date, hour)` made a repeated local hour impossible to store: on a DST fall-back day two
platform buckets share hour 2, and on any westbound trip two local hours repeat. Keyed by hour, one value was
silently overwritten; the two buckets are distinct real hours, not duplicate data, so storing both and summing
them into the daily total is correct.

1. Values come from Health Connect `aggregateGroupByDuration` with a one-hour `Duration` slicer and
   `LocalDateTime` ranges (never `Instant`, never `Period`), through `HealthConnectDataSource.aggregateHourly`.
2. A dirty day recomputes its daily row **and** its hours in the same flow: one aggregate call per contiguous
   group of at most 31 days, then one write transaction that deletes the group's hours and inserts the new
   ones. A hour with no bucket loses its row; a real zero is stored as `0`.
   The range never passes **now** in the device zone: Health Connect derives basal energy for hours that have
   not happened yet, and a day whose group starts after now asks for nothing instead of failing the
   "empty hourly range" check.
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
- The cost is bounded: two narrow tables, 23 to 25 rows per active day, one row per real bucket.

## Consequences

- The engine gains one call per drain, not one per hour.
- The schema version moves to 2 earlier than a "first distributed build" would have forced; SC-70 records
  that in-place editing of the schema stops here.
- A day that Health Connect reports without buckets has no hourly rows: the steps detail hides its chart
  rather than drawing zeros, and the calories list shows no card for that hour.
- DST days have 23 or 25 buckets, and so does any day that crosses a time-zone change. Because the key is the
  instant, none of them collide: `HourlyDayWriterDstTest` asserts 25 rows on 2026-10-25 and 23 on 2026-03-29 in
  `Europe/Madrid`, and a Madrid-to-Canaries day keeps both repeated local hours.
- The schema moves from 2 to 3 with a real `Migration(2, 3)`, its test and the exported `3.json`. Old rows knew
  only the local hour and no offset, so the migration carries them with `utc_offset_seconds = 0` and their stored
  local date as the instant: **non-destructive but not faithful**. The next sync of a day rewrites them; until
  then a DST day may be shifted. Any range containing a transition must be re-synced after the upgrade, which is
  recorded in V-13.
- UI reads order by `bucket_start_epoch_ms` and are positional: the labels print the bucket's own local hour, a
  repeated hour within one local day is disambiguated (`02:00–03:00 (2nd)`), and no axis assumes 24 slots.

## Verification

- `Migration1To2Test` upgrades a seeded version-1 database and asserts both tables, their keys and indices.
- `Migration2To3Test` upgrades a seeded version-2 database, asserts every row survives with `utc_offset_seconds`
  = 0, and proves two buckets sharing hour 2 are both storable under the new key. It also seeds rows on
  the 21st at 10h and the 22nd at 00h, the pair the first version of the migration collapsed into one
  integer (`day * 1_000_000 + hour * 100_000`), and asserts both survive: the migration now derives the
  instant with `strftime` instead of packing date and hour by hand.
- `HourlyDayWriterTest` asserts one aggregate call per group, bucket-to-hour mapping, deletion of stale
  hours and a real zero preserved.
- `verifyProjectRules -Phm.migrations=true` proves `1.json` and `2.json` are consecutive and that the
  migration and its test exist.
- V-13 (device, DST) and V-14 (SDK bucket boundaries) record the observations this ADR cannot prove in a JVM
  test.
