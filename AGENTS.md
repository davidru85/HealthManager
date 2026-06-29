# AGENTS.md

Guidance for AI coding agents working in the **Health Manager** repository. Keep this
file in sync when architecture, tooling, or conventions change.

## What this project is

Health Manager is a native **Android** app (Kotlin + Jetpack Compose) that:

1. Syncs health & fitness data from **Health Connect** into a local **Room** cache.
2. Displays every category (steps, weight, sleep, heart rate, calories, exercise) in
   dedicated, charted screens.
3. Generates **AI analysis reports** (Markdown) over the cached data using a
   provider-agnostic, fallback-routed AI layer (on-device Gemini Nano → remote Gemini →
   ChatGPT → OpenRouter). Prompts are i18n-aware: the report is produced in the device language.

The app follows **Clean Architecture** (presentation → domain ← data) with **Hilt** DI.

## Detailed documentation (`docs/`)

This file is the quick briefing. For deeper, per-subsystem guidance (with source links, rationale,
and rules), see the [`docs/`](docs/) suite — start at [docs/index.md](docs/index.md):

- [docs/DESIGN.md](docs/DESIGN.md) — design & architecture: layering, dependency rules, where code goes.
- [docs/domain-model.md](docs/domain-model.md) — `HealthRecord`, AI DTOs, `SyncMetadata`, use cases, analytics.
- [docs/health-connect-sync.md](docs/health-connect-sync.md) — sync state machine, change tokens, WorkManager.
- [docs/persistence.md](docs/persistence.md) — Room schema, DAOs, converters, **migration gotchas**.
- [docs/ai-analysis.md](docs/ai-analysis.md) — AI routing, providers, prompts, payload, API-key rules.
- [docs/presentation.md](docs/presentation.md) — Compose screens, navigation routes, ViewModel pattern.
- [docs/dependency-injection.md](docs/dependency-injection.md) — Hilt modules, qualifiers, WorkManager DI.
- [docs/testing.md](docs/testing.md) — TDD strategy, test layout, MockK / Ktor mock / Room testing.
- [docs/build-and-tooling.md](docs/build-and-tooling.md) — Gradle, version catalog, Detekt/ktlint, secrets.
- [docs/recipes.md](docs/recipes.md) — step-by-step: add a category, AI provider, screen, or metric.

Keep these in sync with the code; if a doc and the code disagree, trust the code and fix the doc.

## Tech stack & key versions

Source of truth is [gradle/libs.versions.toml](gradle/libs.versions.toml) — read it before
assuming a version. At time of writing:

- Kotlin 2.2.10, AGP 9.2.1, Java 11, KSP. Gradle via the wrapper (`./gradlew`).
- `minSdk 33`, `targetSdk 37`, `compileSdk 37`. **Single module: `:app`.**
- Namespace / appId: `com.ruizurraca.healthmanager` (debug appId: `…​.debug`).
- Jetpack Compose (BOM), Material3, Navigation-Compose.
- Hilt (incl. hilt-work & hilt-navigation-compose), Room (KSP), WorkManager.
- Health Connect client (`androidx.health.connect`).
- Ktor client (OkHttp engine) + kotlinx.serialization for remote AI HTTP calls.
- Google AICore (`com.google.ai.edge.aicore`) for on-device Gemini Nano.
- Tests: JUnit4, MockK, kotlinx-coroutines-test, Room-testing, Compose UI test, Espresso.
- Quality: Detekt ([config/detekt/detekt.yml](config/detekt/detekt.yml)) + ktlint.

## Common commands

```bash
./gradlew assembleDebug            # build debug APK
./gradlew build                    # full build
./gradlew test                     # JVM unit tests (test/)
./gradlew connectedAndroidTest     # instrumented tests (androidTest/) — needs device/emulator
./gradlew detekt ktlintCheck       # static analysis — run before considering work done
./gradlew installDebug             # install debug build on a connected device
```

There is also an `android` CLI skill available for SDK/emulator/deploy orchestration.

## Source layout

All code lives under `app/src/main/java/com/ruizurraca/healthmanager/`:

