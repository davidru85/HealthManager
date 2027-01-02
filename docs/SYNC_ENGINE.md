# Sync engine

Condensed from `HealthManager_definition.md`; the definition prevails if they diverge.

## Components

`SyncEngine` runs every registered `TypeSyncer` in `SYNC_ORDER`, one at a time, behind a
process-wide `Mutex`: a second trigger waits for the in-flight run instead of starting its own, and
joins it; only a permission grant queues a run of its own.
A type whose `requiredPermissions` are not all granted is skipped and the rest still run; when
Health Connect is unavailable the whole run reports `skippedUnavailable` and touches nothing.
`recompute(type)` requires exactly one runner for that type and only drains local pending days.

- **`SyncCoordinator`** (application scope): receives triggers, throttles, guarantees one sync at a time, owns the process-wide `SyncStatus` every trigger publishes, and exposes `runExclusive` (a second mutex held for a whole run) for a wipe or a source-priority recompute so neither can interleave with a sync. Before a run starts it asks `mayRun`: with onboarding incomplete (a wipe returned the app to onboarding, QA-004) or the app unlinked (QA-003), the run reads and writes nothing, publishes `Idle` and returns an empty report, so a history request queued before the wipe cannot re-import into the emptied database.
- **`SyncEngine`**: checks availability and permissions, runs permitted types' syncers sequentially.
- **`TypeSyncer`** (Strategy): `sync(trigger)`. One per type, each owning its own initial import, incremental and resync: the recovery window differs per type (heart rate reconciles series ids, calories reconciles an optional class), so a shared runner would have to ask each of them which path to take. The shape is identical by convention and enforced by one recovery test per type.
- **`DailyAggregator`**: drains `dirty_day`, groups contiguous days into ranges of <= 31 days, one aggregation call per range.
- **`HourlyDayWriter`**: called by `StepsDayWriter` and `CaloriesDayWriter` after the daily write of the same drain. One `aggregateHourly` call per contiguous group of <= 31 days, then one transaction that deletes the group's hours and writes the buckets (ADR-024). A failure propagates before the syncer clears `dirty_day`, so the days stay queued.

## Health Connect constraints that drive the design

- Changes tokens expire after 30 days unused. One token per type.
- `DeletionChange` carries only the id → keep id + dates in Room.
- Foreground-only reads unless `READ_HEALTH_DATA_IN_BACKGROUND` granted and feature available.
- Without the history permission only 30 days before the first grant are readable.
- Quotas exist, figures unpublished → changelog over re-reads, batch aggregates, backoff.
- HC aggregation dedups by app priority only for Activity and Sleep; other types sum all sources.
- Period aggregates require `LocalDateTime` (an `Instant` throws `IllegalStateException`).
- Total calories includes basal; active excludes it.

## Run order: today, types, settle, recent, backfill

One run is `SyncRunner` under `SyncCoordinator`, and its passes are fixed (ADR-031, ADR-032):

1. **Today.** `SyncPasses.today()` calls `SyncEngine.readWindow(TimeWindow(startOfLocalDay, now))`,
   which reads every permitted type and applies what is there **without touching the changes token or
   the import cursor**: each page is applied with `nextToken = null` and `cursor = null`, and a type
   that has no token yet stores one before its first read. The days the pass dirtied are recomputed with
   the syncer's own helper, so the daily rows and the dashboard update before any 7-day block runs.
2. **Per-type sync.** `engine.syncAll(trigger)`, unchanged: initial import, incremental with the changes
   log, expired-token recovery.
3. **Settle.** `HistorySettle.settle(type)` compares the requested depth with what the type has finished
   importing and marks a finished load as loaded, so the list footer stops spinning.
4. **Recent.** `SyncPasses.recent()` re-reads the previous 30 days, today excluded, at most once per
   local day and per type. A type is included only when its initial import completed and it was not read
   today; without the history permission the window start is never older than 30 days. The same
   token-preserving read is used, and the date is stored **only for the types the read actually
   returned**, so a failure retries the same day.
