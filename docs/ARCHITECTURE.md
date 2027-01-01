# Architecture

Condensed from `HealthManager_definition.md`; the definition prevails if they diverge.

Clean Architecture across Gradle modules. Dependencies point inward: features (MVVM) and the data layer depend on the domain; the domain is pure Kotlin so TDD runs on the JVM.

Runtime data flow: Health Connect → SyncEngine → Room → Flow → ViewModel → Compose. Never Health Connect → screen.

## Modules

| Module | Type | Contents | Depends on |
| --- | --- | --- | --- |
| `:app` | Android app | Hilt `Application`, `MainActivity`, `NavHost`, WorkManager config, manifest (permissions, rationale activity); composes the routes and fills the dashboard slots | All |
| `:build-logic` | Included build | Convention plugins: android-library, compose, hilt, jvm-library, room, testing | none |
| `:core:model` | Kotlin JVM | Domain models (`DailySteps`, `DailyCalories`, `ExerciseSession`, `SleepSession`, `WeightEntry`, `HeartRateDaily`), enums (`HealthDataType`, `ExerciseType`, `SleepStageType`, `UnitSystem`, `SyncTrigger`, `TypePhase`), sync types (`SyncStatus`, `SyncFailure`, `TypeSyncState`, `SyncReport`) | none |
| `:core:domain` | Kotlin JVM | Repository interfaces, use cases, rules (day assignment, freshness), `DomainConstants` | `:core:model` |
| `:core:database` | Android lib | Room entities, DAOs, changes appliers, converters, migrations, exported schemas; uses only database-owned `EpochWindow` for reconciliation | `:core:model` |
| `:core:healthconnect` | Android lib | `HealthConnectDataSource`, availability, permissions, `Record` → DTO mapping, SDK test fixtures | `:core:model` |
| `:core:data` | Android lib | Repositories, `SyncEngine`, per-type syncers, `SyncCoordinator`, workers, settings, legacy cleanup | `:core:domain`, `:core:database`, `:core:healthconnect` |
| `:core:designsystem` | Android lib | Material 3 theme, components and layout primitives; no domain/model dependency; no chart dependency (ADR-029: every chart is `Canvas`) | none |
| `:core:testing` | Kotlin JVM | Fakes, `MainDispatcherRule`, `FakeClock`, `TestDates`, builders | `:core:domain` |
| `:core:ai` | Android lib | The AI providers (cloud through Ktor, on-device through ML Kit), the payload's JSON, the answer's schema and parser, the platform language detector (ADR-044), prompts (text files under `resources/prompts/<version>`, named by `active.txt` and read through `PromptSource`) and serialization; declares `INTERNET` (ADR-037) | `:core:model`, `:core:domain` |
| `:core:ui` | Android lib | The list and detail components several features share: charts, scaffold, states, tones, the heart-rate chart card and its mapper (ADR-034) | `:core:model`, `:core:domain`, `:core:designsystem` |
| `:feature:onboarding`, `:feature:dashboard`, `:feature:settings` | Android libs | Screens + ViewModels. `:feature:dashboard` is the layout with slots and owns `PermissionViewModel` (the grant request every screen shares) | `:core:model`, `:core:domain`, `:core:designsystem`, `:core:ui` |
| `:feature:steps`, `:feature:heartrate`, `:feature:sleep`, `:feature:weight`, `:feature:calories`, `:feature:exercise` | Android libs | One per data type (ADR-020, ADR-034): the type's dashboard card, list and detail (composable + ViewModel) | `:core:model`, `:core:domain`, `:core:designsystem`, `:core:ui` |
| `:feature:insights` | Android lib | The AI report screen and its ViewModel (phase 19); the report as a document, its Markdown and PDF writers, and the `ReportFiles` contract `:app` implements with a `FileProvider` (ADR-043) | `:core:model`, `:core:domain`, `:core:designsystem`, `:core:ui` |

## Rules

- Features never depend on `:core:data`; Hilt binds implementations.
- Feature modules never depend on each other. `:feature:dashboard` exposes slots; `:app` composes the dashboard by passing each type module's card into them (ADR-020).
- No `androidx.health.connect` type leaves `:core:healthconnect`. An SDK upgrade touches one module.
- Inject `Clock`, `ZoneId`, dispatchers.

## Main contracts

