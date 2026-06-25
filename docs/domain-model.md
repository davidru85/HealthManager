# Domain Model & Use Cases

The domain layer is **pure Kotlin** — the contract every other layer is written against. Files:
[domain/model](../app/src/main/java/com/ruizurraca/healthmanager/domain/model/),
[domain/repository](../app/src/main/java/com/ruizurraca/healthmanager/domain/repository/),
[domain/usecase](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/),
[domain/analytics](../app/src/main/java/com/ruizurraca/healthmanager/domain/analytics/).

## `HealthRecord` — the sealed core type

[domain/model/HealthRecord.kt](../app/src/main/java/com/ruizurraca/healthmanager/domain/model/HealthRecord.kt)
defines a `sealed interface HealthRecord` with one subtype per category. Every subtype carries the
three **common Health Connect fields** that all caching/sync logic relies on:

| Field | Source | Why it matters |
|-------|--------|----------------|
| `id` | `metadata.id` | Room **primary key** → upsert dedup; also the only data a `DeletionChange` provides |
| `lastModifiedTime` | `metadata.lastModifiedTime` | stale-write protection during incremental sync |
| `packageName` | `metadata.dataOrigin.packageName` | source attribution |

Subtypes and their category-specific fields:

- **`Steps`** — `startTime`, `endTime`, `count: Long`
- **`Weight`** — `time`, `weightKg: Double`
- **`Sleep`** — `startTime`, `endTime`, `durationMinutes`, `stages: List<SleepStage>`
- **`HeartRate`** — `startTime`, `endTime`, `minBpm`, `maxBpm`, `avgBpm`, `samples: List<HeartRateSample>`
- **`Calories`** — `startTime`, `endTime`, `calories: Double`, `type: CalorieType {ACTIVE, BASAL}`
- **`ExerciseActivity`** — `startTime`, `endTime`, `exerciseType: String`, `title?`, `notes?`

High-frequency child types are `@Serializable` because they are persisted as **JSON columns** (see
[persistence.md](persistence.md)):

- `SleepStage(type: SleepStageType, startTime, endTime, durationMinutes)` with
  `SleepStageType {AWAKE, SLEEPING, OUT_OF_BED, LIGHT, DEEP, REM, UNKNOWN}`.
- `HeartRateSample(time, bpm)`.

`Instant` fields inside `@Serializable` types use the in-file **`InstantSerializer`** (ISO-8601
string). Reuse it for any new `Instant` field on a serialized type.

### Exhaustiveness is a feature

Because `HealthRecord` is sealed, **prefer exhaustive `when` without an `else`**. Adding a 7th
category should light up compile errors at every `when` that must handle it — that is how you find
all the call sites that need updating (sync grouping, mappers, payload builder, etc.). Do not add a
catch-all `else` to silence these.

## AI DTOs

[domain/model/AiModels.kt](../app/src/main/java/com/ruizurraca/healthmanager/domain/model/AiModels.kt)
holds the serializable request/response contract sent to AI providers. It is **summarized**, not raw:
the use case aggregates records into compact daily rows before serializing.

- `AiAnalysisRequest(userId, syncRange, metrics, category?, activityId?, language?)`
- `AiSyncRange(startIso, endIso)`
- `AiMetrics(steps, weight, heartRateSummary, sleep, calories, activities)` — each a list of:
  - `AiStepRecord(date, totalCount)`
  - `AiWeightRecord(timeIso, weightKg)`
  - `AiHeartRateSummaryRecord(date, avgBpm, maxBpm, minBpm)`
  - `AiSleepRecord(date, durationMinutes)`
  - `AiCalorieRecord(date, activeKcal, basalKcal)`
  - `AiActivityRecord(date, type, durationMinutes, title?, notes?)`
- `AiAnalysisResponse(reportId, timestampIso, markdownReport)`

`category` / `activityId` select scope (dashboard vs. one category vs. one activity); `language`
carries the device locale so the report is generated in the user's language. See
[ai-analysis.md](ai-analysis.md).

## Sync metadata

[domain/model/SyncMetadata.kt](../app/src/main/java/com/ruizurraca/healthmanager/domain/model/SyncMetadata.kt)
tracks per-category sync state: `lastFullSyncStatus: SyncStatus {NOT_STARTED, IN_PROGRESS, COMPLETED,
FAILED}`, full-sync boundaries, `lastImportedTimeWindow` (resumable imports), `changesToken`,
`lastIncrementalSyncTime`, and the last failure time/reason.
[SyncChangesResult.kt](../app/src/main/java/com/ruizurraca/healthmanager/domain/model/SyncChangesResult.kt)
wraps a Health Connect changes page: `upsertedRecords`, `deletedIds`, `nextChangesToken`, `hasMore`.
Both are consumed by the sync state machine in [health-connect-sync.md](health-connect-sync.md).

## Repository interfaces

In [domain/repository](../app/src/main/java/com/ruizurraca/healthmanager/domain/repository/):

- **`HealthRepository`** — the data port. Three families of methods:
  1. `getXxxRecordsFlow()` → reactive Room streams for the UI.
  2. `getXxxRecords(start, end)` (suspend) → point-in-time Room reads for analysis payloads.
  3. `fetchXxxFromHealthConnect(start, end)` + `insertXxx(...)` + `deleteRecords(ids)` → sync I/O.
  Plus the Changes API: `getChangesToken(category)`, `getChanges(category, token)`.
- **`SyncMetadataRepository`** — get/save `SyncMetadata` per category.
- **`AiAnalysisProvider`** — the analysis contract (`id`, `displayName`, `events`,
  `analyzeHealthData(request, aiChoice?)`). `LocalAiProvider` / `RemoteAiProvider` are the two
  provider roles routed by `RoutingAiAnalysisProvider`.

The category key is a **lowercase string** (`"steps"`, `"weight"`, `"sleep"`, `"heart_rate"`,
`"calories"`, `"activity"`). This string is the join across sync metadata, the Changes API, and the
payload builder. Note `"activity"` (not `"exercise"`) and `"heart_rate"` (underscore). When adding a
category, register it consistently everywhere that switches on this key.

## Use cases

- **[GetHealthDataUseCase](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/GetHealthDataUseCase.kt)** —
  thin pass-through exposing each category's reactive `Flow` to ViewModels.
- **[SyncHealthDataUseCase](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/SyncHealthDataUseCase.kt)** —
  the **sync state machine** (initial / incremental / token-recovery). Detailed in
  [health-connect-sync.md](health-connect-sync.md).
- **[RequestAiAnalysisUseCase](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/RequestAiAnalysisUseCase.kt)** —
  picks the range (dashboard = last 90 days; a category = all history from `Instant.EPOCH`), reads
  Room, aggregates into `AiMetrics` (daily grouping in UTC), stamps the device language, and calls
  the provider. Returns `Result<AiAnalysisResponse>`.

All use cases return `Result<…>` for fallible operations and are constructor-injected (`@Inject`),
making them trivial to unit-test with MockK fakes — see [testing.md](testing.md).

## Analytics

[domain/analytics](../app/src/main/java/com/ruizurraca/healthmanager/domain/analytics/) holds pure
functions that turn `List<HealthRecord.X>` into chart/summary view data (e.g. hourly step buckets,
sleep-phase breakdowns, weight trend). They have **no dependencies** and are the cheapest things in
the codebase to test — add a test alongside any new analytic.