5. **Hourly backfill.** `HourlyBackfill.runIfNeeded()`, unchanged (§3).

Rules that hold across the passes:

- **No preemption.** A trigger during a run joins it (one `Mutex`, one `Deferred`); the passes never
  cancel a running import, and an open during a 3-month or 1-year load waits for it.
- **The passes never delete and never mark success.** Deletions and reconciliation belong to the changes
  log; `readWindow` only logs the type and the error class of a failing syncer and continues with the
  next one.
- **Idempotence.** Applying the same window twice leaves the database identical; the conditional upsert
  and the dirty-day set make a repeated today or recent pass a no-op on Room.
- **One run at a time.** The passes run inside the same `runExclusive` block as `syncAll`, so a wipe or a
  source-priority recompute cannot interleave with them.

## 1. Initial load (per type)

1. Permission missing → mark `PermissionMissing`, next type.
2. Request changes token **first**; store in `sync_state`.
3. Window: the type's requested depth, 30 days until the user loads more from its list and 3 or 12 months afterwards (ADR-032), capped at 30 days without the history permission. Persist fixed start/end bounds in the token transaction. Every later run compares the stored bounds with the window its grants and settings give today, and re-opens the import when it has grown (history granted, longer range): the token is kept and the cards stay in their importing phase with the cached content. A re-opened import has no bounds until its first block commits, so a stored block total is only reused when its window is stored too; otherwise it is recomputed. Without that, a window that widens and then narrows again combined the new bounds with the old total and `ImportPlanner` rejected every run.
4. 7-day blocks, **newest first**, paged; oldest block clipped to the persisted start. Each block's days are aggregated or resolved **before the next block is read** (ADR-030), so the lists and the dashboard fill block by block instead of at the end of the range.
5. Each page = one transaction (upsert + dirty days). Cursor/counters commit only after the block's successful recompute.
6. Interrupted → resume from last completed block (idempotent).
7. Finish: `initial_sync_completed_at`, recompute days, immediate incremental pass.

## 2. Incremental

Loop `changes(token)`; if `tokenExpired` → resync. Per page, in one transaction: apply upserts (mark old + new day dirty), apply deletions (read dates before deleting), enqueue dirty days, save the next token. After the last page: `aggregator.drain(type)` then `markSuccess`. If aggregation fails the days stay in `dirty_day`. Heart rate is the exception (ADR-033): the token is saved in its own write after the page was applied, which is safe because applying a page is idempotent. A heart-rate page is applied in transactions of at most 50 series (ADR-033); records that touch a condensed day share one transaction.

A token only delivers the record classes it was issued for. Calories reissues it whenever the granted class set changes; heart rate reissues it when `RESTING_HEART_RATE` was covered and the grant is gone. A resumed initial import reuses the stored token only when its class signature still matches, and otherwise requests a new one and re-reads the blocks.

## 3. Backfilled data

The changelog is ordered by write time, not record time, so backdated records arrive as ordinary upserts; their days are enqueued and recomputed.

**One-shot hourly backfill (ADR-024, P11-07).** After the engine's run and inside the same
`runExclusive` block, `SyncRunner` calls `HourlyBackfill.runIfNeeded()`. It fills the `[Q7]` window
(steps 365 days, calories 30) in chunks of at most 30 calendar days, newest first, writing each chunk
through the same `HourlyDayWriter` a dirty day uses, so the result is identical to a normal drain.
The cursor for each type is stored only after its chunk's transaction returned and the `done` flag
only after the oldest chunk of both types completed; a quota, transient or permission failure leaves
both untouched and the next sync resumes without a gap or a duplicate. A failure is logged as a
class-only line and never marks a type failed: the backfill is not a sync. A quota is one of those
failures: the platform reports it as an `IllegalStateException`, which is caught alongside the
transient and permission errors. A Room failure (`SQLiteException`, a full or unwritable database) is
caught too: it used to escape `runIfNeeded()` and fail the whole run the backfill rides on, costing
that run's synced types for something the next sync would have retried (QA-022). Nothing runs on a
ViewModel's path and no second WorkManager job exists.

