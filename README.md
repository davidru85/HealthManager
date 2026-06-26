# Health Manager

An Android application built with Kotlin, Jetpack Compose, and clean architecture that integrates with **Health Connect** to cache, display, and analyze health and fitness metrics.

---

## Phased Approach

The project is structured in two progressive phases:
1. **Phase 1 — Core Health Integration:** Integrates with Health Connect to request permissions, read health data across 6 categories, and persist the records locally in a Room database with progressive sync synchronization using WorkManager.
2. **Phase 2 — AI-Powered Insights:** Adds a provider-agnostic AI analysis contract (`AiAnalysisProvider`) and routes requests through a fallback chain: on-device Gemini Nano (via Google AICore) → remote Gemini (via Ktor/OkHttp) → OpenRouter fallback. It also displays visual detail charts for health metrics and renders markdown analysis reports.

---

## Main Features

### Phase 1: Health Connect Caching
* **Six Health Categories:** Weight, Steps, Sleep, Heart Rate, Calories (Basal and Active), and Exercise Activities.
* **Hybrid Room Schema:** Uses type-specific flat tables for quick queries, and serializes high-frequency data streams (like heart rate sample lists) into JSON string columns using KotlinX Serialization TypeConverters.
* **Progressive Sync Strategies:**
  * *Scenario 1 (Initial Sync):* Imports history (2 years if history permission is granted, otherwise 30 days default) in resumable windows, storing baseline changes tokens.
  * *Scenario 2 (Incremental Sync):* Queries the Health Connect changes API using saved tokens to apply changes (upserts and deletions) incrementally without re-querying dates.
  * *Token Recovery:* Time-based recovery flow if changes tokens expire.
* **SDK Availability Handling:** Detects SDK availability and prompts users to update or install Health Connect from the Google Play Store if needed.

### Phase 2: AI Health Analysis & Visualization
* **Structured Payload Compilation:** Gathers and serializes local Room data (dashboard = last 90 days, category = all history) into a structured JSON request schema.
* **Markdown Renderer:** Renders detailed Markdown reports natively in Jetpack Compose, supporting headings, dividers, and bullet points.
* **Visual Charts:** Renders custom Compose canvas charts for steps hourly, heart rate hourly, sleep duration bar, sleep phase, and weight evolution trends.
* **Fallback AI Routing:** Seamless fallback chain beginning with on-device Gemini Nano, falling back to remote Gemini (gemini-2.5-flash), falling back to ChatGPT (gpt-4o-mini), and falling back finally to OpenRouter (google/gemma-4-31b-it:free) when API keys are configured in `local.properties`.

---

## Clean Architecture Summary

The codebase enforces a strict separation of concerns:
```
┌─────────────────────────────────────────────────────────┐
│                    Presentation Layer                   │
│        (Compose Screens, ViewModels, UI State)          │
└────────────────────────────┬────────────────────────────┘
                             │ Uses
┌────────────────────────────▼────────────────────────────┐
│                       Domain Layer                      │
│        (Sealed Models, Use Cases, Interfaces)           │
└────────────────────────────▲────────────────────────────┘
                             │ Implements
┌────────────────────────────┴────────────────────────────┐
│                       Data Layer                        │
│   (Room DB, Health Connect Client, WorkManager Workers) │
└─────────────────────────────────────────────────────────┘
```

* **Domain Layer:** Pure Kotlin modules containing sealed data models (`HealthRecord`), sync metadata (`SyncMetadata`), repository interfaces (`HealthRepository`, `SyncMetadataRepository`, `AiAnalysisProvider`), and Use Cases (`SyncHealthDataUseCase`, `GetHealthDataUseCase`, `RequestAiAnalysisUseCase`).
* **Data Layer:** Bridges the domain layer with infrastructure. Contains Room entities, DAOs, converters, repository implementations (`HealthRepositoryImpl`, `SyncMetadataRepositoryImpl`), and AI provider implementations (`RoutingAiAnalysisProvider`, `AiCoreAnalysisProvider`, `GeminiRemoteAiAnalysisProvider`, `ChatGptRemoteAiAnalysisProvider`, `OpenRouterRemoteAiAnalysisProvider`).
* **Presentation Layer:** Jetpack Compose screens (`DashboardScreen`, `DetailScreen`, `PermissionsScreen`, `AiAnalysisScreen`, etc.) powered by Hilt-injected ViewModels (`DashboardViewModel`, `DetailViewModel`, `AiAnalysisViewModel`, `StepDayViewModel`, `SleepDayViewModel`, `HeartRateDayViewModel`).