```kotlin
enum class HealthDataType { STEPS, EXERCISE, SLEEP, WEIGHT, HEART_RATE, CALORIES }

sealed interface SyncStatus {
    val lastSuccessAt: Instant?
    data class Idle(override val lastSuccessAt: Instant?) : SyncStatus
    data class Running(override val lastSuccessAt: Instant?, val pending: Set<HealthDataType>) : SyncStatus
    data class Failed(override val lastSuccessAt: Instant?, val reason: SyncFailure) : SyncStatus
}

// Card use cases (ADR-020, `:core:domain` package `...core.domain.usecase`): ObserveStepsCardUseCase,
// ObserveCaloriesCardUseCase, ObserveExerciseCardUseCase, ObserveSleepCardUseCase,
// ObserveWeightCardUseCase, ObserveHeartRateCardUseCase, plus ObserveDashboardUseCase,
// ObserveSyncOverviewUseCase, ObserveRevocationPromptUseCase, ObserveTodayUseCase and RequestSyncUseCase.
// Repository ports (`:core:domain`, package `...core.domain.repository`): StepsRepository,
// CaloriesRepository, ExerciseRepository, SleepRepository, WeightRepository, HeartRateRepository,
// SourcePriorityRepository, SettingsRepository, HealthAccessRepository, DataLifecycleRepository,
// HistoryDepthStore (ADR-032: the per-type requested/loaded depth the lists read and the import follows),
// RecentReadStore (ADR-031: the last local day the previous-30-days pass ran per type).
// `SyncEngine.readWindow(window, include)` calls `TypeSyncer.readWindow` on every permitted type in the
// canonical order, under the same lock as `syncAll`, and returns the types that succeeded. `SyncPasses`
// (`:core:data/sync/SyncPasses.kt`) is the only caller: `today()` reads the local day so far at the start
// of every run. It moves neither a token nor a cursor, and a failing type is logged by class and skipped,
// never marked failed.
// Fakes for all of them live in `:core:testing/.../fakes`.
interface SyncRepository {
    val status: StateFlow<SyncStatus>
    fun observeTypeStates(): Flow<Map<HealthDataType, TypeSyncState>>
    suspend fun sync(trigger: SyncTrigger): SyncReport
}

interface HealthConnectDataSource {
    suspend fun availability(): HcAvailability
    suspend fun grantedPermissions(): Set<String>
    suspend fun isBackgroundReadAvailable(): Boolean
    suspend fun isHistoryReadAvailable(): Boolean
    suspend fun changesToken(type: HealthDataType): String
    suspend fun changes(token: String): HcChangesPage
    suspend fun read(type: HealthDataType, window: TimeWindow, pageToken: String?): HcRecordsPage
    suspend fun aggregateDaily(type: HealthDataType, days: ClosedRange<LocalDate>): List<HcDailyAggregate>
    suspend fun aggregateHourly(
        type: HealthDataType,
        start: LocalDateTime,
        endExclusive: LocalDateTime,
        recordClasses: Set<HcRecordClass>,
    ): List<HcDurationAggregate>
}
```

Canonical text for `SyncFailure`, `TypeSyncState`, `SyncReport`, the repository
ports and the settings model: `docs/tasks/P2.md` items P2-01 and P2-05. The model
files live in `:core:model` under `com.ruizurraca.healthmanager.core.model`
(`SyncFailure`, `SyncStatus`, `SyncTrigger`, `TypeSyncState`, `ImportProgress`,
`SyncReport`, `DailySteps`, `DailyCalories`, `HeartRateDaily`, `WeightEntry`,
`ExerciseSession`, `SleepSession`/`SleepNight`/`SleepDay`, `PermissionState`,
`HealthAvailability`, `ExerciseType`, `UnitSystem`, `AppSettings`,
`HealthPermissionRequest`, `DataTypeOrder`); `:core:model` cannot see
`DomainConstants`, so `AppSettings` carries the two documented defaults as literals
and P2-04's constants are asserted equal to them. Domain-owned
`HealthPermissionRequest`, `DATA_TYPE_ORDER` and `DASHBOARD_TYPE_ORDER` are the only
ordering/permission-request vocabulary visible to features; SDK permission strings
are confined to `:core:healthconnect` and adapted by `:app`.

## Hilt modules

All `@Module` classes live in `:app`, package `com.ruizurraca.healthmanager.di`.

