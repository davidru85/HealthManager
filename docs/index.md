# Health Manager — Developer Documentation

This `docs/` directory is the **detailed knowledge base for developing Health Manager with AI
coding agents**. It complements — does not replace — the two top-level files:

- [AGENTS.md](../AGENTS.md) — the concise, always-read briefing for agents (stack, layout,
  conventions, gotchas). Read it first; keep it in sync when architecture changes.
- [README.md](../README.md) — the product-facing overview (features, phases, permissions).

The documents below go one level deeper than `AGENTS.md`: each owns one subsystem, links to the
exact source files, explains *why* the code is shaped the way it is, and lists the rules an agent
must respect when changing it.

## What the app is (one paragraph)

Health Manager is a **read-only** native Android app (Kotlin + Jetpack Compose) that syncs six
categories of Health Connect data (steps, weight, sleep, heart rate, calories, exercise) into a
local Room cache, displays each category in charted Compose screens, and generates **AI analysis
reports in Markdown** over the cached data through a provider-agnostic, fallback-routed AI layer
(on-device Gemini Nano → remote Gemini → OpenRouter). It follows **Clean Architecture**
(`presentation → domain ← data`) with **Hilt** DI, in a single `:app` Gradle module.

## Document map

| Doc | Owns | Read it when you are touching… |
|-----|------|--------------------------------|
| [DESIGN.md](DESIGN.md) | Layering, dependency rules, module shape | anything structural; deciding where code goes |
| [domain-model.md](domain-model.md) | `HealthRecord`, `AiModels`, `SyncMetadata`, use cases | the core data types or business logic |
| [health-connect-sync.md](health-connect-sync.md) | Sync state machine, change tokens, WorkManager | reading from Health Connect, scheduling, sync bugs |
| [persistence.md](persistence.md) | Room schema, DAOs, converters, migrations | entities, queries, the JSON columns, DB upgrades |
| [ai-analysis.md](ai-analysis.md) | AI routing, providers, prompts, payload, API keys | anything under `data/ai/` or the analysis flow |
| [presentation.md](presentation.md) | Compose screens, navigation, ViewModels, charts | UI, navigation routes, UI state |
| [dependency-injection.md](dependency-injection.md) | Hilt modules, qualifiers, WorkManager DI | adding a binding or a new injected type |
| [firebase-crashlytics.md](firebase-crashlytics.md) | Firebase/Crashlytics setup, `CrashReporter`, collection gating | crash reporting, adding a Firebase service |
| [testing.md](testing.md) | TDD strategy, test layout, MockK, fakes | writing or fixing tests |
| [build-and-tooling.md](build-and-tooling.md) | Gradle, version catalog, Detekt/ktlint, secrets | build config, dependencies, quality gates |
| [recipes.md](recipes.md) | Step-by-step extension guides | adding a category, AI provider, screen, or metric |

## The five rules that matter most

1. **Respect the dependency direction.** `domain` depends on nothing Android- or framework-specific.
   `data` and `presentation` depend on `domain`, never the reverse. See [DESIGN.md](DESIGN.md).
2. **The app never writes to Health Connect.** It only reads, caches, and analyzes. No write/insert
   calls against `HealthConnectClient`.
3. **Never hardcode or log AI API keys.** They come from `local.properties` / env vars via
   `BuildConfig`; providers no-op when unconfigured. See [ai-analysis.md](ai-analysis.md).
4. **`when` over `HealthRecord` must stay exhaustive** (no `else`) so a new category is a compile
   error everywhere it must be handled. See [domain-model.md](domain-model.md).
5. **Run `./gradlew detekt ktlintCheck` and the relevant tests before calling work done**, and follow
   TDD (test first) for new logic. See [testing.md](testing.md) and [build-and-tooling.md](build-and-tooling.md).

## Keeping docs honest

Code is the source of truth; these docs trail it. When you change a subsystem, update the matching
doc **and** the relevant table/section here. If a doc and the code disagree, trust the code and fix
the doc in the same change.
