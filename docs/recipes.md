# Recipes — common extensions

Step-by-step guides for the changes agents are most often asked to make. Each lists the files to
touch in order and the tests to add. Read the linked subsystem doc before starting.

---

## 1. Add a new health category

The category key is a lowercase string used everywhere (`"steps"`, `"weight"`, …). Adding one touches
every layer because `HealthRecord` is sealed (by design — the compiler will point you at the gaps).

1. **Domain model** — add a `data class` subtype to
   [HealthRecord](../app/src/main/java/com/ruizurraca/healthmanager/domain/model/HealthRecord.kt) with
   the three common fields (`id`, `lastModifiedTime`, `packageName`) + category fields. If it carries
   a high-frequency sample list, make the child `@Serializable` and use `InstantSerializer` for
   `Instant`s.
2. **Persistence** — add an `@Entity` in
   [HealthEntities.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/HealthEntities.kt),
   a DAO in [HealthDaos.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/HealthDaos.kt),
   `toEntity()`/`toDomain()` in [Mappers.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/Mappers.kt),
   any new `TypeConverter` in [Converters.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/Converters.kt),
   register the entity + DAO in [AppDatabase](../app/src/main/java/com/ruizurraca/healthmanager/data/database/AppDatabase.kt),
   **bump the DB version** (mind the destructive-migration warning in [persistence.md](persistence.md)),
   and add a DAO provider in [DatabaseModule](../app/src/main/java/com/ruizurraca/healthmanager/di/DatabaseModule.kt).
3. **Repository** — add `getXxxRecordsFlow`, `getXxxRecords`, `fetchXxxFromHealthConnect`, `insertXxx`
   to [HealthRepository](../app/src/main/java/com/ruizurraca/healthmanager/domain/repository/HealthRepository.kt)
   and [HealthRepositoryImpl](../app/src/main/java/com/ruizurraca/healthmanager/data/repository/HealthRepositoryImpl.kt).
   Update `getRecordTypesForCategory`, `mapHealthConnectRecordToDomain`, and `deleteRecords` for the
   new HC record type(s).
4. **Sync** — add the category to the `when` in
   [SyncHealthDataUseCase.fetchAndPersistRecords](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/SyncHealthDataUseCase.kt)
   and the grouping in `persistUpsertedRecords`, and to the `categories` list in
   [SyncWorker](../app/src/main/java/com/ruizurraca/healthmanager/data/sync/SyncWorker.kt) /
   `DashboardViewModel.syncAllData`.
5. **Permissions** — add the HC read permission to `requiredPermissions` in
   [HealthConnectDataSource](../app/src/main/java/com/ruizurraca/healthmanager/data/health/HealthConnectDataSource.kt)
   and to the manifest + [README.md](../README.md).
6. **AI payload** (optional) — add an `Ai…Record` + `AiMetrics` field in
   [AiModels](../app/src/main/java/com/ruizurraca/healthmanager/domain/model/AiModels.kt) and aggregate
   it in [RequestAiAnalysisUseCase.buildMetrics](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/RequestAiAnalysisUseCase.kt).
7. **UI** — add a dashboard tile + detail screen + route in
   [Screen.kt](../app/src/main/java/com/ruizurraca/healthmanager/presentation/navigation/Screen.kt),
   and a ViewModel; add a chart in `presentation/ui/components/` + an analytic in
   [domain/analytics](../app/src/main/java/com/ruizurraca/healthmanager/domain/analytics/) if charted.
8. **Tests** — mapper/converter, sync branch, payload, analytic, ViewModel state. See [testing.md](testing.md).

---

## 2. Add a remote AI provider

Routing is DI-driven; the router and call sites do not change. See [ai-analysis.md](ai-analysis.md).

1. Implement `RemoteAiProvider`
   ([domain/repository](../app/src/main/java/com/ruizurraca/healthmanager/domain/repository/RemoteAiProvider.kt))
   in a new class under [data/ai/](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/). Inject
   the shared Ktor `HttpClient`, `Json`, and `HealthAnalysisPromptBuilder`; build the prompt via the
   builder so output matches the other providers.
2. Add a qualifier in
   [AiProviderQualifiers](../app/src/main/java/com/ruizurraca/healthmanager/data/ai/AiProviderQualifiers.kt)
   and a qualified `AiProviderConfig` `@Provides` in
   [NetworkModule](../app/src/main/java/com/ruizurraca/healthmanager/di/NetworkModule.kt) (endpoint,
   model, key from a new `BuildConfig` field if it needs one).
3. If it needs a key, add it to [app/build.gradle.kts](../app/build.gradle.kts) (`secret(...)` +
   `buildConfigField`). Provider should no-op when `config.isConfigured` is false.
4. **Append** it to the list in
   [AppModule.provideRemoteAiProviders](../app/src/main/java/com/ruizurraca/healthmanager/di/AppModule.kt)
   at the desired fallback priority.
5. **Tests** — a `MockEngine`-based provider test + a routing test confirming fallback order.

To swap the **on-device** provider, implement `LocalAiProvider` and rebind it in `AppModule`.

---

## 3. Add a new screen

1. Add a destination + `createRoute(...)` to
   [Screen.kt](../app/src/main/java/com/ruizurraca/healthmanager/presentation/navigation/Screen.kt).
2. Add a `@HiltViewModel` exposing one `StateFlow<XxxUiState>` (read nav args via `SavedStateHandle`).
   Follow the `combine(...).stateIn(...)` pattern in [presentation.md](presentation.md).
3. Add the `@Composable` screen in `presentation/ui/`, register it in the `NavHost` in
   [MainActivity](../app/src/main/java/com/ruizurraca/healthmanager/MainActivity.kt).
4. Cover loading/success/empty/error states; render cached data immediately.
5. Add a ViewModel state test.

---

## 4. Add a dashboard/category metric

1. Add a field to the relevant `XxxUiState` and compute it in the ViewModel's `combine` block.
2. If it's a derived aggregation, put the pure calc in
   [domain/analytics](../app/src/main/java/com/ruizurraca/healthmanager/domain/analytics/) and unit-test
   it, rather than inlining complex logic in the ViewModel.
3. Surface it in the Compose screen.

---

## 5. Change sync cadence or constraints

Edit [SyncScheduler](../app/src/main/java/com/ruizurraca/healthmanager/data/sync/SyncScheduler.kt)
(interval, `Constraints`, work policy). Keep `enqueueUniquePeriodicWork` with a stable unique name so
you don't stack duplicate periodic jobs. See [health-connect-sync.md](health-connect-sync.md).

---

## Always-finish checklist

- `./gradlew detekt ktlintCheck` clean.
- Relevant `./gradlew test` (and `connectedAndroidTest` if Room/DAO changed) green.
- Updated the matching `docs/*.md` and [AGENTS.md](../AGENTS.md) if conventions/architecture changed.