- `HealthConnectModule`: lazy `HealthConnectClientProvider`; client created only when `getSdkStatus == SDK_AVAILABLE`, otherwise the data source answers `Unavailable`.
- `DatabaseModule`: the encrypted `SQLiteDriver` (P9-06), the `HealthDatabase`, and the `EncryptedDatabaseMigrator`. `DatabaseAccessModule` supplies `DatabaseAccess` + `TransactionRunner` + the DAOs, so DAOs stay behind the database access boundary and both modules stay under detekt's function budget.
- **Encryption (P9-06, ADR-010).** `EncryptedSqlCipherDriver` wraps `net.zetetic.database.sqlcipher.driver.SQLCipherDriver` (V-07) and does everything that can fail inside `open`: `System.loadLibrary("sqlcipher")`, the verified-plaintext replacement, the `KeystoreDatabaseKeyManager` passphrase, then the open. Room builds eagerly and opens on the first query (measured), so graph construction touches neither the Keystore nor native code — a JVM test host can still build the app graph. A confirmed `DatabaseKeyLostException` deletes the file and resyncs; every other failure (wrong key, corruption, `IOException`, full disk) propagates with every byte on disk (SC-56), and a refused `Context.deleteDatabase` stops the open instead of building on that file. Logs carry the reason only (`db recreated reason=KeyLost`), never a message that could hold a path or key material. The database is built with `setSingleConnectionPool()`: SQLCipher turns a `BEGIN DEFERRED` into `BEGIN EXCLUSIVE`, which is a write, and Room's default pool opens pooled read connections with `PRAGMA query_only = 1`, so the one `@Transaction` read (`SleepDao.observeSessionsWithStages`) died with `SQLiteReadOnlyDatabaseException` (code 8). One connection serves reads and writes; the instrumentation test `EncryptedReadTransactionTest` is the proof, because `AndroidSQLiteDriver` in the JVM tests never shows it.
- `DataModule`: repository implementations, `SettingsRepository`, `SourcePriorityRepository`, and the complete engine/runner/state-store/aggregator providers owned by P5/P6. No engine provider is left implicit.
- `DomainModule`: one `@Provides` per use case (the domain has no Hilt dependency).
- `CoroutinesModule`: `@IoDispatcher`, `@DefaultDispatcher`, `@ApplicationScope` (with `SupervisorJob`).
- `TimeModule`: `Clock.systemUTC()` and a `() -> ZoneId` provider (`ZoneId.systemDefault()` evaluated per call).
- `WorkModule`: `WorkManager` instance and `LegacyWorkCanceller`.
- WorkManager with `HiltWorkerFactory`.

## Room data model

Primary key is the Health Connect id (`hc_id`). Daily totals are precomputed. See the definition, section "Room data model", for the table list; conventions are in `AGENTS.md`.

**Schema version 3** is current and **frozen** (P10-07, after P9-06 shipped SQLCipher): `1.json`, `2.json` and
`3.json` are committed and are never edited. `1.json` is the shipped baseline (P3-04); version 2 (P11-04)
appends the two hourly tables of ADR-024; version 3 (ADR-024, V-13) replaces the hourly primary key with
`bucket_start_epoch_ms` so a 25-hour day keeps all its buckets. From version 2 on, every entity change bumps the
version by exactly one and lands with its `Migration(n, n+1)`, its exported `<n+1>.json` and its
`Migration<n>To<n+1>Test`, which seeds representative rows, runs only that migration and asserts the rows and the
new schema survived (`Migration1To2Test`, `Migration2To3Test`). `MIGRATIONS` in `DatabaseModule` is the one list
`buildHealthDatabase` applies, and `DestructiveFallbackTest` fails if any production file mentions
`fallbackToDestructiveMigration`.

The migration gate runs on **every** build, with no flag (P10-07): `verifyProjectRules` sets
`migrationsEnabled = true` unconditionally, so `./gradlew check` and CI fail when the committed schemas are not
exactly `1..n` with no gap, when the highest schema differs from `HealthDatabase.version`, or when a version
above 1 has no `Migration(from, to)` or no `Migration<from>To<to>Test`.

## Lists and detail screens (phase 11)

ADR-025 decides where they live and ADR-024 what they read.

- **Module.** Each list and detail screen lives in its type's module (ADR-034): the steps screens in
  `:feature:steps`, and so on, one package per screen. The chrome they share (scaffold, states, card, charts,
  skeleton, the AI pill, the heart-rate chart card) lives in `:core:ui`, which depends on `:core:model`,
  `:core:domain` and `:core:designsystem`. A feature never imports `:core:data`, `:core:healthconnect` or another
  feature.
