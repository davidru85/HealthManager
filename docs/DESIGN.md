# Design & Architecture

Health Manager follows **Clean Architecture** in a **single Gradle module** (`:app`). The layers are
expressed as packages under `app/src/main/java/com/ruizurraca/healthmanager/`, not as separate
modules. Boundaries are enforced by convention and by Detekt rather than by the build graph, so
agents must police the dependency direction manually.

## Dependency rule

```
┌─────────────────────────────────────────────┐
│ presentation/   (Compose, ViewModels, UI)    │ ──┐
└─────────────────────────────────────────────┘   │ depends on
┌─────────────────────────────────────────────┐   ▼
│ domain/   (models, use cases, interfaces)    │ ◀── pure Kotlin, no Android/framework
└─────────────────────────────────────────────┘   ▲
┌─────────────────────────────────────────────┐   │ implements
│ data/   (Room, Health Connect, Ktor, AICore) │ ──┘
└─────────────────────────────────────────────┘
```

- **`domain` is the center and depends on nothing else in the app.** It must not import
  `androidx.*` framework types, Room, Ktor, Health Connect, or AICore. The only allowed "infra" leak
  is `kotlinx.coroutines.flow.Flow` and `kotlinx.serialization` annotations (used on DTOs).
- **`data` implements `domain` interfaces** and depends on `domain` + frameworks.
- **`presentation` depends on `domain`** (and a small amount of `data` for things like
  `HealthConnectDataSource` permission checks — see the note below).
- **Nothing depends on `presentation`.**

### Known, intentional boundary nuance

ViewModels inject the **use cases** (`domain/usecase`) for business logic, but a couple also inject
[`HealthConnectDataSource`](../app/src/main/java/com/ruizurraca/healthmanager/data/health/HealthConnectDataSource.kt)
directly to check SDK availability and permission grants (e.g.
[DashboardViewModel](../app/src/main/java/com/ruizurraca/healthmanager/presentation/viewmodel/DashboardViewModel.kt)).
This is a deliberate pragmatic shortcut for the permission/SDK-status gate, which is a
platform concern with no domain abstraction. Do not expand this pattern to general data access —
route data through use cases.

## Package layout

All code lives under `app/src/main/java/com/ruizurraca/healthmanager/`:

```
HealthManagerApplication.kt   # @HiltAndroidApp; WorkManager Configuration.Provider; schedules sync on startup
MainActivity.kt               # edge-to-edge; permission gate; Compose NavHost

data/
  ai/         # On-device + remote AI providers, routing orchestrator, prompt building, configs
  database/   # Room: AppDatabase, entities, DAOs, Converters (JSON), Mappers (entity↔domain)
  health/     # HealthConnectDataSource — wraps HealthConnectClient (availability + permissions)
  repository/ # HealthRepositoryImpl, SyncMetadataRepositoryImpl
  sync/       # SyncWorker (HiltWorker) + SyncScheduler (WorkManager scheduling)

domain/
  analytics/  # pure-Kotlin per-category analytics (Steps/Sleep/HeartRate/Weight)
  model/      # HealthRecord (sealed), AiModels (request/response DTOs), SyncMetadata, SyncChangesResult
  repository/ # interfaces: HealthRepository, SyncMetadataRepository, AiAnalysisProvider, Local/RemoteAiProvider
  usecase/    # GetHealthDataUseCase, SyncHealthDataUseCase, RequestAiAnalysisUseCase

presentation/
  navigation/ # Screen (sealed route definitions)
  ui/         # Compose screens + ui/components/ (charts)
  viewmodel/  # one @HiltViewModel per screen, each exposing a StateFlow<UiState>

di/           # AppModule, DatabaseModule, HealthModule, NetworkModule (Hilt)
ui/theme/     # Material3 Color / Theme / Type
```

## Data flow at runtime

1. **App start** — [HealthManagerApplication](../app/src/main/java/com/ruizurraca/healthmanager/HealthManagerApplication.kt)
   (`@HiltAndroidApp`) provides the WorkManager `Configuration` (Hilt worker factory) and schedules
   the periodic sync via [SyncScheduler](../app/src/main/java/com/ruizurraca/healthmanager/data/sync/SyncScheduler.kt).
2. **Permission gate** — [MainActivity](../app/src/main/java/com/ruizurraca/healthmanager/MainActivity.kt)
   checks SDK status + permissions and routes to the permission screen or the dashboard NavHost.
3. **Sync** — [SyncWorker](../app/src/main/java/com/ruizurraca/healthmanager/data/sync/SyncWorker.kt)
   runs [SyncHealthDataUseCase](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/SyncHealthDataUseCase.kt)
   per category, which calls [HealthRepositoryImpl](../app/src/main/java/com/ruizurraca/healthmanager/data/repository/HealthRepositoryImpl.kt)
   to read Health Connect and write Room. See [health-connect-sync.md](health-connect-sync.md).
4. **Display** — ViewModels collect Room-backed `Flow`s via
   [GetHealthDataUseCase](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/GetHealthDataUseCase.kt)
   and project them into `StateFlow<UiState>`. See [presentation.md](presentation.md).
5. **Analyze** — a FAB triggers
   [RequestAiAnalysisUseCase](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/RequestAiAnalysisUseCase.kt),
   which compiles a serializable payload and hands it to the routed AI provider. See
   [ai-analysis.md](ai-analysis.md).

## Where to put new code (decision guide)

- A new **business rule / calculation / orchestration** → `domain/usecase` or `domain/analytics`
  (pure Kotlin, unit-tested first).
- A new **data source / framework integration / interface implementation** → `data/…`, binding it in
  the matching `di/*Module.kt`.
- A new **screen / UI state / navigation route** → `presentation/…` + a route in
  [Screen.kt](../app/src/main/java/com/ruizurraca/healthmanager/presentation/navigation/Screen.kt).
- A new **interface/contract or domain type** → `domain/repository` or `domain/model`.
- **Never** create a new Gradle module — this is a single-module project by design.