## 4. Expired token

1. New token first.
2. Re-read from (`last_success_at` - 30 days) to now, capped by history permission; blocks, paged. Changed optional-permission signature requires full permitted-history reconciliation.
3. Upsert everything; delete local records in the exact epoch window whose ids did not appear for that same SDK record class. Never delete newer same-day or other-class records.
   "In the window" means **contained**, not overlapping: `idsInWindow` requires `start >= windowStart AND end <= windowEnd`. A night that began before the window was never covered by the re-read — `TimeRangeFilter.between` is specified for records inside the range, not for intervals that start outside it — so overlap would delete it on every resync (QA-017). Containment is safe under either reading of the provider: a record that sticks out of the window stays until a window covers it whole, which is one sync later, never a deletion.
4. Mark every day in the window dirty; recompute.

Prevention: hourly background sync; local reminder after 25 days without sync. Because the reminder needs `POST_NOTIFICATIONS` (ADR-007), onboarding asks for that grant when the user finishes without background access; the answer never blocks the flow.

Source-priority changes run under the coordinator lock and recompute the last 30 days (ADR-011). Older retained-bucket days follow P6-06's deterministic per-bucket origin selection without claiming restoration of deleted detail.

## 5. Day recomputation

| Type | Method |
| --- | --- |
| Steps | `aggregateGroupByPeriod`, `COUNT_TOTAL`, `LocalDateTime` range, `Period.ofDays(1)` |
| Calories | Same with `ENERGY_TOTAL` (+ `ACTIVE_CALORIES_TOTAL`) in one request |
| Heart rate | Local summary (min/avg/max/count) from preferred source's samples; older days select the highest-priority origin present per 5-minute bucket, then aggregate selected buckets. No cross-origin sum. Resting readings are stored one row per reading and the day's value is their mean, half-up (ADR-027), so a resting-only day still has a row |
| Sleep | Local from sessions + stages, assigned to wake-up day; cross-check `SLEEP_DURATION_TOTAL` |
| Exercise | List of the day's sessions (deduped) |
| Weight | Day's latest value from preferred source |

Days HC does not return = "no data", never zero.

**Hourly rows (ADR-024).** The same drain also recomputes the day's hours for steps and calories:
`aggregateGroupByDuration` with a one-hour `Duration` slicer (never a `Period`) on the same whole-day
`LocalDateTime` range, one call per contiguous group, into `hourly_steps` / `hourly_calories`. The local
hour comes from the bucket's own `startTime` plus its `zoneOffset`, so a record from another zone lands on
the clock hour the user saw and a DST day keeps both of its repeated hour. The bucket is half-open,
`[start, start + 1 h)`: a record at `10:00` belongs to hour 10. A bucket whose metric map lacks the type's
metric is skipped, and a day with no bucket has **no** hourly row (never zero); a real zero is stored as
`0`. V-14 records the artifact, the boundary rule and the DST consequence.

## 6. Write rules

1. Conditional upsert in Kotlin (`last_modified` equal or newer).
2. Moved record → old and new day dirty.
3. Children replaced as a block.
4. `IN` chunked at 500.
5. Heart rate retention: samples > 30 days condensed into per-origin 5-minute buckets (min/exact integer bpm sum/mean/max/count), then deleted; buckets and daily summaries kept forever. A sample that arrives after its day was condensed is written straight into a new per-origin bucket; if that origin already has a bucket for the slot, the sample is taken as counted and dropped. A source-priority change recomputes days that exist only as buckets: `HeartRateDao.distinctDates` unions `heart_rate_sample` with `heart_rate_bucket`, so a fully condensed day is not skipped. The day resolver loads every sample of the days it is given, so the syncer hands it one day per call. Only days that ended before the cutoff in the device zone are condensed. When a deletion or an edit touches a condensed day, the syncer reads that day again **before** it applies the page and replaces the day's buckets and samples in one transaction; it does so only with the history permission, and a read that throws leaves the summary and the token untouched so the next run retries.

