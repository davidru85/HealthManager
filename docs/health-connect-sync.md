# Health Connect & Sync

This is the heart of Phase 1: reading Health Connect data and keeping the Room cache current. The
app is strictly **read-only** — it never writes back to Health Connect.

Key files:
- [data/health/HealthConnectDataSource.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/health/HealthConnectDataSource.kt) — SDK status, client, permissions
- [data/repository/HealthRepositoryImpl.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/repository/HealthRepositoryImpl.kt) — reads HC, maps to domain, writes Room, Changes API
- [domain/usecase/SyncHealthDataUseCase.kt](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/SyncHealthDataUseCase.kt) — the sync state machine
- [data/sync/SyncWorker.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/sync/SyncWorker.kt) + [SyncScheduler.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/sync/SyncScheduler.kt) — WorkManager orchestration

## SDK availability & permissions

`HealthConnectDataSource.getSdkStatus()` returns the `HealthConnectClient` status. Three states must
be handled (see [PermissionsScreen](../app/src/main/java/com/ruizurraca/healthmanager/presentation/ui/PermissionsScreen.kt)):

- `SDK_AVAILABLE` → proceed to permissions / data.
- `SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED` → deep-link to Play Store to install/update Health Connect.
- `SDK_UNAVAILABLE` → device not supported.

`getClient()` returns `null` unless the SDK is available — all repository reads short-circuit to
`emptyList()` when the client is null, so the app degrades gracefully.

**Required permissions** (the `requiredPermissions` set + the manifest): read permissions for
`StepsRecord`, `WeightRecord`, `SleepSessionRecord`, `HeartRateRecord`, `ActiveCaloriesBurnedRecord`,
`BasalMetabolicRateRecord`, `ExerciseSessionRecord`, plus `READ_HEALTH_DATA_IN_BACKGROUND` and
`READ_HEALTH_DATA_HISTORY`.

`hasAllPermissions()` only requires the **core read** permissions — it deliberately treats
`BACKGROUND` and `HISTORY` as optional, because they are frequently denied while normal reads are
granted. Effects:
- Without `HISTORY`, Health Connect limits reads to the last **30 days**.
- Without `BACKGROUND`, periodic sync can't run unattended — manual foreground refresh is the fallback.

## Read strategy in the repository

`HealthRepositoryImpl` exposes, per category: reactive `Flow`s, point-in-time reads, HC fetchers,
inserts, and a cross-table `deleteRecords`. Notes:

- `fetchCaloriesFromHealthConnect` reads **two** record types (`ActiveCaloriesBurnedRecord` +
  `BasalMetabolicRateRecord`) and merges them into the single `Calories` domain type, tagged by
  `CalorieType`. This is the one category backed by multiple HC record types.
- `HeartRate` min/avg/max are **computed in the app** from the sample list (HC aggregates can't be
  combined with per-sample detail in one call). Samples are persisted, so the values can be
  recomputed if the logic changes.
- Mapping HC record types ↔ the lowercase **category key** lives in `getRecordTypesForCategory(...)`
  and `mapHealthConnectRecordToDomain(...)`. Both must learn any new category.
- `deleteRecords(ids)` deletes the id from **all** tables in one transaction, because a
  `DeletionChange` only carries the record id, not its type.

## The sync state machine

`SyncHealthDataUseCase.syncCategory(category, hasHistoryPermission)` returns `Result<Unit>` and picks
a path based on stored metadata:

```
            ┌─ metadata missing OR status != COMPLETED OR changesToken == null
            │      └──▶ runInitialSync()
syncCategory ┤
            └─ full sync COMPLETED AND changesToken present
                   └──▶ runIncrementalSync()  ──(token expired)──▶ runTokenRecoverySync()
```

### Initial full sync (`runInitialSync`)

1. Compute range: `now - 730 days` if history permission, else `now - 30 days`.
2. Save metadata as `IN_PROGRESS` with resumable boundaries.
3. **Get a baseline `changesToken` *before* reading data** — this is the marker for future
   incremental syncs (so changes during the long import aren't missed).
4. Fetch + persist all records for the category (`fetchAndPersistRecords`).
5. Mark `COMPLETED`, store the baseline token, set `lastIncrementalSyncTime`.
6. Immediately run an incremental sync to catch up on anything that changed during the import.
7. On failure: mark `FAILED` with timestamp + reason, rethrow.

### Incremental sync (`runIncrementalSync`)

Loop `healthRepository.getChanges(category, token)` while `hasMore`:
- Apply `upsertedRecords` (grouped by type, batch-inserted in `persistUpsertedRecords`).
- Apply `deletedIds` via `deleteRecords`.
- Advance the token; persist the **next** token only after a page's changes are applied.

On exception, if it looks token-related → recovery; otherwise record the failure and rethrow.

### Token recovery (`runTokenRecoverySync`)

Triggered when a token is missing/invalid/expired (HC drops tokens older than ~30 days):
1. Get a fresh token.
2. Time-based read from `lastIncrementalSyncTime` (or `now - 30d`) to `now`; persist (upserts dedup
   by id).
3. Store the fresh token + updated timestamps.

> **Gotcha — token-expiry detection is string-based.** `isTokenExpiredException` matches the
> exception message for `"token"` / `"expired"` / `"invalid"` (case-insensitive). This is brittle:
> if Health Connect changes its exception messages or types, recovery may stop triggering. Prefer
> catching the specific HC exception type if/when you touch this. Document any change here.

## WorkManager orchestration

- [SyncScheduler](../app/src/main/java/com/ruizurraca/healthmanager/data/sync/SyncScheduler.kt):
  - `schedulePeriodicSync()` — every **6 hours**, requires network + battery-not-low,
    `ExistingPeriodicWorkPolicy.KEEP` under name `HealthManagerPeriodicSync`.
  - `triggerImmediateSync()` — one-time, network-required, `ExistingWorkPolicy.REPLACE` under name
    `HealthManagerImmediateSync`.
- [SyncWorker](../app/src/main/java/com/ruizurraca/healthmanager/data/sync/SyncWorker.kt) is a
  `@HiltWorker` `CoroutineWorker`: it syncs all six categories **concurrently** (`async`/`awaitAll`)
  on `Dispatchers.IO`; returns `Result.retry()` if any category failed, else `Result.success()`.

> **Gotcha — history range is now gated by the real grant state.** `SyncWorker.doWork()`
> resolves `READ_HEALTH_DATA_IN_BACKGROUND` first and no-ops the worker if it isn't granted
> (background reads aren't allowed unattended — fall back to the foreground refresh path). It
> then resolves `READ_HEALTH_DATA_HISTORY` via `HealthConnectDataSource.hasHistoryPermission()`
> and threads that boolean into `syncCategory(...)`. The same lookup is done in
> `DashboardViewModel.syncAllData()` and `DetailViewModel.syncCategory()`. So an initial sync
> only requests the 2-year range when the history permission is actually granted; otherwise it
> uses the 30-day range (and HC would have capped it anyway).

## Rules when changing sync

- Keep reads **off the main thread** (the worker uses `Dispatchers.IO`; repository methods are
  `suspend`).
- Batch Room writes per category (already done via list inserts / `@Transaction`); never insert
  record-by-record.
- Never re-query the full history when a valid token exists — incremental is the steady state;
  date-boundary reads are only for initial import and recovery.
- Persist the next changes token **only after** a page's changes are committed to Room.
- Always update `SyncMetadata` (status, boundaries, failure reason) so an interrupted sync can resume.