- **Composition.** The card modules keep their cards and gain one parameter, `onOpen: (() -> Unit)? = null`.
  `:app` owns `Routes` (every route string and its builder), `DetailRoutes.kt` (the `composable` entries with
  their `navArgument`s) and `AppDashboardRoute` (which passes each card's `onOpen`). A feature never knows a
  route.
- **Arguments.** Detail routes take a `String` argument read from `SavedStateHandle`: an ISO `yyyy-MM-dd` date
  (`LocalDate.parse`, an invalid value becomes `NoData`), a sleep session id, an exercise session id, a
  heart-rate date and a weight entry id. Ids are `Uri.encode`d in the builder and decoded by the framework.
- **One use case per screen**, in `:core:domain`, implemented in `:core:data` from the existing repository
  ports. A ViewModel is `@HiltViewModel`, obtained with `hiltViewModel()`, and exposes a `StateFlow` with
  `stateIn(WhileSubscribed(5_000))`; the screen collects with `collectAsStateWithLifecycle()`. A list uses
  `LazyColumn`.
- **Room only.** No screen, ViewModel or mapper calls Health Connect. The hourly values the steps detail and
  the calories list show come from `hourly_steps`/`hourly_calories`, written by the sync engine (see
  `SYNC_ENGINE.md`), never computed at render time and never summed from `steps_record`/`calories_record`.
- **Shared components.** `MetricsScreen` (header, progress, freshness, body), `MetricsCard`, `MetricsBarChart`,
  `MetricsLineChart`, `MetricsSkeletonCard`, `MetricsNoRecords`, `MetricsPermission`, `MetricsBanner` and
  `AiPill` (two labels; every screen gives it an action that opens the report, ADR-039; colours in `AiPillTones`). The dashboard keeps its own freshness line and banners; the metrics module copies the
  visual language, not the code.

## AI payloads (phase 19)

`:core:domain` package `...core.domain.ai`. `BuildAiPayloadUseCase(scope, budget)` reads Room once through the
repositories grouped in `AiDataSources` and returns an `AiPayload` (`:core:model`, package `ai`), which lists every
field a request may carry: a value with no field there cannot be sent (ADR-040). Windows are in `AiWindows`; a
`FULL` trend sends the last 90 days as daily rows and older days as weekly rows. It never syncs, imports history or
queries Health Connect. The contract is in `docs/tasks/P19.md` §3.

`GenerateAiReportUseCase` picks the writer (ADR-037) behind three ports: `AiProvider` (availability, generation,
download), `AiConsentRepository` and, inside the providers, `AiKeyProvider`. It tries the providers in the order
of `AiProviderId`, or only the picked one, and never calls a cloud provider without a consent of the current
`AI_CONSENT_VERSION`.

`AiConsentRepositoryImpl` (`:core:data`) keeps the consent in the `settings` DataStore, so wiping local data
revokes it. Settings asks for it with `AiConsentDialog` (`:core:ui`) through `AiSettingsViewModel`.

## Presentation

- Each screen subscribes to Room and `SyncStatus`; first value comes from disk.
- App-open sequence: NavHost mounts → ViewModel subscribes → Room emits cache → `ON_START` triggers sync if due (> 5 min) → `Running` → engine writes → Flows re-emit → `Idle`.
- Startup budget: first frame with cached data < 500 ms (Baseline Profile + Macrobenchmark).

### Formatting

`Formatters` (`:core:domain`, `format/`) is the only place a user-visible number, date or duration is
turned into text; no feature formats one itself (SC-43). It is split in two by concern: numbers and
durations on `Formatters` itself, calendar strings on `DateFormatters`, reached as `formatters.dates` so a
screen still injects one object. The split exists because one class holding both passed detekt's function
budget (`TooManyFunctions`, 20 in a class) and stopped being scannable; it is not a layering choice. It takes two collaborators: the `LocaleProvider`
and a `() -> ZoneId` device-zone provider, both built in `:app/di`. The zone is a function so travel and a
DST change are seen without rebuilding the object, and it is consulted **only** when a record carries no
offset of its own — a record with `offsetSeconds` is printed in that offset, which is what keeps a session
that crossed midnight in two time zones readable.

Date and number patterns are derived from the locale rather than hard-coded: the short date-time uses the
locale's SHORT order with a four-digit year plus `HH:mm` (never the localized time style, which would print
`AM/PM` in the US), and the long date uses the locale's FULL pattern with the year removed (so the Spanish
connector `de` and the US month-first order are CLDR's, not ours). Every list, detail and card goes through
this class, which is what makes `es-ES`, `en-GB` and `en-US` testable in one run.

## Adding a data type

Written from the steps vertical slice in P5-13. Every new type repeats this list in order, **one commit per type**, and nothing here may be skipped because a type "looks simpler".