## 7. Triggers

| Trigger | Condition |
| --- | --- |
| Foreground (`ON_START`) | onboarding completed, and either > 5 min since last success or the stored type states disagree with the grants |
| Pull to refresh / button | always |
| Periodic (unique, UPDATE, 1 h default, ADR-047) | background permission + feature + battery not low |
| Permissions just granted | `onboardingCompleted` flips to true, or a foreground entry finds a granted type cached as `PermissionMissing` (or never read), or a type cached as readable is no longer granted |
| Expiry reminder | no background permission and 25 days without sync |
| Load more pressed | the user asked for the next depth of that type from its list; not throttled; application scope (ADR-032) |

No trigger reads Health Connect while onboarding is incomplete: the guard is in
`ForegroundSyncRegistration`, and `BackgroundSyncController` already gated on the same flag. After a
wipe, nothing is imported until the user finishes onboarding again.

The periodic worker does nothing, and touches no `sync_state` row, when the background read
permission or feature is missing: it returns success without calling the coordinator, so a device
without the grant is not reported as a failed run every hour.

`PERMISSIONS_GRANTED` is **not throttled**, exactly like `MANUAL`: a grant or revocation that the
stored state does not show yet must reach the screen without waiting for the five-minute window.
The permission dialogs only pause the activity, so no `onStart` follows a grant, and the flag
transition above is the only event that sees it.

P7-04 named `:app/navigation/OnboardingExternalActions.kt` as the owner of the first-sync request;
that file does not exist. `ForegroundSyncRegistration` owns the trigger, which is also what keeps it
out of a ViewModel whose scope dies with the onboarding navigation.

Concurrency: process-wide `Mutex`; a trigger during a run joins it (same `Deferred`), except
`PERMISSIONS_GRANTED`: the engine reads the granted permissions once per run, so a grant that arrived
while a run was in flight would be missed. That trigger waits on the run `Mutex` and runs again
(POT-002). A run whose owning caller is cancelled cancels the joiners and publishes `Idle`, so the
progress line and the Settings "Sync now" button do not stay disabled until the next trigger.

## 8. Error handling

| Situation | Response |
| --- | --- |
| HC unavailable | `Unavailable`, cache only, onboarding notice. **Permissions are not re-read**: a provider that is unavailable answers `getGrantedPermissions` with nothing, and reading that as six revocations offered to delete every type's data during an outage and left the cards looking unreadable. The cached snapshot stands until the service answers, and the real revocation is noticed on the first refresh after it returns (QA-021) |
| HC unavailable at first launch | The snapshot becomes the empty state: nothing is cached and nothing was ever granted |
| Background read unavailable | Degraded mode (ADR-007) |
| Type permission revoked | Skip type, `PermissionMissing`, keep cache |
| In-app unlink | The platform keeps reporting the grants until the process dies, so `HealthAccessRepositoryImpl` reports no grants for the rest of the process and clears `lastGrantedTypes`: no retention question is raised, and the cached cards read `PermissionMissing` (P9). `isUnlinked` is the same flag seen from the sync path (QA-003): the coordinator's `mayRun` refuses every run until the app asks for access again, so a refresh after an unlink reads nothing and the dialog's promise ("the app will stop reading your data") holds for the rest of the process. The repository is a singleton (QA-006), so every consumer sees the one flag |
| Backgrounded read without permission (`SecurityException`) | Treat as interruption; maps to `PermissionMissing`. Verified V-04a on the AVD: the emulator grants background reads implicitly, so the exception itself was not observed; the type is the documented SDK contract |
| Quota exhausted | Map to `QuotaExceeded` and keep `dirty_day`. The library surfaces the platform `ERROR_RATE_LIMIT_EXCEEDED` as an `IllegalStateException` wrapping the `HealthConnectException`, so the mapper reads that cause's `errorCode`; any other `IllegalStateException` is still `Unexpected`. V-04b: 5 000 sequential aggregate calls produced **no** exception, so the code path has not been observed on a device; class names are still never matched |
| `RemoteException` / `IOException` | `Transient`: WorkManager retries the periodic run, up to `SYNC_MAX_RETRIES` |
| Token expired | Resync |
| Room error (`SQLiteFullException`...) | Abort, report in UI |
| Any failure outside a syncer (`SQLiteException` from `dirty_day` or the permission probe, an `IllegalArgumentException` from pagination, a failing throttle read) | Classified by the coordinator exactly like a syncer's: `sync` raises only `SyncRunFailure` and the status becomes `Failed`, never a raw exception with the status left `Running`. `SQLiteException` maps to `Unexpected("SQLiteException")`; `SQLiteFullException` keeps mapping to `StorageError` (QA-016) |
| A screen's action is cancelled (the user navigated away) | **Not** a failure. `runCatching` catches `CancellationException` too, so `onFailure { error.value = … }` reported an action that never happened and kept the coroutine running after cancellation. A screen-level `reportingFailuresAs(error) { … }` helper rethrows cancellation and reports only real failures; `ManualSync.kt` and `PermissionViewModel` already did this inline (QA-020) |

