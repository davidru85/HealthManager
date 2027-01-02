# HealthManager: definition and development plan

Dec 13, 2026 · @David Ruiz

## Summary and goals

The app reads six data types from Health Connect (steps, exercise, sleep, weight, heart rate and calories burned), persists them in Room as the single source of truth for the UI, and keeps them current through the Health Connect Changes API, which also surfaces data backfilled with timestamps earlier than the last read.

This is the new version of HealthManager, rebuilt from scratch to replace the previous one. v1 delivers the database and the sync layer; AI analysis, integrating several LLMs as the previous app does, is built on top of it later.

The biggest problem in the previous HealthManager was reading and syncing data from Health Connect into Room. The sync engine is therefore the critical piece of the project and is validated first, through the steps vertical slice.

The UI never queries Health Connect directly: it renders whatever Room holds immediately and refreshes itself whenever the background sync writes new data.

### Measurable goals (proposed)

| Goal | Acceptance criterion |
| --- | --- |
| Startup with data | First frame with cached data in under 500 ms on cold start (Pixel 9 Pro, release build with a Baseline Profile) |
| Backfilled data | A record inserted into Health Connect dated 3 days ago appears in the app after the next sync, with that day's aggregate recomputed |
| Deletions | A record deleted in Health Connect disappears from Room and its day is recomputed |
| Resilience | With Health Connect unreachable (revoked permissions, service unavailable, quota exhausted) the app shows all cached data plus the failure reason |
| No data loss | Interrupting a sync at any point produces neither duplicates nor gaps on resume |
| Testability | Domain and sync engine at 90 % line coverage or higher, all written test-first |

### Design principles

1. **Room is the UI's single source of truth.** Health Connect is only a sync source.
2. **Idempotent sync.** Applying the same change batch twice leaves the database in the same state (upsert keyed by Health Connect id).
3. **Atomicity.** A change page's data, its affected days and the new token are committed in the same Room transaction.
4. **Isolated domain.** No Health Connect SDK type crosses the data layer boundary.
5. **Stale-while-revalidate.** The UI always shows the latest available data with its age and never replaces content with a spinner.

## Functional scope

v1 is read-only: it reads from Health Connect, stores in Room and displays. It never writes to Health Connect, so it declares read permissions only.

| Data | Health Connect record | Permission | What Room stores | Main view |
| --- | --- | --- | --- | --- |
| Daily steps | `StepsRecord` | `READ_STEPS` | Lightweight record index plus daily total aggregated by Health Connect | Today's total, daily history |
| Exercise | `ExerciseSessionRecord` | `READ_EXERCISE` | Full session: type, title, start, end, notes and origin | Sessions per day |
| Sleep | `SleepSessionRecord` and its `Stage` list | `READ_SLEEP` | Session and stages | Duration per night and stage breakdown |
| Weight | `WeightRecord` | `READ_WEIGHT` | Full record (instantaneous measurement) | Latest value and trend |
| Heart rate | `HeartRateRecord` (sample series) and, optionally, `RestingHeartRateRecord` | `READ_HEART_RATE` (and `READ_RESTING_HEART_RATE`) | Daily summary (min, mean, max), raw samples for 30 days and 5-minute buckets afterwards | Daily summary and intraday chart |
| Calories burned | `TotalCaloriesBurnedRecord` and `ActiveCaloriesBurnedRecord` | `READ_TOTAL_CALORIES_BURNED` (and `READ_ACTIVE_CALORIES_BURNED`) | Lightweight record index plus aggregated daily total | Today's total, daily history |

Cross-cutting permissions: `READ_HEALTH_DATA_IN_BACKGROUND` to sync while the app is closed and, optionally, `READ_HEALTH_DATA_HISTORY` to read beyond the default window.

### MVP screens

1. **Onboarding and permissions:** Health Connect availability, per-type permission request, rationale screen (mandatory), mandatory background read permission request and optional history permission request.
2. **Dashboard:** the MVP's only data screen, with all the data for the six types, last sync indicator and status.
3. **Lists and details per type (phase 11):** six lists (steps, sleep, weight, calories, exercise, heart rate) and five detail screens (steps day, sleep night, exercise session, heart rate day, weight entry), designed after the MVP was declared and now part of the build handed to contacts.
4. **Settings:** per-type sync status, granted permissions, sync now, sync frequency (1 hour by default, ADR-047), per-type source priority, units, unlink from Health Connect and local data wipe. There is no history-range setting: history depth is loaded from the end of each list (ADR-032).

### Out of scope for v1

- Writing to Health Connect.
- Exercise routes (they require per-route consent).
- Medical records, nutrition, hydration and any other unlisted type.
- Cloud sync, widgets and a Wear OS app.
- AI analysis: not part of v1; it is Phase 19 (ADR-037..040, `docs/tasks/P19.md`), built on top of this database.
- Product questions: they arrive after the MVP.
- A 7/30/90 range selector: the phase-11 screens use one fixed window per type; a selector is a separate item (X-01).

## Health Connect constraints that shape the design

The Changes API covers the backfilled-data requirement, but it imposes three rules that shape the whole engine: tokens that expire after 30 days without use, deletions that only carry the record id, and reads limited to the foreground unless the user grants an explicit permission. Everything below was checked against the official documentation as of this document's date.

