# Testing & TDD

The project follows **Test-Driven Development**: write the test first, then the implementation, for
new domain logic, data mappers/providers, and ViewModel state. Run tests + static analysis before
considering any change complete.

## Commands

```bash
./gradlew test                  # JVM unit tests (app/src/test) — fast, no device
./gradlew connectedAndroidTest  # instrumented tests (app/src/androidTest) — needs device/emulator
./gradlew detekt ktlintCheck    # static analysis (always run before done)
./gradlew build                 # full build incl. lint/compile of test sources
```

## Test layout

Unit tests in [app/src/test/java/com/ruizurraca/healthmanager/](../app/src/test/java/com/ruizurraca/healthmanager/):

| Area | Tests |
|------|-------|
| `domain/usecase` | `GetHealthDataUseCaseTest`, `SyncHealthDataUseCaseTest`, `RequestAiAnalysisUseCaseTest` |
| `domain/analytics` | `StepsAnalyticsTest`, `SleepAnalyticsTest`, `HeartRateAnalyticsTest`, `WeightAnalyticsTest` |
| `presentation/viewmodel` | `DashboardViewModelTest`, `DashboardViewModelStateTest`, `DetailViewModelTest`, `ActivityDetailViewModelTest`, `AiAnalysisViewModelTest` |
| `data/database` | `ConvertersTest`, `MappersTest` |
| `data/repository` | `SyncMetadataRepositoryImplTest` |
| `data/ai` | `RoutingAiAnalysisProviderTest`, `GeminiRemoteAiAnalysisProviderTest`, `OpenRouterRemoteAiAnalysisProviderTest`, `HealthAnalysisPromptBuilderTest`, `AiPromptsTest`, `AiProviderConfigTest` |

Instrumented tests in [app/src/androidTest/](../app/src/androidTest/java/com/ruizurraca/healthmanager/):
`AppDatabaseTest` (real Room DAO behavior on device), plus the scaffold `ExampleInstrumentedTest`.

## Tooling & conventions

- **JUnit4** is the test runner. **MockK** (`io.mockk`) mocks repositories, the
  `HealthConnectClient`, and AI provider interfaces. `mockk-android` is used in `androidTest`.
- **Coroutines**: `kotlinx-coroutines-test` for `runTest` and test dispatchers. ViewModel tests should
  control the dispatcher and advance time rather than sleeping. (`stateIn` with
  `WhileSubscribed(5000)` means a `StateFlow` only emits while collected — collect it in the test.)
- **Ktor remote providers**: test with `ktor-client-mock` (`MockEngine`) — feed canned HTTP responses
  to assert request shaping and response/error mapping. No real network calls in tests.
- **Room**: DAO/upsert/delete/Flow-emission behavior is verified with an **in-memory** database in
  `AppDatabaseTest` (instrumented). Converters and entity↔domain mappers are covered as plain JVM unit
  tests (`ConvertersTest`, `MappersTest`).
- **Use cases are pure + constructor-injected**, so they test cleanly with MockK fakes and no Android
  framework — favor adding logic there over in ViewModels/providers.

## What to test for common changes

- New **analytic** → a `domain/analytics` unit test with representative + empty + boundary inputs.
- New **use-case branch** → a test per branch (e.g. initial vs incremental vs recovery sync paths in
  `SyncHealthDataUseCaseTest`).
- New **category** → extend mapper/converter tests, sync grouping tests, and the payload-builder test.
- New **AI provider** → a `MockEngine`-based provider test + a `RoutingAiAnalysisProvider` test showing
  it participates in the fallback order.
- New **ViewModel state** → assert the projected `UiState` for loading / success / empty / error.

## Gotchas

- `DashboardViewModel` injects `HealthConnectDataSource` and calls `getClient()` in `init` — mock it so
  the ViewModel constructs without a real Health Connect client.
- Time-dependent code uses `Instant.now()` / `LocalDate.now()` directly (no injected clock). Tests must
  use ranges/relative assertions rather than exact instants, or accept minor flakiness — if you add
  time-sensitive logic, consider passing a clock to keep it deterministic.