## 9. Cross-source deduplication

Steps and calories: HC aggregate. Others: own priority + overlap detection. Duplicates are **stored** and flagged `duplicate_of`; never deleted. Priority change recomputes locally and enqueues affected days.

| Type | Rule | Shown |
| --- | --- | --- |
| Sleep | Different origins overlapping >= 50 % of the shorter | Highest-priority source |
| Exercise | Same rule, same or generic exercise type | Highest-priority source |
| Heart rate | Per minute, samples from several sources | Highest-priority source's samples |
| Weight | Different origins <= 10 min apart | Highest-priority source |

`source_priority(data_type, origin_package, rank)`; new origins appended in order of appearance; user reorders in Settings.

## 10. Sleep specifics

- Day = local date of session end (using the record's own offset).
- Nap: starts 09:00-20:00 local and lasts < 3 h; kept separate.
- Night sessions from the same origin with gap < 2 h merge into one night (gap counts as awake), assigned to the last session's wake-up day.
- Stages optional; show "no stages" when missing.
- Asleep time: a session without stages is asleep for its whole span; a session with stages contributes only its
  asleep stages (`LIGHT`, `DEEP`, `REM`, `SLEEPING` and `UNKNOWN`, the last two counted as Light by
  `[Q10]=B`). The decision is per session, so one staged half cannot hide the recorded awake time of the other.
- Overlaps: sessions are sorted by start and the group runs to the latest end. A session starting before that
  end (a negative gap) belongs to the same night, and time covered twice is counted once: in-bed is the span and
  asleep is the union of the asleep intervals.
- Detail: the night detail of a session is the night this section defines, from that session's own origin, so
  the header, in-bed and asleep figures are the card's. A nap's detail is the nap alone. Sessions of the same
  wake date from other origins, and later separate nights, are not part of it.

## 11. Hourly aggregates (phase 11)

ADR-024. Two tables, `hourly_steps` and `hourly_calories`, keyed by (`local_date`, `hour` 0..23), answer the
steps detail and the calories list. Nothing in the UI or in a repository ever sums `steps_record` or
`calories_record` (principle 6); the hourly values come from the Health Connect aggregate like the daily ones.

- **Storage.** `hourly_steps` and `hourly_calories` exist from schema version 2 (P11-04). Both are keyed by
  (`local_date`, `hour`) with an index on `local_date`; a hour with no bucket has no row, a real zero is `0`, and
  `hourly_calories`' two energy columns are null when that figure was not recorded or not permitted. The tables
  ship empty: the writer (P11-06) and the one-shot backfill (P11-07) fill them, never the migration.
- **Read.** `HealthConnectDataSource.aggregateHourly(type, start, endExclusive, recordClasses)` uses
  `AggregateGroupByDurationRequest` with a **one-hour `Duration`** slicer on a `LocalDateTime` range. Steps map
  `StepsRecord.COUNT_TOTAL`; calories map `TotalCaloriesBurnedRecord.ENERGY_TOTAL` always and
  `ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL` only when the optional permission is granted, in the same
  request. A type with no hourly mapping throws, as `aggregateDaily` does.
- **Write.** A dirty day recomputes its daily row and its hours in the same drain, one aggregate call per
  contiguous group of at most 31 days (`groupContiguousDays`), then one transaction that deletes that group's
  hours and inserts the new ones. An hour with no bucket loses its row; a real zero is stored as `0`; calories
  keep `total_kcal`/`active_kcal` nullable. `computed_at_epoch_ms` is the injected clock.
- **Backfill.** After the migration, one one-shot pass fills the last 30 days for both hourly-backed types
  (older days get their hourly rows from the import's own drain), in chunks of at most 30 days,
  newest first. The cursor is persisted only
  after a chunk's transaction returns, so a kill resumes without a gap or a duplicate; quota and transient
  failures leave the cursor — an `IOException`, a `SecurityException` and a binder `RemoteException` alike, all
  three resumable and none of them failing a run whose engine already succeeded; a wipe clears the cursor and
  the flag. It runs inside `SyncCoordinator`'s exclusive lock, after the engine run, and never blocks the first
  frame.
- **Deletion.** A dirty day's hours are deleted with the day; `deleteLocalData(type)` and the full wipe delete
  the type's hours too. A per-type delete of steps or calories also clears that type's backfill cursor and the
  shared done flag: the pass is one-shot, so without the reset a later grant would never refill the hours.
- **DST.** A 23- or 25-hour day may not have 24 buckets. V-13 records what the device returns; if two buckets
  land on the same (`local_date`, `hour`), the implementation stops and asks rather than summing or overwriting.
- **Boundary.** V-14 verifies the SDK's bucket boundaries against the artifact before P11-05 writes a line of
  code; the table keys depend on it and a wrong assumption shifts every bar by one hour.

## What is wired, and what is not

- **Paging.** Every block read follows `nextPageToken` until exhausted; the import cursor advances only
  on the last page of a block.
- **Zone.** A record without an offset is dated in the device zone, read dynamically, never in UTC.
- **Token on resume.** A resumed import reuses the stored token; requesting a new one would drop the
  changes made between the two requests. Every type stores it before its first block, so an interrupted
  import resumes from the changes that page set would have replayed, not from a later request.
- **Failure isolation.** One type failing does not stop the rest; the report lists the failed types.
- **Expired token (P5-04).** Every type recovers: fresh token first, bounded re-read as upserts only,
  then one final page that reconciles the window and stores the token. One recovery test per type
  (`TokenExpiredAllTypesTest`, `TokenExpiredSyncerRecoveryTest`) asserts on Room state, and a safety
  net in `SyncEngine` makes a syncer that forgets it a failed type instead of an aborted run.
- **Retry (P5-11).** `SyncWorker` reads the report: a `TypeSyncResult.Failed(Transient)` returns
  `Result.retry()` until `DomainConstants.SYNC_MAX_RETRIES` attempts, then success. The retry that
  matters is WorkManager's, driven by the attempt count.
- **Status (P6-01).** `SyncCoordinator` owns one status flow that every trigger updates, and a type
  that failed inside the report ends the run as `Failed`, not `Idle`.
- **User-requested runs (P17-02).** `sync(trigger, userRequested = false)` takes the flag from the
  caller, never from the trigger: `SyncRepositoryImpl` marks `MANUAL` calls from a control as
  `userRequested = true`, while the coordinator's own triggers (`FOREGROUND`, `PERIODIC`,
  `PERMISSIONS_GRANTED`) and `HistoryRepositoryImpl`'s "Load more" (a direct `MANUAL` call) leave it
  false. Every running update of such a run carries the flag, a request that joins a run in flight
  republishes the running status with it, and the flag resets when no run is left. It is
  presentation only: scheduling, throttling, the engine and Room are unchanged.
- **`runExclusive`.** A wipe and a source-priority recompute take a second mutex held for a whole
  run, so neither can write into a database a sync is filling.