1. **Model** — `:core:model/<Type>.kt`, immutable, epoch millis plus `Int?` offset exactly as the SDK returns them, and a `localDate` for the day the UI groups by. No Android types.
2. **Entity and DAO** — `:core:database/entity/<Type>Entity.kt` with `hc_id` as the primary key, `origin_package`, `last_modified_epoch_ms` and an indexed `local_date`; the DAO exposes upsert, version lookup, delete-by-id, dates-by-id and an interval query for reconciliation. Chunk every `IN (:ids)` at 500.
3. **Migration and its test** — bump the version, add the migration, export the schema and write its own migration test. A schema change without all four is not a change.
4. **`Hc` mapper** — `:core:healthconnect/mapping/<Type>Mapper.kt` turns SDK records into the entity; the SDK type never leaves that module.
5. **Syncer** — `:core:data/sync/<type>/<Type>Syncer.kt` implementing `TypeSyncer`: token before any read, fixed blocks newest first, its own expired-token resync (one per type, because the reconciliation differs), and the applier's `reconciliationWindow`/`seenIds` for what a resync may delete. It also implements `readWindow(window)`, the read the today and recent passes use (ADR-031): it applies each page with `nextToken = null` and `cursor = null`, stores a token only when the type has none, recomputes the days it dirtied, and never deletes or reconciles.
6. **Repository** — interface in `:core:domain`, implementation in `:core:data`, reading only Room, emitting flows that omit days without data instead of zero.
7. **Card use case** — `:core:domain/usecase/Observe<Type>CardUseCase.kt` on top of `typeCardFlow`, so the dashboard card and the engine share one state shape.
8. **Feature module** — `:feature:<type>` with the card composable, depending only on `:core:model`, `:core:domain` and `:core:designsystem`.
9. **Binding and slot** — the Hilt binding in `:app/di`, the engine runner registered in `:app`, and the card slotted into `:feature:dashboard`. Then the scenarios that belong to the type, one at a time, red before green.

Two invariants that the steps slice learned the hard way: the cursor is stored only after a successful drain, and a record spanning midnight dirties both days.

The list and detail screens of phase 11 are **not** a new data type: they read the existing tables through new
ports and use cases, and only steps and calories gain a table (the hourly ones). The "adding a data type" list
above is unchanged by them.

## ViewModels and Hilt

Every `@HiltViewModel` is obtained with `hiltViewModel()` (`androidx.hilt.lifecycle.viewmodel.compose`), never
with the plain Compose `viewModel()`. `viewModel()` has no Hilt factory and falls back to
`SavedStateViewModelFactory`, which requires a no-arg constructor; a Hilt ViewModel has none, so the
process dies with `Cannot create an instance of class …` during the first composition. Inside a
`NavHost` the `ViewModelStoreOwner` is the `NavBackStackEntry`, which has no Hilt factory unless the
call is `hiltViewModel()`. The regression test launches the real `MainActivity`: composing a route
directly can pass even with the defect.

## Failure handling policy

Three layers, each with one job:

1. **A syncer** classifies its own failures and records them in `sync_state`. It never decides whether
   the app can continue.
2. **`SyncEngine`** runs each type inside its own guard, so one failure does not abort the others, and
   reports the failed types. It rethrows `CancellationException` untouched.
3. **`SyncCoordinator`** completes or cancels the in-flight claim so joiners never hang, publishes
   `SyncStatus.Failed`, and raises `SyncRunFailure` — the single type callers must handle.

Nothing above the coordinator catches `Throwable`. The application scope carries a
`CoroutineExceptionHandler`, and the two launchers in `:app` use `guardedRun`/`guardedSuspend`, because
an exception escaping a `launch` on that scope reaches the thread's uncaught handler and kills the
process. The logs carry exception **class names** only.

## Start destination

`AppViewModel` resolves the start from `SettingsRepository.onboardingCompleted` and the permission
snapshot through `StartDestinationPolicy`; the screen holds one blank frame while it resolves. A
failure reading either input resolves to the onboarding, which can retry, rather than to a blank
screen. `HealthConnectClientProvider.availability()` answers "unavailable" instead of throwing when
the device publishes no Health Connect service.

## Navigation transitions

The transition policy lives in `:app/navigation`, not in a screen and not in a feature. `NavTransitions.kt`
maps the **unordered** route pair to one of the three patterns of `docs/DESIGN.md` §14.8 (`navPattern`,
pure and unit-tested in both directions), and `HmNavTransitions` turns a pattern into the four `NavHost`
transitions: shared axis, fade through and container cross-fade. The spatial springs come from
`MaterialTheme.motionScheme`; the two sequential fades come from `HmMotion` in `:core:designsystem`, since
a spring cannot wait. `HmApp` builds the transitions once and hands them to `NavHost`, so no
`composable` sets its own. Features never import the policy: a feature knows its own screen, never the
route that reached it.