```
HealthManagerApplication.kt   # @HiltAndroidApp; WorkManager Configuration.Provider; schedules sync
MainActivity.kt               # edge-to-edge; permission gate; Compose NavHost
data/
  ai/        # AiCoreAnalysisProvider (on-device), Gemini/ChatGPT/OpenRouter remote providers,
             # RoutingAiAnalysisProvider (fallback orchestrator), AiPrompts, HealthAnalysisPromptBuilder
  database/  # AppDatabase (Room), entities, DAOs, Converters (JSON TypeConverters), Mappers
  health/    # HealthConnectDataSource — wraps HealthConnectClient, availability & permissions
  repository/# HealthRepositoryImpl, SyncMetadataRepositoryImpl
  sync/      # SyncWorker (HiltWorker) + SyncScheduler
domain/
  analytics/ # pure-Kotlin analytics per category (Steps/Sleep/HeartRate/Weight)
  model/     # HealthRecord (sealed), AiModels (request/response DTOs), SyncMetadata
  repository/# repository + AI provider interfaces
  usecase/   # GetHealthDataUseCase, SyncHealthDataUseCase, RequestAiAnalysisUseCase
presentation/
  navigation/# Screen (sealed routes)
  ui/        # Compose screens + components/ (charts)
  viewmodel/ # one ViewModel per screen
di/          # AppModule, DatabaseModule, HealthModule, NetworkModule
ui/theme/    # Material3 Color/Theme/Type
```

## How the major pieces fit

- **Health Connect sync** ([data/health/HealthConnectDataSource.kt](app/src/main/java/com/ruizurraca/healthmanager/data/health/HealthConnectDataSource.kt),
  `HealthRepositoryImpl`): checks SDK availability and permissions, does an initial history
  import (2 years if `READ_HEALTH_DATA_HISTORY` granted, else 30 days), then incremental
  syncs via Health Connect change tokens with time-based recovery if a token expires.
  Background scheduling runs through `SyncScheduler` → `SyncWorker`. Required permissions
  are listed in [README.md](README.md) and declared in the manifest.
- **AI analysis**: `RequestAiAnalysisUseCase` builds an `AiAnalysisRequest` (with the device
  `language`), `HealthAnalysisPromptBuilder` + `AiPrompts` turn it into a localized prompt,
  and `RoutingAiAnalysisProvider` tries on-device first (or per `AiChoice`), then the ordered
  remote provider list, emitting routing events for the UI. Output is GitHub-flavored Markdown
  rendered natively in Compose.
- **Persistence**: Room stores flat per-type tables; high-frequency streams (heart-rate
  samples, sleep stages) are serialized to JSON string columns via `Converters`.

## Conventions & gotchas

- **AI API keys** are read from `local.properties` (or env vars `GEMINI_API_KEY`,
  `CHATGPT_API_KEY`, or `OPENROUTER_API_KEY`) and exposed as `BuildConfig` fields. Never hardcode or commit keys;
  providers no-op when their key is unconfigured. Do not log key values.
- **Single module** — there is no multi-module split; put new code in the matching
  `data/domain/presentation/di` package, not a new Gradle module.
- **DI**: register new bindings in the appropriate `di/*Module.kt`. New AI vendors implement
  `RemoteAiProvider` and are added to the ordered list in `AppModule`; routing then picks
  them up without touching call sites.
- **Room**: `exportSchema = false` and there are no migrations yet — bumping the schema means
  adding a migration (or it will crash on upgrade). Don't change entities casually.
- **Sealed `HealthRecord`**: prefer exhaustive `when` over `else` so new categories surface as
  compile errors.
- **Localization**: UI strings are minimal in `strings.xml`; AI report localization is handled
  by passing the device language into the prompt, not via per-locale resource files.
- Always run `./gradlew detekt ktlintCheck` (and relevant tests) before declaring a change
  complete; match the surrounding code's style.

## Launcher icons

Adaptive icons live in [app/src/main/res/](app/src/main/res/):

- `mipmap-anydpi/ic_launcher.xml` + `ic_launcher_round.xml` reference shared drawables:
  `drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml`, and the themed
  (Android 13+) `ic_launcher_monochrome.xml`.
- The design is a white heart + ECG pulse line + "insight" sparkles on a teal→indigo
  gradient, all kept inside the adaptive safe zone.
- **Debug build type** overrides only the background via
  [app/src/debug/res/drawable/ic_launcher_background.xml](app/src/debug/res/drawable/ic_launcher_background.xml)
  (warm amber→orange gradient) so the debug app is instantly distinguishable on the launcher
  while sharing the same icon identity. The debug build also uses a `.debug` appId suffix and
  a distinct label, so both can be installed side by side.
- Vector drawables can't render text and adaptive masks crop the corners, so build-type
  differentiation is done by background color rather than a "DEBUG" banner.
- The legacy raster `mipmap-*/ic_launcher*.webp` files are unused at `minSdk 33` (the adaptive
  XML always wins) and are left in place only as a fallback.
```
