# Architecture

Condensed from `HealthManager_definition.md`; the definition prevails if they diverge.

Clean Architecture across Gradle modules. Dependencies point inward: features (MVVM) and the data layer depend on the domain; the domain is pure Kotlin so TDD runs on the JVM.

Runtime data flow: Health Connect → SyncEngine → Room → Flow → ViewModel → Compose. Never Health Connect → screen.

## Modules

| Module | Type | Contents | Depends on |
| --- | --- | --- | --- |
| `:app` | Android app | Hilt `Application`, `MainActivity`, `NavHost`, WorkManager config, manifest (permissions, rationale activity) | All |
| `:build-logic` | Included build | Convention plugins: android-library, compose, hilt, jvm-library, room, testing | none |
| `:core:model` | Kotlin JVM | Domain models, `HealthDataType`, `SyncStatus` | none |
| `:core:domain` | Kotlin JVM | Repository interfaces, use cases, rules (day assignment, freshness) | `:core:model` |
| `:core:database` | Android lib | Room entities, DAOs, converters, migrations, exported schemas | `:core:model` |
| `:core:healthconnect` | Android lib | `HealthConnectDataSource`, availability, permissions, `Record` → DTO mapping | `:core:model` |
| `:core:data` | Android lib | Repositories, `SyncEngine`, per-type syncers, `SyncCoordinator`, workers | `:core:domain`, `:core:database`, `:core:healthconnect` |
| `:core:designsystem` | Android lib | Material 3 theme, components, charts | none |
| `:core:testing` | Kotlin JVM | Fakes, `MainDispatcherRule`, `FakeClock`, builders | `:core:domain` |
| `:feature:onboarding`, `:feature:dashboard`, `:feature:settings`, `:feature:metrics` | Android libs | Screens + ViewModels. `:feature:dashboard` is the layout with slots; `:feature:metrics` is post-MVP detail | `:core:model`, `:core:domain`, `:core:designsystem` |
| `:feature:steps`, `:feature:heartrate`, `:feature:sleep`, `:feature:weight`, `:feature:calories`, `:feature:exercise` | Android libs | One per data type (ADR-020): the type's dashboard card (composable + ViewModel) | `:core:model`, `:core:domain`, `:core:designsystem` |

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

interface SyncRepository {
    val status: StateFlow<SyncStatus>
    fun observeTypeStates(): Flow<Map<HealthDataType, TypeSyncState>>
    suspend fun sync(trigger: SyncTrigger): SyncReport
}

interface HealthConnectDataSource {
    suspend fun availability(): HcAvailability
    suspend fun grantedPermissions(): Set<String>
    suspend fun isBackgroundReadAvailable(): Boolean
    suspend fun changesToken(type: HealthDataType): String
    suspend fun changes(token: String): HcChangesPage
    suspend fun read(type: HealthDataType, window: TimeWindow, pageToken: String?): HcRecordsPage
    suspend fun aggregateDaily(type: HealthDataType, days: ClosedRange<LocalDate>, zone: ZoneId): List<HcDailyAggregate>
}
```

## Hilt modules

- `HealthConnectModule`: lazy `HealthConnectClientProvider`; client created only when `getSdkStatus == SDK_AVAILABLE`, otherwise the data source answers `Unavailable`.
- `DatabaseModule`: Room singleton + DAOs + `SQLiteDriver`.
- `CoroutinesModule`: `@IoDispatcher`, `@DefaultDispatcher`, `@ApplicationScope` (with `SupervisorJob`).
- `TimeModule`: `Clock`, `ZoneId`.
- WorkManager with `HiltWorkerFactory`.

## Room data model

Primary key is the Health Connect id (`hc_id`). Daily totals are precomputed. See the definition, section "Room data model", for the table list; conventions are in `AGENTS.md`.

## Presentation

- Each screen subscribes to Room and `SyncStatus`; first value comes from disk.
- App-open sequence: NavHost mounts → ViewModel subscribes → Room emits cache → `ON_START` triggers sync if due (> 5 min) → `Running` → engine writes → Flows re-emit → `Idle`.
- Startup budget: first frame with cached data < 500 ms (Baseline Profile + Macrobenchmark).

## Adding a data type

To be written in backlog item P5-13, from the steps vertical slice. Until then, use the steps slice as the template and follow the rules in `AGENTS.md` ("Where new code goes"). Each new data type also adds its own `:feature:<type>` module (ADR-020) and one slot filled by `:app`.