### Hilt Dependency Injection Configuration
* [DatabaseModule](file:///Users/davidruizurraca/Projects/HealthManager/app/src/main/java/com/ruizurraca/healthmanager/di/DatabaseModule.kt): Provides singleton `AppDatabase` and individual DAOs.
* [HealthModule](file:///Users/davidruizurraca/Projects/HealthManager/app/src/main/java/com/ruizurraca/healthmanager/di/HealthModule.kt): Binds repositories to their interfaces.
* [AppModule](file:///Users/davidruizurraca/Projects/HealthManager/app/src/main/java/com/ruizurraca/healthmanager/di/AppModule.kt): Binds AI analysis providers.

---

## Required Permissions

To run the application, the following Health Connect permissions must be granted:
* `android.permission.health.READ_STEPS`
* `android.permission.health.READ_WEIGHT`
* `android.permission.health.READ_SLEEP`
* `android.permission.health.READ_HEART_RATE`
* `android.permission.health.READ_ACTIVE_CALORIES_BURNED`
* `android.permission.health.READ_BASAL_METABOLIC_RATE`
* `android.permission.health.READ_EXERCISE`
* `android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND` (background syncs)
* `android.permission.health.READ_HEALTH_DATA_HISTORY` (full historical reads older than 30 days)

---

## Running Quality Checks

### 1. Build the App
Compile and build the application:
```bash
./gradlew build
```

### 2. Run Tests
* **Unit Tests:** Execute tests for Use Cases and ViewModels:
  ```bash
  ./gradlew test
  ```
* **Room Integration Tests:** Run instrumentation tests for Room database queries on a device/emulator:
  ```bash
  ./gradlew connectedAndroidTest
  ```

### 3. Static Analysis
Verify code formatting and architectural constraints:
```bash
./gradlew detekt ktlintCheck
```

---

## Developer Documentation

In-depth developer & AI-agent documentation lives in [docs/](docs/) (index:
[docs/index.md](docs/index.md)):

* [docs/DESIGN.md](docs/DESIGN.md) — design & architecture: layering, dependency rules, package layout.
* [docs/domain-model.md](docs/domain-model.md) — sealed `HealthRecord`, AI DTOs, sync metadata, use cases, analytics.
* [docs/health-connect-sync.md](docs/health-connect-sync.md) — sync state machine (initial/incremental/recovery), change tokens, WorkManager.
* [docs/persistence.md](docs/persistence.md) — Room hybrid schema, DAOs, JSON converters, migration notes.
* [docs/ai-analysis.md](docs/ai-analysis.md) — provider-agnostic AI routing, prompts, payload schema, API-key handling.
* [docs/presentation.md](docs/presentation.md) — Compose screens, navigation, ViewModel/`StateFlow` pattern, charts.
* [docs/dependency-injection.md](docs/dependency-injection.md) — Hilt modules, qualifiers, WorkManager DI.
* [docs/testing.md](docs/testing.md) — TDD workflow, test layout, MockK / Ktor mock / Room testing.
* [docs/build-and-tooling.md](docs/build-and-tooling.md) — Gradle, version catalog, Detekt/ktlint, secrets.
* [docs/recipes.md](docs/recipes.md) — extension how-tos (new category, AI provider, screen, metric).

Agent-specific conventions and gotchas live in [AGENTS.md](AGENTS.md).

---

## Current Limitations & Future Work
* **Background Reading:** Background sync is implemented, but subject to Play Store restriction approval. Manual foreground refresh serves as a fallback.
* **Production Key Protection:** Currently, API keys for remote providers are configured in `local.properties` for development/local execution. A production release must proxy AI calls through a secure backend server rather than embedding client-side keys.
