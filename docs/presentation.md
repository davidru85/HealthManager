# Presentation Layer (Compose UI)

Jetpack Compose + Material3, one `@HiltViewModel` per screen, navigation via Navigation-Compose. Code
in [presentation/](../app/src/main/java/com/ruizurraca/healthmanager/presentation/) and the entry
points [MainActivity.kt](../app/src/main/java/com/ruizurraca/healthmanager/MainActivity.kt) /
[HealthManagerApplication.kt](../app/src/main/java/com/ruizurraca/healthmanager/HealthManagerApplication.kt).

## App entry & permission gate

- `HealthManagerApplication` (`@HiltAndroidApp`) implements `Configuration.Provider` so WorkManager
  uses the Hilt worker factory, and it schedules the periodic sync on startup.
- `MainActivity` is edge-to-edge, checks Health Connect SDK status + permissions, and hosts the
  Compose `NavHost`. The flow starts at the permission screen and proceeds to the dashboard once core
  permissions are granted.

## Navigation

Routes are centralized in
[navigation/Screen.kt](../app/src/main/java/com/ruizurraca/healthmanager/presentation/navigation/Screen.kt)
as a sealed hierarchy. Always add new destinations here and use the `createRoute(...)` helpers rather
than building route strings inline.

| Screen | Route | Args |
|--------|-------|------|
| `Permissions` | `permissions` | — |
| `Dashboard` | `dashboard` | — |
| `Detail` | `detail/{category}` | category key |
| `StepDay` | `step_day/{epochDay}` | epoch day (Long) |
| `SleepDay` | `sleep_day/{sessionId}` | session id |
| `HeartRateDay` | `heart_rate_day/{epochDay}` | epoch day (Long) |
| `ActivityDetail` | `activity_detail/{activityId}` | activity id |
| `Analysis` | `analysis?category={category}&activityId={activityId}` | optional category / activityId |

The `Analysis` route's optional query params drive AI scope: no params = dashboard analysis,
`category` = category analysis, `activityId` = single-activity analysis (mirrors
`RequestAiAnalysisUseCase`).

## Screens & components

Screens in [presentation/ui/](../app/src/main/java/com/ruizurraca/healthmanager/presentation/ui/):
`DashboardScreen`, `DetailScreen`, `StepDayScreen`, `SleepDayScreen`, `HeartRateDayScreen`,
`ActivityDetailScreen`, `PermissionsScreen`, `AiAnalysisScreen`.

Reusable charts in [presentation/ui/components/](../app/src/main/java/com/ruizurraca/healthmanager/presentation/ui/components/):
`StepsHourlyChart`, `HeartRateHourlyChart`, `SleepDurationBarChart`, `SleepPhaseChart`,
`WeightEvolutionChart`. Charts are custom Compose `Canvas` drawing (no third-party chart lib); they
take already-aggregated data produced by
[domain/analytics](../app/src/main/java/com/ruizurraca/healthmanager/domain/analytics/).

`AiAnalysisScreen` renders the Markdown report and reflects routing status from the AI layer's
`AiRoutingEvent` stream (which engine is attempting/succeeded/failed).

## ViewModel pattern

One ViewModel per screen in
[presentation/viewmodel/](../app/src/main/java/com/ruizurraca/healthmanager/presentation/viewmodel/),
each `@HiltViewModel` with constructor-injected use cases. The established conventions
(see [DashboardViewModel](../app/src/main/java/com/ruizurraca/healthmanager/presentation/viewmodel/DashboardViewModel.kt)):

- Expose a **single immutable `data class XxxUiState`** with sensible defaults.
- Derive it from Room-backed `Flow`s via `combine(...).stateIn(viewModelScope,
  SharingStarted.WhileSubscribed(5000), initialValue)`.
- Keep transient UI signals (e.g. `isSyncing`, `hasPermissions`) in private `MutableStateFlow`s
  exposed as read-only `StateFlow`.
- User actions are plain functions that `viewModelScope.launch { … }` into use cases.

> **Note on `combine` with 7 flows**: `DashboardViewModel` uses the vararg `combine` overload with an
> unchecked cast on the flow array. If you reorder/add flows there, fix the indexed casts too — the
> compiler won't catch a mismatch.

`navArgs` (e.g. `epochDay`, `sessionId`, `category`) are read via `SavedStateHandle` in the relevant
day/detail ViewModels.

## UI states to cover

Per the spec, screens should express: loading, success, **empty data**, recoverable error
(permissions denied / SDK update required → recovery action), and unrecoverable error. The dashboard
always renders cached Room data immediately and refreshes reactively as sync writes land — never block
rendering on a Health Connect call.

## Testing

ViewModels are unit-tested with coroutine test dispatchers under
[test/presentation/viewmodel](../app/src/test/java/com/ruizurraca/healthmanager/presentation/viewmodel/)
(state tests + behavior tests). See [testing.md](testing.md).