| Constraint | Design consequence | Source |
| --- | --- | --- |
| An unused changes token expires within 30 days | Sync at least every few days and have a full resync strategy for when it expires | [Synchronize data](https://developer.android.com/health-and-fitness/health-connect/sync-data) |
| Google recommends one token per data type so that revoking one permission does not break the others | One token and one sync state per type in Room | [Synchronize data](https://developer.android.com/health-and-fitness/health-connect/sync-data) |
| `DeletionChange` only carries the record id, not its type or time | Store each record's Health Connect id and time interval to know which day to recompute | [Synchronize data](https://developer.android.com/health-and-fitness/health-connect/sync-data) |
| Reads are foreground-only by default and a sync can be interrupted midway | Resumable, paged sync with a persisted cursor | [Synchronize data](https://developer.android.com/health-and-fitness/health-connect/sync-data) |
| Background reads require `READ_HEALTH_DATA_IN_BACKGROUND`, granted by the user, plus a check that the feature is available in their Health Connect version | Periodic WorkManager only when both permission and feature are available; otherwise sync on app open | [Read raw data](https://developer.android.com/health-and-fitness/health-connect/read-data) |
| Without `PERMISSION_READ_HEALTH_DATA_HISTORY` only data up to 30 days before the first granted permission is readable; a reinstall resets the window | Initial load capped at 30 days unless the history permission is granted | [Read aggregated data](https://developer.android.com/health-and-fitness/health-connect/aggregate-data) |
| There are periodic and daily call limits, stricter in the background, with no published figures | Use the changelog instead of re-reads, batch aggregations and apply backoff | [Plan to avoid rate limiting](https://developer.android.com/health-and-fitness/health-connect/rate-limiting) |
| Aggregation deduplicates by app priority only for Activity and Sleep; other types sum every source | Steps and calories: use the Health Connect aggregate, never sum records locally. Heart rate and weight: define our own rule when several sources exist | [Read aggregated data](https://developer.android.com/health-and-fitness/health-connect/aggregate-data) |
| Period-based aggregations must use `LocalDateTime`; `Instant` throws `IllegalStateException` | Aggregate per local day with `aggregateGroupByPeriod` and `LocalDateTime` ranges | [Read aggregated data](https://developer.android.com/health-and-fitness/health-connect/aggregate-data) |
| `TotalCaloriesBurnedRecord` includes active and basal energy; `ActiveCaloriesBurnedRecord` excludes basal | Decide which figure is shown as "calories burned" | [TotalCaloriesBurnedRecord](https://developer.android.com/reference/android/health/connect/datatypes/TotalCaloriesBurnedRecord), [ActiveCaloriesBurnedRecord](https://developer.android.com/reference/android/health/connect/datatypes/ActiveCaloriesBurnedRecord) |
| Sleep stages are optional, must fall within the session and must not overlap, though gaps are allowed | Model stages as children of the session and handle sessions without stages | [SleepSessionRecord](https://developer.android.com/reference/androidx/health/connect/client/records/SleepSessionRecord) |
| Permissions can be revoked at any time | Check permissions before every sync, per type | [Get started](https://developer.android.com/health-and-fitness/health-connect/get-started) |
| The manifest needs a permissions rationale activity (plus an `activity-alias` on Android 14+) showing the privacy policy, and a query for the Health Connect package | Rationale screen from the integration phase onwards, even if the app is never published | [Get started](https://developer.android.com/health-and-fitness/health-connect/get-started) |
| Health Connect ships with the system since Android 14; the SDK runs from API 26 but the Health Connect app requires API 28 | minSdk 34 (decided) | [Get started](https://developer.android.com/health-and-fitness/health-connect/get-started) |
| Since the June 2026 update, steps counted by the phone itself are attributed to a synthetic package name | Do not filter origins by a hard-coded package name | [Read raw data](https://developer.android.com/health-and-fitness/health-connect/read-data) |

### Library versions

- `connect-client`: stable is 1.1.0 (October 2025); the project compiles against `compileSdk = 37` (ADR-023) with AGP 8.9.1 or newer. The latest alpha is 1.2.0-alpha06 (August 2026) and adds `getChanges` with a page size. [Release notes](https://developer.android.com/jetpack/androidx/releases/health-connect), [Get started](https://developer.android.com/health-and-fitness/health-connect/get-started)
- `connect-testing`: 1.0.0-alpha03 (ADR-023: alpha04 pulls `connect-client` 1.2.0-alpha05, which ADR-005 forbids), with `FakeHealthConnectClient` and `FakePermissionController`, which simulate changes tokens, paging and permissions. [Unit tests](https://developer.android.com/health-and-fitness/health-connect/test/unit-tests)
- Room: Room 2.8.5 (`androidx.room`) and Room 3.0.3 (`androidx.room3`, without SupportSQLite APIs and KMP-oriented) are both current. [AndroidX versions](https://developer.android.com/jetpack/androidx/versions), [Room 3](https://developer.android.com/jetpack/androidx/releases/room3)

## Architecture

Clean Architecture across Gradle modules with inward-pointing dependencies: features (MVVM) and the data layer depend on the domain, and the domain is pure Kotlin with no Android or Health Connect dependency, so TDD runs on the JVM with millisecond tests.

```mermaid
flowchart TB
  app[":app · Hilt wires the implementations, NavHost and WorkManager"]
  subgraph pres["Presentation · Compose and ViewModels (MVVM)"]
    onb[":feature:onboarding<br/>Permissions, status"]
    dash[":feature:dashboard<br/>Layout with slots"]
    types[":feature:steps, heartrate, sleep,<br/>weight, calories, exercise<br/>Card, list, detail and card ViewModel"]
    met[":core:ui<br/>Shared list and detail components"]
    sett[":feature:settings<br/>Settings and wipe"]
  end
  subgraph dom["Domain · pure Kotlin, no Android or Health Connect"]
    domain[":core:domain<br/>Use cases and repository interfaces<br/>Day assignment and freshness rules"]
    model[":core:model<br/>Domain models<br/>HealthDataType and SyncStatus"]
  end
  subgraph data["Data · implementations and infrastructure"]
    cdata[":core:data<br/>Repositories, SyncEngine, per-type syncers,<br/>SyncCoordinator and workers"]
    db[":core:database<br/>Room: entities, DAOs and migrations<br/>Single source of truth for the UI"]
    hc[":core:healthconnect<br/>SDK wrapper and mapping to DTOs<br/>No SDK type leaves this module"]
  end
  ext[("Health Connect<br/>system service")]
  app -.-> pres
  pres -->|features depend on the domain| dom
  data -->|data implements its interfaces| dom
  cdata --> db
  cdata --> hc
  hc -->|changelog, reads and aggregates| ext
```

*Layers and modules · compile-time dependencies. At runtime: Health Connect → SyncEngine → Room → Flow → ViewModel → Compose.*
Arrows are compile-time dependencies. At runtime data flows from Health Connect to Room and from Room to the UI, never directly from Health Connect to a screen.

### Modules

| Module | Type | Contents | Depends on |
| --- | --- | --- | --- |
| `:app` | Android application | Hilt `Application`, `MainActivity`, `NavHost`, WorkManager configuration, manifest with permissions and rationale activity | All |
| `:build-logic` | Included build | Kotlin DSL convention plugins: android-library, compose, hilt, jvm-library, room, testing | Nothing |
| `:core:model` | Kotlin JVM | Domain models: `DailySteps`, `ExerciseSession`, `SleepSession`, `WeightEntry`, `HeartRateDaily`, `DailyCalories`, `HealthDataType`, `ExerciseType`, `UnitSystem`, `SyncStatus`, `SyncFailure`, `TypeSyncState`, `SyncReport` | Nothing |
| `:core:domain` | Kotlin JVM | Repository interfaces, use cases, business rules (day assignment, data freshness), pure formatters, `DomainConstants` | `:core:model` |
| `:core:database` | Android library | Room: entities, DAOs, converters, migrations and exported schemas | `:core:model` |
| `:core:healthconnect` | Android library | `HealthConnectDataSource`: client wrapper, availability, permissions and mapping from `Record` to our own DTOs | `:core:model` |
| `:core:data` | Android library | Repositories, `SyncEngine`, one syncer per type, `SyncCoordinator`, workers, settings, legacy cleanup | `:core:domain`, `:core:database`, `:core:healthconnect` |
| `:core:designsystem` | Android library | Material 3 theme, components and layout primitives; it depends on nothing (no domain, no model) | Nothing |
| `:core:testing` | Kotlin JVM | Repository fakes, `MainDispatcherRule`, `FakeClock`, test data builders | `:core:domain` |
| `:feature:onboarding`, `:feature:dashboard`, `:feature:settings` | Android libraries | Compose screens and ViewModels (`:feature:dashboard` is the layout with slots) | `:core:model`, `:core:domain`, `:core:designsystem`, `:core:ui` |
| `:core:ui` | Android library | The list and detail components several features share, with the heart-rate chart card (ADR-034) | `:core:model`, `:core:domain`, `:core:designsystem` |
| `:feature:steps`, `:feature:heartrate`, `:feature:sleep`, `:feature:weight`, `:feature:calories`, `:feature:exercise` | Android libraries | One per data type (ADR-020): the dashboard card, composable and ViewModel | `:core:model`, `:core:domain`, `:core:designsystem` |

Dependency rules:

- Features never depend on `:core:data`; Hilt binds the implementations.
- Feature modules never depend on each other; `:app` composes the dashboard from the slots of `:feature:dashboard` (ADR-020).
- No `androidx.health.connect` type leaves `:core:healthconnect`. An SDK upgrade (for example, to 1.2.0) therefore touches a single module.
- `Clock`, `ZoneId` and dispatchers are always injected, never read statically, so tests are deterministic.

### Main contracts

```kotlin
// :core:model
enum class HealthDataType { STEPS, EXERCISE, SLEEP, WEIGHT, HEART_RATE, CALORIES }

sealed interface SyncStatus {
    val lastSuccessAt: Instant?
    data class Idle(override val lastSuccessAt: Instant?) : SyncStatus
    data class Running(
        override val lastSuccessAt: Instant?,
        val pending: Set<HealthDataType>,
        /** P17-02: true from the moment a sync control starts or joins the run; process-wide. */
        val userRequested: Boolean = false,
    ) : SyncStatus
    data class Failed(override val lastSuccessAt: Instant?, val reason: SyncFailure) : SyncStatus
}

// :core:domain
interface StepsRepository {
    fun observeDaily(days: ClosedRange<LocalDate>): Flow<List<DailySteps>>
}

interface SyncRepository {
    val status: StateFlow<SyncStatus>
    fun observeTypeStates(): Flow<Map<HealthDataType, TypeSyncState>>
    suspend fun sync(trigger: SyncTrigger): SyncReport
}

// :core:healthconnect (only our own DTOs in the signatures)
interface HealthConnectDataSource {
    suspend fun availability(): HcAvailability
    suspend fun grantedPermissions(): Set<String>
    suspend fun isBackgroundReadAvailable(): Boolean
    suspend fun isHistoryReadAvailable(): Boolean
    suspend fun changesToken(type: HealthDataType): String
    suspend fun changes(token: String): HcChangesPage // upserts, deletedIds, nextToken, hasMore, tokenExpired
    suspend fun read(type: HealthDataType, window: TimeWindow, pageToken: String?): HcRecordsPage
    suspend fun aggregateDaily(type: HealthDataType, days: ClosedRange<LocalDate>): List<HcDailyAggregate>
}

// The rest of the model layer (SyncFailure, TypeSyncState, SyncReport) and the
// repository ports are listed in docs/tasks/P2-01 and docs/tasks/P2-05, and are
// the canonical text for those types.
```

### Dependency injection with Hilt

- `HealthConnectModule`: provides a lazy `HealthConnectClientProvider`. It only creates the client when `getSdkStatus` returns `SDK_AVAILABLE`; otherwise the data source answers `Unavailable` without throwing.
- `DatabaseModule`: Room database as a singleton plus its DAOs.
- `CoroutinesModule`: `@IoDispatcher`, `@DefaultDispatcher` and `@ApplicationScope` qualifiers (application scope with a `SupervisorJob`).
- `TimeModule`: `java.time.Clock` and a `ZoneId` provider.
- WorkManager with `HiltWorkerFactory` (`androidx.hilt:hilt-work`) and the default initializer disabled in the manifest.

## Room data model

Every record is stored with its Health Connect id as the primary key, which makes upserts idempotent, and daily totals are stored precomputed: the dashboard reads a handful of rows per type instead of scanning thousands of records at startup.

### Conventions

- Times as epoch milliseconds (`Long`) plus the offset in seconds (`Int?`), exactly as Health Connect returns them.
- `local_date` as ISO text (`yyyy-MM-dd`), computed on write from the record's own offset or, when null, from the device zone. Always indexed.
- Every record table carries `origin_package` and `last_modified`.
- Schema exported and versioned in git from the first version; every migration has its own test.

### Tables

| Table | Primary key | Main columns | Purpose |
| --- | --- | --- | --- |
| `steps_record` | `hc_id` | start, end, offsets, count, origin\_package, last\_modified, local\_date\_start, local\_date\_end | Know which days to recompute on deletions or time edits. Never used for summing |
| `daily_steps` | `local_date` | total, computed\_at | What the UI renders: total deduplicated by Health Connect |
| `calories_record` | `hc_id` | Same as `steps_record`, with kcal and kind (TOTAL or ACTIVE) | Same, for calories |
| `daily_calories` | `local_date` | total\_kcal, active\_kcal (nullable), computed\_at | What the UI renders |
| `exercise_session` | `hc_id` | exercise\_type, title, notes, start, end, offsets, origin\_package, last\_modified, local\_date\_start, local\_date\_end, duplicate\_of | Exercise list; both dates support cross-midnight dedup |
| `sleep_session` | `hc_id` | start, end, offsets, title, origin\_package, last\_modified, wake\_date | Sleep nights |
| `sleep_stage` | (`session_hc_id`, `start`) | session\_hc\_id (FK with cascading delete), end, stage\_type | Stages per night |
| `resting_heart_rate_record` | `hc_id` | time, zone\_offset, bpm, origin\_package, last\_modified, local\_date | Resting heart rate per day (ADR-011) |
| `weight_record` | `hc_id` | time, zone\_offset, weight\_kg, origin\_package, last\_modified, local\_date | Weight history |
| `heart_rate_series` | `hc_id` | start, end, offsets, origin\_package, last\_modified, local\_date\_start, local\_date\_end | Header of each sample series |
| `heart_rate_sample` | (`series_hc_id`, `time`) | series\_hc\_id (FK with cascading delete), time, local\_date, bpm, is\_duplicate | Individual samples; local date is derived at write from sample time + series offset |
| `daily_heart_rate` | `local_date` | min\_bpm, avg\_bpm, max\_bpm, resting\_bpm, samples\_count, computed\_at | Permanent daily summary |
| `sync_state` | `data_type` | `changes_token`, `token_obtained_at_epoch_ms`, `last_success_at_epoch_ms`, `initial_sync_completed_at_epoch_ms`, `import_cursor_epoch_ms`, `import_window_start_epoch_ms`, `import_window_end_epoch_ms`, `import_total_blocks`, `import_completed_blocks`, `permission_missing`, `token_record_classes`, `last_error`, `consecutive_failures` (all nullable except the token and counters marked otherwise) | Engine state per type (SC-17). `token_record_classes` is a sorted comma-joined signature, never encoded in the SDK token; `last_error` stores a code, never a health value. Exact DDL is `core/database/schemas/.../1.json` |
| `dirty_day` | (`data_type`, `local_date`) | enqueued\_at | Persistent queue of days pending recomputation |
| `source_priority` | (`data_type`, `origin_package`) | rank | Per-type source priority used by deduplication |
| `heart_rate_bucket` | (`origin_package`, `bucket_start_epoch_ms`) | local\_date, min\_bpm, bpm\_sum, avg\_bpm, max\_bpm, samples\_count | Condensed preferred-source samples older than 30 days (ADR-011); one row per source/bucket; exact integer sum prevents merge drift |
| `hourly_steps` | (`local_date`, `hour`) | total, computed\_at | One row per local clock hour, from the Health Connect aggregate with a one-hour slicer (ADR-024, schema version 2); never summed from `steps_record` |
| `hourly_calories` | (`local_date`, `hour`) | total\_kcal (nullable), active\_kcal (nullable), computed\_at | Same, for total and active energy; an hour with neither has no row |

### Write rules

1. **Conditional upsert.** Inside the transaction, the stored versions of the incoming ids are read and only records whose `last_modified` is equal or newer are written. This is done in Kotlin rather than with `ON CONFLICT ... WHERE`, even though with minSdk 34 the system SQLite already supports that syntax: Kotlin is easier to test and lets the dirty days be marked in the same step.
2. **Record moved to another day.** If an upsert moves a record to a different day, both the old and the new day are marked dirty.
3. **Children replaced as a block.** When a sleep session or a heart rate series is updated, its stages or samples are deleted and the new ones inserted in the same transaction.
4. **Parameter limit.** `IN (:ids)` queries are chunked in batches of 500 to stay under SQLite's variable limit.
5. **Retention.** A periodic job condenses heart rate samples older than 30 days into 5-minute buckets (heart\_rate\_bucket table with min, mean, max and sample count) and then deletes them; buckets and daily summaries are always kept.

### DAO example

```kotlin
@Dao
interface StepsDao {
    @Query("SELECT * FROM daily_steps WHERE local_date BETWEEN :from AND :to ORDER BY local_date")
    fun observeDaily(from: LocalDate, to: LocalDate): Flow<List<DailyStepsEntity>>

    @Query("SELECT hc_id, last_modified, local_date_start, local_date_end FROM steps_record WHERE hc_id IN (:ids)")
    suspend fun findVersions(ids: List<String>): List<RecordVersion>

    @Upsert
    suspend fun upsertRecords(records: List<StepsRecordEntity>)

    @Query("DELETE FROM steps_record WHERE hc_id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)

    @Upsert
    suspend fun upsertDaily(days: List<DailyStepsEntity>)
}
```

## Sync engine

A `SyncEngine` orchestrates one syncer per data type. Each syncer has three modes (initial load, incremental via changelog, and resync after token expiry) and all of them end the same way: they recompute only the affected days and update Room, which in turn refreshes the UI.

```mermaid
flowchart TD
  start["Sync one data type"] --> perm{"Permission granted?"}
  perm -->|no| missing["Mark PermissionMissing<br/>and move to the next type"]
  perm -->|yes| tok{"Token stored?"}
  tok -->|no| initial["Initial load<br/>Token first; 7-day blocks<br/>from newest to oldest"]
  initial -->|then incremental| changes
  tok -->|yes| changes["getChanges(token)"]
  changes --> exp{"Token expired?"}
  exp -->|yes| resync["Resync<br/>New token and window re-read<br/>Orphan records deleted"]
  exp -->|no| tx["Transaction per page<br/>Upserts, deletions, dirty days and token"]
  tx --> more{"hasMore?"}
  more -->|yes| changes
  more -->|no| recalc["Recompute dirty days<br/>Health Connect aggregates per range"]
  resync --> recalc
  recalc --> ui["Room emits and the UI updates"]
```

*Syncing one type · 4 decisions, 1 paging loop.*
The loop on the left walks the changelog pages; the initial load and the resync are detours that return to the same ending: recompute only the dirty days.

### Components

- **`SyncCoordinator`** (application scope): receives triggers, applies throttling, guarantees a single sync at a time and publishes `SyncStatus`.
- **`SyncEngine`**: checks availability and permissions and runs the syncers of permitted types sequentially. Sequential to stay well within quota and keep reasoning simple.
- **`TypeSyncer`** (Strategy pattern): `initialImport`, `applyChanges`, `resyncAfterExpiry` and `recomputeDays`. One implementation per type.
- **`DailyAggregator`**: drains the `dirty_day` queue, groups contiguous days into ranges of up to 31 days and issues a single aggregation call per range.

### 1. Initial load of a type

1. If the type's permission is missing, mark it `PermissionMissing` and move on to the next type.
2. Request the changes token **before** reading and store it in `sync_state`. Anything written during the import will then arrive later through the changelog.
3. Window: the type's requested depth, 30 days by default and 3 or 12 months after the user loads more from that type's list (ADR-032), capped at 30 days without the history permission. Persist the fixed inclusive-start/exclusive-end bounds in `sync_state` in the token transaction, before any read.
4. Split the window into 7-day blocks, **newest first**, so the dashboard fills up as soon as possible. Clip the oldest block to the persisted start. Each block is read with paging.
5. Each page is committed in one transaction: upsert and dirty days enqueued. After the last page and that block's successful aggregation/recompute, a transaction updates `import_cursor` and block counters. The original window bounds stay unchanged on resume.
6. If the app is backgrounded or killed, the next sync resumes from the last completed block. Repeating a block is harmless because the upsert is idempotent.
7. On completion: `initial_sync_completed_at`, day recomputation and an immediate incremental pass with the stored token.

### 2. Incremental sync

```kotlin
suspend fun incremental(type: HealthDataType) {
    var token = syncStateDao.token(type) ?: return initialImport(type)
    do {
        val page = healthConnect.changes(token)
        if (page.tokenExpired) return resyncAfterExpiry(type)
        database.withWriteTransaction {
            val dirty = mutableSetOf<LocalDate>()
            dirty += syncer.applyUpserts(page.upserts)      // marks both old and new day
            dirty += syncer.applyDeletions(page.deletedIds) // reads dates before deleting
            dirtyDayDao.enqueue(type, dirty)
            syncStateDao.saveToken(type, page.nextToken, clock.instant())
        }
        token = page.nextToken
    } while (page.hasMore)
    aggregator.drain(type)
    syncStateDao.markSuccess(type, clock.instant())
}
```

If aggregation fails (because of quota, for instance), the days stay in `dirty_day` and the next sync recomputes them. Data and token never drift apart.

### 3. Data entered with an earlier date

The changelog is ordered by when data was written to Health Connect, not by the data's own timestamp. This is why the requirement needs no extra logic:

- Last sync: day 15 at 22:00.
- On day 16 the user manually adds a workout from day 13 and their scale uploads a weigh-in from day 14.
- The next sync receives both as `UpsertionChange`, stores them, enqueues days 13 and 14 and recomputes only those two days.

The same applies to deletions and to edits that move a record to a different day. The only open question is what happens with changes to data older than the readable window without the history permission (see "Pending verification").

### 4. Expired token

The strategy Google considers ideal, read and deduplicate, is applied with deletion reconciliation:

1. Request a new token first.
2. Re-read the window from 30 days before `last_success_at` until now (capped by the history permission), in blocks and paged. If the optional-permission signature changed, discard the old token and re-read the full permitted history range so previously hidden records are not deleted.
3. Upsert everything read and, within that exact epoch window, delete local records whose id did not appear **for the same SDK record class**. Never infer orphans from another record class, from local-date overlap, or from records newer than the re-read end.
4. Mark every day in the window dirty and recompute.

Prevention: periodic background sync, mandatory during onboarding, keeps the token alive. If the user denies or revokes that permission, a local reminder after 25 days without syncing prompts them to open the app (it needs no Health Connect access).

### 5. Day recomputation

| Type | How the day is computed | Reason |
| --- | --- | --- |
| Steps | `aggregateGroupByPeriod` with `COUNT_TOTAL`, a `LocalDateTime` range and `Period.ofDays(1)` | Health Connect deduplicates by app priority |
| Calories | Same, with `ENERGY_TOTAL` (and `ACTIVE_CALORIES_TOTAL` for the secondary figure) | Same |
| Heart rate | Local daily summary with min/avg/max/count computed from preferred-source samples; after detail retention, use retained per-source buckets of the preferred source without summing sources | Health Connect does not deduplicate it: with several sources, the summary is computed locally |
| Sleep | Computed locally from sessions and stages, assigning the night to the wake-up day; total cross-checked against `SLEEP_DURATION_TOTAL` | The stage breakdown is needed and the aggregate does not provide it |
| Exercise | No aggregate: list of the day's sessions | Individual sessions are shown, with no duplicates across sources |
| Weight | No aggregate: the day's latest value from the preferred source | Instantaneous measurement |

Buckets that Health Connect does not return are days without data and are stored as "no data", not as zero, so the UI can tell "0 steps" apart from "nothing recorded".

### 6. Triggers and concurrency

| Trigger | Mechanism | Condition |
| --- | --- | --- |
| App comes to the foreground | `ProcessLifecycleOwner` at `ON_START` towards `SyncCoordinator` | If more than 5 minutes have passed since the last success |
| Pull to refresh or button | ViewModel to use case | Always |
| Periodic | Unique `PeriodicWorkRequest` (UPDATE policy), every hour by default (ADR-047), adjustable in Settings (15 minutes, 1, 2 or 4 hours) | Background permission granted, feature available and battery not low |
| Permissions just granted | Onboarding | Immediately |
| Expiry reminder | `WorkManager` with a local notification | No background permission and 25 days without syncing |

Concurrency: a process-wide `Mutex` in `SyncCoordinator`, shared by the worker and the foreground path. If a trigger arrives while a sync is running, it joins it (returns the same `Deferred`) instead of queuing another one.

### 7. Error handling

| Situation | Detection | Response |
| --- | --- | --- |
| Health Connect unavailable | `getSdkStatus` returns `SDK_UNAVAILABLE` | `Unavailable` state, cache only, notice in onboarding |
| Background read unavailable on the device | `getFeatureStatus other than FEATURE_STATUS_AVAILABLE` | Degraded mode (decision No. 7) |
| A type's permission revoked | `getGrantedPermissions` before each type | Skip the type, mark `PermissionMissing`, keep the cache |
| App backgrounded during a read without the background permission | `SecurityException` | Treat as an interruption and resume on next open (confirm the exact exception type in phase 4) |
| Quota exhausted | Client exception (the exact type is not documented: verify during testing) | Exponential backoff; the `dirty_day` queue is preserved |
| Transient error | `RemoteException` or `IOException` | Up to 3 retries with backoff |
| Expired token | `changesTokenExpired` in the response | Resync (section 4) |
| Room error | `SQLiteFullException` or others | Abort and report in the UI |

### 8. Cross-source deduplication

Health Connect deduplicates steps and calories using the priority the user sets in its settings. The app deduplicates sleep, exercise, heart rate and weight with its own source priority, configurable per type in Settings, plus overlap detection.

| Type | Duplicate rule (initial proposal) | What is shown |
| --- | --- | --- |
| Sleep | Sessions from different origins overlapping by at least 50 % of the shorter one | The session from the highest-priority source |
| Exercise | Same rule as sleep, with the same exercise type or a generic one | The session from the highest-priority source |
| Heart rate | Minutes with samples from several sources | For each minute, only the samples from the highest-priority source; the daily summary is computed from them |
| Weight | Measurements from different origins 10 minutes apart or less | The measurement from the highest-priority source |

- `source_priority` table (`data_type`, `origin_package`, `rank`). Each new origin is appended to the end of the list in order of appearance, and the user reorders it in Settings.
- Duplicates are not deleted: all are stored and flagged with `duplicate_of`. Changing the priority only recomputes locally, without reading from Health Connect again. Weight candidates include adjacent local dates; exercise/sleep candidates use interval overlap across dates. The complete candidate set is updated atomically.
- Changing the priority enqueues the affected days in `dirty_day`.
- The thresholds (50 %, 10 minutes, 1 minute) are domain constants with their own tests and can be tuned.

## Offline-first presentation layer

Every screen subscribes to both Room and the sync status: the first value comes from disk within milliseconds and every write by the engine triggers a new emission, without the ViewModel knowing anything about Health Connect.

### Sequence when the app opens

1. `MainActivity` mounts the `NavHost` and `DashboardViewModel` subscribes to Room and `SyncStatus`.
2. Room emits its cached data and the UI renders the content with its age ("Updated 3 h ago").
3. In parallel, `ProcessLifecycleOwner` reports `ON_START` and `SyncCoordinator` launches a sync if one is due.
4. `SyncStatus` moves to `Running`. The UI applies Phase 17's presentation rule: with a cached successful Room refresh less than seven elapsed days old and no user request, no running visual or announcement appears; otherwise the existing discreet indicator appears without covering content. A sync the user starts from any control is always shown (P17-02).
5. The engine writes to Room; Room's `Flow`s emit again and the UI updates itself.
6. `SyncStatus` returns to `Idle` with the new success time ("Updated just now"). A failed run keeps cached content and reports the existing non-blocking error.

### Reference ViewModel

```kotlin
@HiltViewModel
class DashboardViewModel @Inject constructor(
    observeDashboard: ObserveDashboardUseCase,
    observeSyncStatus: ObserveSyncStatusUseCase,
    private val requestSync: RequestSyncUseCase,
) : ViewModel() {

    val uiState: StateFlow<DashboardUiState> =
        combine(observeDashboard(), observeSyncStatus()) { summary, sync ->
            DashboardUiState.Content(
                summary = summary,
                lastUpdated = sync.lastSuccessAt,
                isSyncing = showRunningForDashboard(summary, sync, clock.instant()),
                syncProblem = (sync as? SyncStatus.Failed)?.reason,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DashboardUiState.Loading,
        )

    fun onRefresh() {
        viewModelScope.launch { requestSync(SyncTrigger.Manual) }
    }
}
```

`showRunningForDashboard` here names the presentation decision defined by Phase 17; it is not a new sync state. It is implemented by `QuietRefreshPolicy.showRunning(status, cache, clock)` in `:core:domain`: it returns true only for `SyncStatus.Running` when the surface's `SurfaceCache` is not recent, with "recent" meaning the persisted `lastSuccessAt` is present, the cache exists, and `now - lastSuccessAt < Duration.ofDays(7)` (strict; a future timestamp is recent). It also returns true for any `SyncStatus.Running` whose `userRequested` is set (P17-02): a run the user started is shown on every surface, whatever the cache age, also when it joined an automatic run. Type lists and details apply the same function using only their own type's `lastSuccessAt` and cached result; the dashboard uses `QuietRefreshPolicy.dashboardCache(typeStates, permissionState.grantedTypes)`, which is cached only when every permitted, non-permission-missing type has a persisted success and whose timestamp is the oldest of those successes. Age comes from the injected `Clock`; nothing reads a static clock. The policy never converts the status: `Failed`, `Idle`, `Running` and every timestamp keep reaching their existing consumers. In Compose, state is collected with `collectAsStateWithLifecycle()`.

### UI state rules

- `Loading` only exists until Room's first emission. After that, content is never replaced by a spinner.
- First run without cache: an import state with per-block progress ("Importing week 2 of 5"), showing the days already imported.
- Sync errors: non-blocking banner or snackbar; content stays visible.
- Freshness: "Updated X ago" computed with the injected `Clock`; a visible warning past 24 hours.
- Running sync: hidden entirely (no indicator, rotating icon, `Updating…` copy, progress semantics or live announcement) when the surface's Room cache was refreshed less than seven elapsed days ago (Phase 17, `QuietRefreshPolicy`); visible otherwise, including with no cache, no timestamp, or exactly seven days and older. A sync the user started from a control is always visible, also when it joins an automatic run (P17-02); the five detail screens show the shared progress line only for it, and Settings "Sync now" stays enabled during a hidden automatic run so a tap makes it visible. Sync scheduling and writes are unchanged.
- Type without permission: a card with a shortcut to grant the permission, without affecting the rest.
- Day without data versus a zero day: different copy ("No records" and "0 steps").
- No background permission: persistent notice on the dashboard with a shortcut to grant it (degraded mode).

### Startup performance

- Precomputed daily tables mean the dashboard reads a few dozen rows.
- One `Flow` per table plus `distinctUntilChanged()`, so writing heart rate samples does not redraw steps.
- Mapping to UI models runs with `flowOn(Dispatchers.Default)`.
- Sync is not launched from the ViewModel's `init` (it would repeat on every configuration change) but from the process-level trigger.
- Hilt does not open the database at injection time; the first query opens it on an IO thread.
- Baseline Profile generated and startup measured with Macrobenchmark to validate the 500 ms goal.

## TDD strategy

Every piece is built with the red, green, refactor cycle, from the inside out: domain, sync engine, Room, ViewModels and UI. The engine is tested against `FakeHealthConnectClient` from the official testing library, which simulates changes tokens, paging and permissions, so the critical scenarios are covered without a device.

### Test pyramid per layer

| Layer | What is tested | Tools | Environment |
| --- | --- | --- | --- |
| Domain | Use cases, day assignment (sleep, time zones, DST changes), freshness calculation | JUnit 4 + `kotlin.test`, AssertK, fakes from `:core:testing`, `FakeClock` | JVM |
| Health Connect data source | Mapping from `Record` to DTOs, units, availability, permissions | `connect-testing` (`FakeHealthConnectClient`, `FakePermissionController`) and `MetadataTestHelper` | JVM |
| Sync engine | Initial load, incremental, backfills, deletions, expiry, interruptions, idempotency, errors | `FakeHealthConnectClient` and in-memory Room | JVM with Robolectric |
| Room | DAOs, cascades, transactions, range queries, migrations | In-memory Room, `MigrationTestHelper` | Robolectric or instrumented |
| ViewModels | Cache first then update, error states, freshness | `kotlinx-coroutines-test`, Turbine, `MainDispatcherRule` | JVM |
| UI | State rendering, accessibility, empty versus zero copy | Compose UI Test; screenshots with Roborazzi (optional) | Robolectric |
| Workers | Scheduling, constraints, retries | `work-testing` (`TestListenableWorkerBuilder`) | JVM or instrumented |
| End to end | Real permission and data flow | Real device and the Health Connect Toolbox app to insert test data | Manual |

### Engine acceptance scenarios (write first)

1. **First sync:** with 30 days of steps in the fake, Room ends with 30 rows in `daily_steps` and a stored token.
2. **Backfilled record:** with the last sync on day 15, a record from day 13 is inserted; after syncing, `daily_steps` for day 13 changes and no other day is recomputed.
3. **Deletion:** a record is deleted in the fake; it disappears from Room and its day is recomputed.
4. **Record moved to another day:** a record's time is edited from day 12 to day 13; both days are recomputed.
5. **Expired token:** the fake returns `changesTokenExpired`; a new token is requested, the window is re-read and local records that no longer exist are deleted.
6. **One type's permission revoked:** the other types sync and the revoked type's data stays visible.
7. **Interruption midway:** an exception is thrown on page 3 of 5; on resume there are no duplicates and no gaps.
8. **Idempotency:** applying the same change page twice leaves the database identical.
9. **Stale version:** an upsert with a `last_modified` older than the stored one is ignored.
10. **Time zone:** a record with a +09:00 offset is assigned to the correct local day.
11. **Sleep crossing midnight:** a session from 23:30 to 07:15 is assigned to the wake-up day.
12. **Concurrency:** two simultaneous triggers produce a single run.
13. **Cross-source duplicate:** two overlapping sleep sessions from different origins show only the higher-priority one; changing the priority recomputes the affected days without reading from Health Connect.
14. **Split night and nap:** two night sessions from the same origin with a 40-minute gap form a single night; a session from 15:30 to 16:10 is stored as a nap and does not add to the night.

### Practices

- `Clock`, `ZoneId` and dispatchers injected; `StandardTestDispatcher` in every coroutine test.
- Test data builders (`aStepsRecord(day = 13, count = 1200)`) in `:core:testing`, so tests read like specifications.
- Engine tests assert on Room's final state, not on internal calls, so refactoring does not break them.
- CI on GitHub Actions: unit tests, lint, detekt and Kover coverage on every pull request.

## Step-by-step development plan

Development runs in phases 0 to 17, but phases 2 to 8 are first walked through for steps only, as a complete vertical slice (domain, Room, Health Connect, engine and UI), and then repeated for every other type. That way the main technical risk, the sync engine, is validated early in the project.

### Replacing the previous HealthManager

The new app installs as an update of the old one (same applicationId), so the first launch must leave a clean slate:

1. Sign with the same key as the old app (or the same upload key if it is on Google Play); otherwise Android will not install it over the old one.
2. `versionCode` higher than the last old version's (v1 ended at `2`, so v2 starts at `3`; ADR-035).
3. Database with a new file name. On first launch the old database and preferences are deleted, with no migrations written from the old schema.
4. Cancel the old version's WorkManager jobs before scheduling the new ones.
5. Health Connect permissions survive the update: onboarding checks the ones already granted instead of assuming a clean install.
6. Presumably, the 30-day window without the history permission is counted from the first permission granted to the old app, because the permission history is only lost on uninstall. Verify in phase 4.
7. Upgrade test: install the old version, grant permissions, upgrade to the new one and check for a clean start.

### Phase 0. Close the definition

1. Record each decision at the end of this document as a short ADR in `docs/adr/`.
2. Create an `AGENTS.md` with the project conventions (modules, naming, TDD flow) for AI-assisted work.
3. Install Health Connect Toolbox on the test device to insert, edit and delete data at will.

**Done when:** the ADRs are in the repository.

### Phase 1. Project skeleton

1. Gradle with Kotlin DSL, `libs.versions.toml` and `build-logic` with convention plugins.
2. `compileSdk = 37` (ADR-023), AGP 8.9.1 or newer and minSdk 34; Room 3.0.x (androidx.room3) with KSP and a SQLiteDriver, checking that its migration testing utilities are available.
3. Create the empty modules with their dependencies.
4. Hilt in `:app` and WorkManager with `HiltWorkerFactory`.
5. Quality: detekt, ktlint or Spotless, lint with warnings as errors, and Kover.
6. Test dependencies in the catalog: coroutines-test, Turbine, AssertK, Robolectric, `connect-testing`, `room-testing`, `work-testing` and Compose UI Test.
7. CI on GitHub Actions.

**Done when:** `./gradlew check` passes on CI with a minimal test per module.

### Phase 2. Domain

1. Models in `:core:model`.
2. `DayAssigner`, test-first: records crossing midnight, sleep assigned to the wake-up day, null offset and DST changes.
3. Repository interfaces.
4. Use cases: `ObserveDashboard`, `ObserveDailySteps`, `ObserveSleep`, `ObserveExercise`, `ObserveWeight`, `ObserveHeartRate`, `ObserveCalories`, `ObserveSyncStatus`, `RequestSync`.

**Done when:** every use case is tested with fakes and domain coverage is at 90 % or higher.

### Phase 3. Room persistence

1. Entities, indexes and converters (`LocalDate`, `Instant`).
2. DAOs: `Flow` for reads, `suspend` functions for writes.
3. `applyChangesPage` transaction (conditional upsert, deletions, day queue and token).
4. Exported schema and creation test.
5. Database driver injected with Hilt and key manager ready for SQLCipher (decision No. 10).
6. Read repositories in `:core:data` mapping entities to domain models.

**Done when:** the DAO tests pass (ranges, cascades, conditional upsert, `IN` chunking).

### Phase 4. Health Connect integration

1. Manifest: `<queries>` with the Health Connect package, read permissions for the six types (plus background and, if applicable, history), rationale activity and `activity-alias` for Android 14+.
2. `HealthConnectClientProvider` and availability check.
3. `HealthConnectDataSource`: token, changes, paged reads, daily aggregation and mapping to DTOs.
4. Permission handling with `PermissionController.createRequestPermissionResultContract()`.

**Done when:** the data source is tested with the fake (paging, denied permissions, errors) and permissions are granted for real on the Pixel.

### Phase 5. Sync engine

1. Write the 14 acceptance scenarios first; they must fail.
2. Implement `StepsSyncer` and `DailyAggregator` until they pass.
3. Add the remaining syncers in order of complexity: calories, weight, exercise, sleep (with stages) and heart rate (with samples and retention).
4. Expired token with deletion reconciliation.
5. Mapping exceptions to `SyncFailure`.

**Done when:** the 14 scenarios pass for all six types.

### Phase 6. Scheduling and concurrency

1. `SyncCoordinator` with a `Mutex`, joining an in-flight sync and a 5-minute throttle.
2. `ProcessLifecycleOwner` observer.
3. Unique periodic `SyncWorker`, scheduled or cancelled according to the background permission.
4. Local reminder after 25 days without syncing (requires `POST_NOTIFICATIONS` on Android 13+).
5. Tiered heart rate retention worker (30 days of detail, then 5-minute buckets).

**Done when:** the concurrency and worker tests pass, and the periodic work appears and disappears as the permission is granted or revoked.

### Phase 7. Onboarding and permissions

1. Availability screen (Health Connect or background read unavailable).
2. Per-type permission request with partial-grant handling.
3. Rationale screen with the privacy policy.
4. Mandatory background permission request, with degraded mode if denied, and optional history permission request.
5. First sync on completion.

**Done when:** every state has its UI test and the flow has been tested manually on Android 14 or newer.

### Phase 8. Dashboard

1. `DashboardViewModel` and screen: per-type cards, freshness and sync indicator.
2. Dashboard charts with a library to be decided (for example, Vico).
3. Pull to refresh.
4. States: initial import, missing permission, no data and error.

**Done when:** the device shows the cache-first-then-update sequence and the ViewModel tests with Turbine cover it.

### Phase 9. Settings and privacy

1. Per-type status (last success, errors) and a sync button.
2. Wipe local data and tokens, returning to the first-run state.
3. Exclude the database from backups (`dataExtractionRules`).
4. Privacy policy reachable from the app.
5. Enable SQLCipher: encrypted driver and a random key protected with the Android Keystore, without requiring an unlocked device. When it is enabled, the unencrypted database is deleted and resynced.
6. "Unlink from Health Connect" (revokes every permission) and a notice when a revoked permission is detected, asking whether to delete that type's local data (kept by default).

**Done when:** wiping data leaves the app as freshly installed and the database does not appear in backups and is encrypted with SQLCipher.

### Phase 10. Hardening

1. Baseline Profile and startup Macrobenchmark.
2. Manual test matrix: several sources at once (watch and phone), travel across time zones, DST change, airplane mode, revoking permissions mid-sync and upgrading from the previous HealthManager.
3. Room migration tests.
4. Accessibility: TalkBack and large font sizes.

**Done when:** the 500 ms goal is met and the manual matrix passes with no failures.

### Phase 11. Lists and detail screens

Follows phase 10 and precedes the Play release (now phase 21): the screens ship in the build handed to contacts. At the time of the 2026-12-19 renumbering, Play was phase 17 (SC-77); the 2026-12-30 and 2027-01-02 renumberings are recorded in SC-82, SC-83 and SC-88.

1. A list per data type: steps (one card per day), sleep (seven-day duration chart, one card per recorded session), weight (trend chart and clickable entries), calories (one card per local clock hour), exercise (one card per session), heart rate (one card per day with the daily summary).
2. A detail screen for steps (hourly distribution with the cumulative and total lines, peak hour), sleep (stage proportion, night progression and breakdown), exercise (summary, origin app and heart-rate chart), a heart-rate day (sample chart with min, average and max) and a weight entry (value, signed change, trend and origin).
3. Hourly steps and calories aggregates stored in Room, read from the Health Connect aggregate `aggregateGroupByDuration` (never summed from records), with a migration and a one-shot backfill.
4. Navigation from the dashboard cards, with the back button and the system back preserving the previous screen's scroll position.

**Done when:** every screen, state and formula in `docs/tasks/P11.md` is implemented and tested, the hourly tables survive the migration and a DST day on a device, and the owner confirms the entry points on the Pixel.

### Phase 12. Material 3 alignment

The UI follows Material 3 (`docs/DESIGN.md` §11, `docs/tasks/P12.md`).

### Phase 13. Warm visual language

The palette, hierarchy and charts of ADR-029 (`docs/tasks/P13.md`).

### Phase 14. Fast first sync and full history on demand

The two-tier import of ADR-030 (`docs/tasks/P14.md`).

### Phase 15. Today first, load on demand, background freshness

Planned on 2026-12-27 from the owner's manual review: stored data is shown at once, today is synchronised before the previous 30 days, lists show 30 days and load 3 months and then a year on request, and the periodic sync kept its configurable interval. ADR-031 (today first, previous 30 days once a day) supersedes part of No. 6 (ADR-006); ADR-032 (history on demand) supersedes ADR-030 and amends No. 9 (ADR-009). Since ADR-047 (2 January 2027) the default interval is 1 hour instead of the 4 hours ADR-031 chose.

**Done when:** the items of `docs/tasks/P15.md` are accepted on a device.

### Phase 16. Owner decisions of 2026-12-29

The open decisions of the analysis run `20261228T161529Z`: heart-rate correctness, honest sync states in
cards, lists and details, and lists and details moved into one module per data type. Detail and decision
record: `docs/tasks/P16.md`.

**Done when:** the items of `docs/tasks/P16.md` are merged and the owner has accepted them on a device.

### Phase 17. Quiet refresh while Room data is recent

When a screen has cached Room data whose most recent successful sync is less than seven elapsed days old,
the existing foreground, periodic and manual sync work continues unchanged, but the screen does not show or
announce a running sync. The screen renders cached Room content immediately and updates when Room emits the
successful write. Use the persisted per-type `last_success_at_epoch_ms` exposed as `lastSuccessAt`, not the
age of the health records themselves. Evaluate dashboard freshness with its existing oldest permitted type;
evaluate each list and detail screen with that screen's type. A missing timestamp or missing cached content
keeps the existing visible initial/running behavior. Ages strictly below seven days are quiet; exactly seven
days and older retain the existing indicator. Failures remain visible, and suppressing a running indicator
must never change sync state or imply success. Full behavior and test requirements are in
`docs/tasks/P17.md`.

**Done when:** P17-01 is merged with the strict seven-day boundary, all dashboard/list/detail surfaces,
tests, and the UI/design documentation in agreement.

**P17-02 (owner decision, 2026-12-30):** a sync the user starts from a sync control is **always** shown,
whatever the age of the cache, also when it joins an automatic run; automatic syncs keep the rule above.
The flag lives on `SyncStatus.Running.userRequested` and is process-wide, so the indicator follows the user
from screen to screen. The repository marks every `MANUAL` call from a control as user-requested; the
coordinator's own triggers and history's "Load more" (which calls the coordinator directly) leave it false.
A request that joins a run in flight republishes the running status with the flag, and the flag resets when
no run is left. Settings "Sync now" stays enabled during an automatic run the policy hides, so a tap joins
it and makes it visible. Full behavior and test requirements are in `docs/tasks/P17.md`.

### Phase 18. Material 3 Expressive: design tokens and navigation transitions

Refine the design with Material 3 Expressive (motion scheme, shape, type, surface tones, component options)
keeping the warm palette of ADR-029, and replace the default screen fade with container transforms, shared
axis, fade through and predictive back. No change to data, sync or contracts. P18-01 records the design in
`docs/DESIGN.md` and ADR-036 for the owner's acceptance. Plan: `docs/tasks/P18.md`.

**Done when:** the items of `docs/tasks/P18.md` are merged and the owner has accepted them on a device.

### Phase 20. Brief and detailed AI reports

Phase 20 improves the AI report's everyday usefulness and lets a reader choose how much AI-written text to read. A
new report opens with a short summary in the top AI card; a clearly labelled control reveals or hides the longer
AI-written explanation. App-computed figure tiles and charts remain visible in both states, in the same order and
presentation they have on `main`. The brief summary and detailed assessment are separate model fields, so the app
never makes a short version by cutting off a longer sentence. The collapsed screen still offers export, and
exported PDF/Markdown always contain the whole report. The report remains transient and no health data is added to
Room.

1. The `summary` is required, 1–2 simple sentences and at most 200 characters, states the main observation and its
   everyday meaning, and uses at most one figure. The detailed `assessment` remains a separate required field.
2. Both cloud and on-device prompts preserve the same answer keys and safety rules. They explain metric terms,
   distinguish observation from cause, compare only with a valid personal baseline, and give optional everyday
   advice only when a specific finding supports it.
3. Only the top AI card's detailed assessment and positive/improvement text expands. The existing segmented list
   below it, including objective figure tiles/charts and the current findings/reference/missing items, remains
   visible in its exact current order and presentation in both states. Expansion does not make another model
   request and does not change the report exported by the share sheet.
4. The summary and assessment use the device's language, region and script under ADR-044. Both export formats carry
   both fields and every existing detailed section.

Detailed item contracts, tests, provider evaluation and device actions are in `docs/tasks/P20.md` and ADR-045.

**Done when:** phase 20's prompt outputs, collapsed/expanded report, locale, exports and owner-reviewed provider/device
checks meet `docs/tasks/P20.md`.

### Phase 21. Google Play release (testing with contacts and, later, production)

Runs after phase 20. The release handoff includes the reviewed brief/expanded AI report, with the declarations and
Data safety answers revalidated against the actual manifest and policy as specified below.

1. Health apps declaration in Play Console, consistent with the manifest permissions.
2. Data safety form and published privacy policy.

**Done when:** Google approves the declaration.

### After the MVP

1. **Product questions (general health focus):** am I sleeping enough this week?, am I moving enough?, how is my weight trending? They are answered with comparisons against the personal baseline, with no health scores or medical advice.
2. **LLM analysis (Phase 19):** (a report can also be exported as PDF or Markdown through the share sheet, ADR-043) `:core:ai` and `:feature:insights`, an on-device model plus Gemini, OpenAI and OpenRouter, reading domain use cases only. Cloud use needs explicit consent, the `INTERNET` permission, updated Data safety and privacy policy (ADR-037..040). The on-device library also sends Google diagnostics without health values, which both declare (ADR-041).
3. **Google Play production release.**
4. **Optional range selector:** the 7/30/90 control the original detail plan mentioned; the phase-11 screens use one fixed window per type (design question Q7) and a selector would be a separate item (X-01).

## Gaps, risks and issues

The two highest-impact risks are not Android-technical but data-related: duplicates across sources (watch, phone, scale and other apps write the same data) and token expiry when there is no background sync. The table orders them by severity with the proposed fix.

| Issue | Impact | Proposal | Severity |
| --- | --- | --- | --- |
| Duplicates across sources | Summing locally inflates steps and calories; sleep and exercise sessions appear twice; heart rate merges every source | Decided: never sum or show repeated data. Steps and calories always through the Health Connect aggregate. Sleep and exercise: detect overlaps between origins and show one session according to a configurable priority. Heart rate and weight: our own deduplication by source priority (method to be decided) | High |
| Token expiry without the background permission | More than 30 days without opening the app forces a resync, and changes older than the re-read window may be lost | Decided: periodic background sync with no need to open the app. If the user denies or revokes the permission, a local reminder after 25 days and a resync with reconciliation | High |
| Quotas with no published figures | The initial load of a year of heart rate data can exhaust the quota, especially in the background | Initial load in the foreground only, in blocks, with backoff; heart rate samples limited to a short window; measure on device in phase 4 | High |
| Health data unprotected at rest | Auto Backup could copy the database to the cloud, and a compromised device exposes it | Decided: exclude the database from backups from v1; SQLCipher prepared from v1 and enabled before handing the app to contacts (cost when opening the database and compatible with Room 3 through its own driver) | High |
| Background read unavailable or denied | Periodic sync, now a product requirement, is lost | Permission requested as a mandatory onboarding step; if denied or the feature is unavailable, degraded mode with a persistent notice (see decisions) | High |
| Product undefined beyond the data | Without knowing which decisions the user makes (goals, trends, alerts), the dashboard is designed blind | Decided: the MVP is a dashboard with all the data; product questions and LLM analysis come afterwards | Medium |
| 30-day window without the history permission | Initial history falls short; after a reinstall the window resets and Room is wiped with the app | Request the history permission as optional, with a configurable range | Medium |
| Changes to data outside the readable window | It is not documented whether the changelog delivers changes to records older than the permitted window | Verify with Health Connect Toolbox in phase 4 and decide whether to store or ignore them | Medium |
| Heart rate volume | Series recorded during workouts produce hundreds of thousands of rows per year | Decided: permanent daily summaries, 30 days of detail and then 5-minute buckets | Medium |
| Local day, time zones and DST | Totals assigned to the wrong day while travelling; 23 or 25 hour days | `local_date` from the record's offset, aggregation with `LocalDateTime` and dedicated tests | Medium |
| Sleep: midnight, naps, multiple sessions, missing stages | Split or duplicated durations; empty charts | Decided: wake-up day; naps kept separate (start between 09:00 and 20:00 and last under 3 hours) and split nights merged (same origin, gap under 2 hours), and show "no stages" when missing | Medium |
| Calories: total or active | Very different figures depending on the source; some sources only write active calories | Decided: total as the primary figure and active as secondary; both in a single aggregation request | Medium |
| Local data after revoking permissions | Tension between keeping data on screen and the user's privacy expectations | Decided: on detecting the revocation, ask whether to delete local data (kept by default); unlink option in Settings | Medium |
| First run without cache | The goal of showing data instantly is not met on day one | Import the most recent week first and show progress | Medium |
| Health Connect unavailable or outdated (Android 13 or lower) | No new data | Solved by minSdk 34: Health Connect ships with the system | Low |
| Phone steps under a synthetic package | Filters based on a hard-coded package name fail | Do not filter origins by package in v1 | Low |
| `getChanges` with page size only in alpha | Less control over page size with the stable version | Use 1.1.0 behind `HealthConnectDataSource` and migrate once 1.2.0 is stable | Low |

### Pending verification

| What to verify | Why it matters | When |
| --- | --- | --- |
| Whether auto-delete scheduled in Health Connect emits `DeletionChange` entries in the changelog | The app would mirror those deletions and lose history it is meant to keep, with no way to tell them apart from a manual deletion (the event only carries the id) | Phase 4 |
| Whether the changelog delivers changes to records older than the readable window | Decides whether those changes are stored or ignored | Phase 4 |
| Whether the 30-day window is counted from the first permission granted to the old app | It may provide more history without requesting the history permission | Phase 4 |
| Exact exception type for exhausted quota and for background reads without permission | Mapping errors to `SyncFailure` depends on it | Phase 4 |
| Migration testing utilities available in Room 3 | Phase 10 migration tests depend on them | Phase 1 |

### Already solved by the design

- **Deletions without type or date:** record tables keep the id and dates to know which day to recompute.
- **Changes during the initial load:** the token is requested before reading.
- **Data and token drifting apart:** same transaction per page.
- **Process death between write and aggregation:** persistent `dirty_day` queue.
- **Concurrent syncs:** process-wide `Mutex` and joining the in-flight run.
- **Stale versions arriving late:** conditional upsert by `last_modified`.

## Decisions

All decisions are closed: the two cross-cutting ones and the 17 numbered ones. They were reviewed one by one in the order of the No. column, closing first the ones that constrained others: distribution, relationship with HealthManager, minSdk and library versions.

| No. | Decision | Options | Initial recommendation | Status |
| --- | --- | --- | --- | --- |
|  | Duplicates across sources |  | Decided: never sum or show repeated data. The per-type method is set in No. 8 | Decided |
|  | Background sync |  | Decided: periodic and frequent, with no need to open the app. The frequency is set in No. 6 | Decided |
| 1 | Distribution | Personal use, Google Play testing tracks or Google Play production | Decided: portfolio and distribution to contacts through Play testing tracks; production later, not a priority | Decided |
| 2 | Relationship with HealthManager | Independent project or foundation for the LLM analysis | Decided: this is HealthManager rebuilt from scratch and it replaces the previous version | Decided |
| 3 | minSdk | 28 or 34 | Decided: minSdk 34 (Android 14) | Decided |
| 4 | Room version | 2.8.x or 3.0.x | Decided: Room 3.0.x (`androidx.room3`) | Decided |
| 5 | `connect-client` version | 1.1.0 stable or 1.2.0 alpha | Decided: 1.1.0 now; move to 1.2.0 once it reaches beta or stable | Decided |
| 6 | Background sync frequency | 15 minutes, 1 hour or 2 to 4 hours | Decided: 1 hour by default, adjustable in Settings (ADR-047) | Decided |
| 7 | Background permission denied or unavailable | Block the app or degraded mode | Decided: degraded mode with a persistent notice and a reminder after 25 days | Decided |
| 8 | Deduplication method for sleep, exercise, heart rate and weight | Source priority, automatic rule or both | Decided: configurable source priority plus overlap detection | Decided |
| 9 | History depth | 30 days or history permission with a configurable range | Decided: optional history permission; lists load 30 days, then 3 months and a year on request (ADR-032) | Decided |
| 10 | Database encryption | None or SQLCipher | Decided: SQLCipher prepared from v1 and enabled before handing the app to contacts; database always excluded from backups | Decided |
| 11 | Heart rate sample retention | 7, 30, 90 days or everything | Decided: tiered, 30 days of detail and then 5-minute buckets | Decided |
| 12 | Sleep day | Start day or wake-up day | Decided: wake-up day | Decided |
| 13 | Naps | Add to the night or keep separate | Decided: night and naps kept separate; split nights from the same origin merged | Decided |
| 14 | Primary calories | Total, active or both | Decided: total as the primary figure and active as secondary when available | Decided |
| 15 | Data after revoking permissions | Keep or delete | Decided: ask on detecting the revocation, keeping data by default; unlink from Settings | Decided |
| 16 | Units | Fixed metric or per regional settings | Decided: per regional settings, metric by default | Decided |
| 17 | Product questions | To be defined | Decided: the MVP is a dashboard with all the data; general health questions and integration with several LLMs come afterwards | Decided |

### Decision log

- **AI report quality, ADR-042 (1 January 2027):** reports carry app-computed summaries of the previous 30 days (consent version 2), may quote two sourced general figures for sleep and activity, come back as structured data that the app draws, and their prompts are replaceable resource files.
- **Report assessment and export, ADR-043 (1 January 2027):** the report opens with a plain-language assessment with habit advice, and can be shared as PDF or Markdown.
- **Report language, ADR-044 (1 January 2027):** the language of every report is verified on the device; one in another language is translated once by the phone's model or not shown.
- **compileSdk 37, ADR-023 (14 December 2026):** the AndroidX releases the app needs require API 37 to compile; `compileSdk` moves to 37 while `targetSdk` stays 36 and `minSdk` 34 (ADR-003 unchanged).
- **Toolchain versions (13 December 2026):** Gradle 8.14.3, AGP 8.13.2, Kotlin 2.2.21 and the rest of the approved table are in `docs/VERSIONS.md`; `gradle/libs.versions.toml` is the source of truth. AGP 9.x is deferred because it switches to built-in Kotlin.
- **Non-functional requirements, ADR-021 (13 December 2026):** English and Spanish UI, Material 3 light/dark following the system with dynamic colour on Android 12+, and an accessibility baseline of 48 dp targets, described icons, AA contrast, 200 % font scale and one merged semantics node per card.


- **`versionCode` and deployment (21 December 2026):** `versionCode` moves only when a build is deployed through Google Play or Firebase App Distribution; the bump is part of the deployment change and must be strictly greater than the highest code already published (ADR-028).
- **`versionCode` starts at 3 (29 December 2026):** the previous app's last build declared `versionCode = 2` (v1 `app/build.gradle.kts` at `fcc8466`), so the app starts at `3` to install over any device carrying v1; nothing was ever uploaded to Play, so no published code is skipped (ADR-035). Supersedes ADR-028's starting value only; the deployment-time bump stays.
- **Specification decisions (13 December 2026):** D-01, D-04..D-07, D-09 and D-11 are recorded in docs/tasks/README.md section 5. D-02 is also closed: nothing was ever uploaded to Play, so v2 starts at `versionCode = 3` / `versionName = 1.0.0` (ADR-035 raised the original `1` above v1's last build). D-03 (version table) is delegated to the agent and recorded in `docs/VERSIONS.md`; D-08 and D-10 remain owned by their named tasks.
- **ML Kit diagnostics, ADR-041 (31 December 2026):** the on-device library sends Google diagnostics and usage data without content; the owner keeps the on-device model and declares it (P19-18).
- **AI analysis as Phase 19, ADR-037..040 (31 December 2026):** on-device and cloud providers; keys built in while the owner is the only user and user-supplied before production; twelve entry points; consent before any cloud request; reports are not stored.
- **Module per data section, ADR-020 (13 December 2026):** each data type has its own feature module holding its dashboard card; `:feature:dashboard` is a layout with slots composed by `:app`; `:feature:metrics` is kept for post-MVP detail. Supersedes the four-feature layout above.

- **Duplicates across sources (13 December 2026):** repeated data is never summed or shown. Steps and calories use the Health Connect aggregate; sleep, exercise, heart rate and weight use our own deduplication, with the method set in No. 8.
- **Background sync (13 December 2026):** periodic and frequent, with no need to open the app; it reads from Health Connect and writes to Room. The permission is requested as a mandatory onboarding step. Frequency and behaviour on denial are set in No. 6 and 7.
- **Distribution (13 December 2026):** the priority is the portfolio and, possibly, distribution to contacts through Google Play testing tracks; production is a later goal with no priority. The app is designed Play-ready from the start: minimum permissions, rationale screen with a real privacy policy and the database excluded from backups. The developer account is personal and predates November 2023, so the 12 testers for 14 days requirement does not apply. A closed test already requires the health apps declaration in Play Console.
- **Relationship with HealthManager (13 December 2026):** this project is HealthManager rebuilt from scratch, because the previous design is unsatisfactory, and it replaces it. v1 covers sync, Room and UI; AI analysis, integrating several LLMs as in the previous app, comes after the MVP as `:core:ai` and `:feature:insights` modules reading from the domain use cases. Data decisions (history and heart rate retention) are made with that analysis in mind.
- **Replacing the old app (13 December 2026):** the old HealthManager's applicationId is reused so the new app replaces it as an update. The steps are in the development plan, section "Replacing the previous HealthManager".
- **Lesson from the previous design (13 December 2026):** its biggest problem was reading and syncing from Health Connect into Room. The sync engine is the critical piece and is validated first.
- **minSdk, No. 3 (13 December 2026):** 34 (Android 14). Health Connect ships with the system and the install and update flows disappear.
- **Frequency, No. 6 (13 December 2026):** hourly by default, adjustable in Settings (WorkManager's minimum for periodic work is 15 minutes). ADR-031 (27 December 2026) raised the default to 4 hours; ADR-047 (2 January 2027) restored it to 1 hour, so the default is 1 hour again and the four choices are unchanged.
- **Background permission denied, No. 7 (13 December 2026):** degraded mode with a persistent notice and a local reminder after 25 days.
- **Deduplication, No. 8 (13 December 2026):** configurable source priority plus overlap detection; rules in the sync engine, section 8.
- **History, No. 9 (13 December 2026):** optional history permission, 1 year by default. Since ADR-032 the depth is loaded on demand from each list; the 1-year default no longer applies.
- **Units, No. 16 (13 December 2026):** per regional settings, metric by default.
- **Room, No. 4 (13 December 2026):** Room 3.0.x (`androidx.room3`), with KSP and a `SQLiteDriver`. Room 2.x is in maintenance mode, Room 3 is coroutines-first and leaves the project ready for KMP. SQLCipher supports Room 3 through its own driver. Phase 1 checks that the migration testing utilities are available.
- **connect-client, No. 5 (13 December 2026):** start on stable 1.1.0 and move to 1.2.0 once it reaches beta or stable. The SDK is isolated in `HealthConnectDataSource`, so the upgrade touches a single module. If change pages turn out too large in phase 4, moving to the alpha early for the `getChanges` page size will be evaluated.
- **Encryption, No. 10 (13 December 2026):** the `SQLiteDriver` is injected with Hilt from v1 and the key manager is ready. SQLCipher is enabled before the first test with contacts (phase 9 exit criterion). The random key is protected with the Android Keystore without requiring an unlocked device, so background sync keeps working. If the key is lost, the database is deleted and resynced from Health Connect.
- **Heart rate retention, No. 11 (13 December 2026):** tiered. Samples from the last 30 days are kept in full detail; older ones are condensed into 5-minute buckets (min, mean, max and sample count) kept indefinitely, computed from the preferred source's samples. Daily summaries are always kept. Changing the source priority only recomputes the last 30 days.
- **Sleep day, No. 12 (13 December 2026):** each session is assigned to the day it ends, using the end's local date with the offset stored in the record itself. Today's sleep is the night just slept.
- **Naps and split nights, No. 13 (13 December 2026):** a nap is a session starting between 09:00 and 20:00 local time and lasting under 3 hours. Night sessions from the same origin less than 2 hours apart form a single night, assigned to the wake-up day of the last one; the gap counts as awake time. The dashboard shows the night as the main figure and naps separately, with the daily total available. The thresholds are tunable and covered by tests.
- **Calories, No. 14 (13 December 2026):** both total and active calories are read. The primary figure is the total (it includes basal metabolism) and active calories are shown as secondary when available. Both metrics are requested in the same per-day aggregation request. If a day only has active calories, the total shows as "no data". The justification for the extra permission is written for the Play declaration.
- **Data after revoking permissions, No. 15 (13 December 2026):** when a permission is revoked, syncing that type stops. On the next app open, the app asks whether to also delete that type's local data; until the user answers, it is kept. Settings includes "Unlink from Health Connect" (revokes every permission from within the app, as the official test cases require) with the same question. The privacy policy explains this retention and deletion behaviour.
- **Product questions and MVP scope, No. 17 (13 December 2026):** the MVP is only a dashboard with all the data, plus the essential onboarding and Settings. After the MVP come the per-type detail, general health questions (sleep, activity and weight) and integration with several LLMs to help analyse the data, as in the previous app.
- **Mockup screens, answers (19 December 2026):** the thirteen design questions are answered in `docs/tasks/mockup-screens-decisions.md`: sleep duration is time **asleep**; the sleep detail header keeps the **wake date** (ADR-012 unchanged); total calories stay primary (ADR-014 unchanged); heart rate **gets a list and a day detail** and weight **gets a detail screen**, both added as P11-19 and P11-20 because the requirement had no mockup for them; the weight axis runs from the first to the last entry; calories lists 30 days and the rest 365; the AI buttons render **disabled**; the sleep list shows **recorded sessions** (ADR-026 supersedes ADR-013's presentation sentence, the merge rule stands); `SLEEPING`/`UNKNOWN` count as **Light**; the Settings button stays; dashboard card content is unchanged; the steps unit is shown once.
- **Screens before the Play release (19 December 2026):** the lists and detail screens run before the Play handoff, so the build handed to contacts carries them. Recorded as SC-75 (the order) and SC-77 (the renumbering: screens are phase 11, the release was phase 17 at that time; it was phase 18 after SC-82, phase 20 after SC-83 and phase 21 after SC-88). ADR-001's distribution plan is untouched.
- **AI providers' terms accepted for an owner-only build (2 January 2027):** P19-21 answered Play's AI policy, the Gemini consumer-use terms and OpenAI's key guidance against the app as it would be distributed. The owner keeps the three providers and adds no report control while the app is his alone (ADR-046), and the gaps stay open as P19-37, P19-38 and P19-39, blockers for any distribution including the closed testing track. No key is built into the artifact either way (ADR-038 step 2, P19-20).
- **Brief and detailed AI reports (2 January 2027):** after the owner asked for a short initial analysis with an expandable full report, phase 20 defines the response contract, prompt improvements, screen behaviour, complete exports and quality review. Play release moves to phase 21; SC-88 records the renumbering and ADR-045 the product decision.
- **List and detail screens planned (19 December 2026):** a requirement document and a mockup set define lists per data type and detail screens, with hourly steps and calories aggregates stored in Room. They are phase 11 (`BACKLOG.md`, `docs/tasks/P11.md`). The structural decisions are written as ADR-024 (hourly aggregates in Room), ADR-025 (screens in `:feature:metrics`, routes in `:app`) and ADR-026 (sleep list of recorded sessions), and the thirteen answers are in `docs/tasks/mockup-screens-decisions.md`.
- **Phase 11 decisions accepted (20 December 2026):** the owner accepted ADR-024, ADR-025 and ADR-026 in P11-01. Hourly steps and calories are stored in Room and read only from the Health Connect aggregate; every list and detail screen lives in `:feature:metrics` with routes and arguments in `:app`; the sleep list presents recorded sessions while the night aggregate keeps ADR-013's merge. The phase-11 items are unblocked from this date.
- **Charts decision superseded, ADR-029 (24 December 2026):** ADR-022 chose Vico, and no module ever added it. ADR-029 draws the charts of `docs/DESIGN.md` §12 with `Canvas` and adds no dependency, which supersedes ADR-022's decision; the ADR stays as history.
- **Warm visual language, ADR-029 (24 December 2026, accepted):** the UI adopts the warm palette, hierarchy and charts of the owner's Stitch reference. System fonts and dynamic colour stay (answered by the owner). Implemented by phase 13 (`docs/tasks/P13.md`).
- **Two-tier history sync, ADR-030 (2026-12-26):** the automatic import covers 30 days; opening a list imports that type's configured range (1 year by default) in the background; the calories list reads 365 days; every list is newest first. No. 9 (history permission optional, 1 year by default) is unchanged. Superseded by ADR-032 on 2026-12-27.
- **Today first, ADR-031 (2026-12-27, accepted):** every run reads today for all permitted types before the per-type sync, and re-reads the previous 30 days at most once per local day and per type, without moving changes tokens or import cursors; a run already in flight is never preempted. The default background interval was 4 hours and a stored user choice is kept. Supersedes No. 6 (ADR-006) in part; its interval decision is superseded by ADR-047.
- **History on demand, ADR-032 (2026-12-27, accepted):** lists show 30 days and load 3 months and then a year from a button at their end, for that type only, remembering the depth; the history permission is asked for by that button and a denial hides it; the history-range setting is removed; charts and detail screens never request older data. Supersedes ADR-030 and amends No. 9 (ADR-009).
- **Background sync defaults to one hour, ADR-047 (2 January 2027, accepted):** the default interval is back to 1 hour and stays configurable (15 minutes, 1, 2 or 4 hours); a stored choice is kept and no migration rewrites it. Supersedes decision 4 of ADR-031; its today-first, daily-30-day and no-preemption decisions stay in force. POT-001 of the analysis run `20270102T154119Z` raised the contradiction with the stated requirement.
- **Material 3 Expressive, ADR-036 (30 December 2026):** the owner chose mockup option B for phase 18: tonal warm surfaces instead of card borders (amends ADR-029's flat bordered look), a ten-step shape scale with connected list groups, larger figures, emphasized type, one dashboard column from font scale 1.5 below 600 dp, and container-transform, shared-axis and fade-through transitions with predictive back. Values: `docs/DESIGN.md` section 14.
- **Phase 16 owner decisions (29 December 2026):** the owner answered the open questions of analysis run `20261228T161529Z`. ADR-033 (heart-rate chunked transactions and the token after the page) relaxes the atomicity principle for heart rate only, and ADR-034 (lists, details and cards per type module, shared UI in `:core:ui`) supersedes ADR-025. The record of every decision and the step-by-step instructions are in `docs/tasks/P16.md`; the items are `BACKLOG.md` phase 16.

## References

- [Synchronize data](https://developer.android.com/health-and-fitness/health-connect/sync-data): Changes API, per-type tokens, expiry and recovery strategies.
- [Read raw data](https://developer.android.com/health-and-fitness/health-connect/read-data): foreground and background reads, and steps counted by the phone.
- [Read aggregated data](https://developer.android.com/health-and-fitness/health-connect/aggregate-data): priority-based deduplication, period aggregation and the 30-day window.
- [Plan to avoid rate limiting](https://developer.android.com/health-and-fitness/health-connect/rate-limiting): call limits and recommendations.
- [Get started with Health Connect](https://developer.android.com/health-and-fitness/health-connect/get-started): availability, manifest, permissions and SDK requirements.
- [Create unit tests using the Health Connect Testing library](https://developer.android.com/health-and-fitness/health-connect/test/unit-tests): `FakeHealthConnectClient` and `FakePermissionController`.
- [Health Connect release notes](https://developer.android.com/jetpack/androidx/releases/health-connect): `connect-client` and `connect-testing` versions.
- [TotalCaloriesBurnedRecord](https://developer.android.com/reference/android/health/connect/datatypes/TotalCaloriesBurnedRecord) and [ActiveCaloriesBurnedRecord](https://developer.android.com/reference/android/health/connect/datatypes/ActiveCaloriesBurnedRecord): total versus active energy.
- [SleepSessionRecord](https://developer.android.com/reference/androidx/health/connect/client/records/SleepSessionRecord): sleep sessions and stages.
- [Health Connect Jetpack SDK beta](https://android-developers.googleblog.com/2025/03/health-connect-jetpack-sdk-now-in-beta.html): background and history permissions.
- [AndroidX versions](https://developer.android.com/jetpack/androidx/versions) and [Room 3](https://developer.android.com/jetpack/androidx/releases/room3): Room versions.
