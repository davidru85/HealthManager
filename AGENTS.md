# AGENTS.md: HealthManager (v2, rebuilt from scratch)

Instructions for AI coding agents (and humans) working in this repository. Read this file first, then the document that covers your task.

## What this project is

Android app that reads six data types from Health Connect (steps, exercise, sleep, weight, heart rate, calories burned), persists them in **Room** (single source of truth for the UI) and keeps them current through the **Health Connect Changes API**. v1 is **read-only**. AI/LLM analysis comes after the MVP.

The sync engine is the critical piece (the previous app failed here). It is validated first through the **steps vertical slice**.

Source of truth for the design: `docs/HealthManager_definition.md` (Spanish: `docs/es/HealthManager_definition.md`). If code and definition disagree, stop and raise it; do not silently diverge. Decisions live as ADRs in `docs/adr/`.

## Document map

| File | Use it for |
| --- | --- |
| `docs/HealthManager_definition.md` | Full definition, constraints, data model, engine, plan |
| `BACKLOG.md` | Work items by phase, with status and "done when" criteria |
| `docs/adr/` | One ADR per closed decision (index in `docs/adr/README.md`) |
| `docs/ARCHITECTURE.md` | Modules, dependency rules, contracts, DI |
| `docs/SYNC_ENGINE.md` | Sync algorithm, write rules, dedup, error mapping |
| `docs/TESTING.md` | TDD workflow, the 14 acceptance scenarios, test tooling |
| `docs/VERIFICATION_LOG.md` | Open questions to verify on a real device, with results |
| `docs/REPLACING_V1.md` | Steps to replace the old HealthManager as an update |
| `docs/PLAY_RELEASE.md` | Play Console declarations and release checklist |

## Documentation language policy

- All source-of-truth documentation is written in **English** (`AGENTS.md`, `BACKLOG.md` at the root; everything else under `docs/`).
- Every English document has a **Spanish** version under `docs/es/`, mirroring the same relative path and the **same filename** (e.g. `docs/adr/001-distribution.md` → `docs/es/adr/001-distribution.md`; `AGENTS.md` → `docs/es/AGENTS.md`).
- Filenames never carry language markers (`_EN`, `_ES`); the directory indicates the language.
- Edit the English file first; update the Spanish mirror in the same change. If they diverge, English prevails.
- Translation status: only `docs/es/HealthManager_definition.md` exists so far (backlog item P0-07).

## Non-negotiable principles

1. **Room is the UI's single source of truth.** The UI never queries Health Connect.
2. **Idempotent sync.** Applying the same change batch twice leaves the DB identical (upsert keyed by `hc_id`).
3. **Atomicity.** A change page's data, its dirty days and the new token commit in one Room transaction.
4. **Isolated domain.** No `androidx.health.connect` type leaves `:core:healthconnect`. `:core:domain` and `:core:model` are pure Kotlin (no Android).
5. **Stale-while-revalidate.** Show cached data with its age; never replace content with a spinner after the first emission.
6. **Never sum or show repeated data.** Steps and calories: always the Health Connect aggregate, never sum records locally.

## Tech stack (decided)

- Kotlin, Gradle Kotlin DSL, `libs.versions.toml`, `build-logic` included build with convention plugins.
- `compileSdk = 36`, AGP 8.9.1+, **minSdk 34**.
- Room **3.0.x** (`androidx.room3`) with KSP and a `SQLiteDriver`; SQLCipher via its own driver (injected by Hilt).
- `androidx.health.connect:connect-client` **1.1.0** (stable). Do not move to 1.2.0 until beta/stable. `connect-testing` 1.0.0-alpha04 for fakes.
- Hilt (+ `hilt-work`), WorkManager (default initializer disabled), Compose + Material 3, coroutines/Flow.
- Quality: detekt, ktlint or Spotless, lint warnings as errors, Kover. CI on GitHub Actions.

## Module layout and dependency rules

```
:app  :build-logic
:core:model  :core:domain  :core:database  :core:healthconnect  :core:data
:core:designsystem  :core:testing
:feature:onboarding  :feature:dashboard  :feature:metrics  :feature:settings
```

- `:core:model` and `:core:domain` are Kotlin JVM with no Android dependency.
- Features depend on `:core:domain` and `:core:designsystem` only. **Never on `:core:data`**; Hilt binds implementations in `:app`.
- `:core:data` depends on `:core:domain`, `:core:database`, `:core:healthconnect`.
- `Clock`, `ZoneId` and dispatchers are **always injected**, never read statically (`Clock.systemUTC()`, `ZoneId.systemDefault()`, `Dispatchers.IO` in code are bugs).
- Details: `docs/ARCHITECTURE.md`.

## TDD workflow (mandatory)

Red, green, refactor, inside out: domain, sync engine, Room, ViewModels, UI.

1. Write the failing test first and **see it fail for the right reason**.
2. Write the minimum code to pass.
3. Refactor with tests green.
4. Domain and sync engine must stay at **>= 90 % line coverage** (Kover).
5. Engine tests assert on **Room's final state**, not on internal calls.
6. Use `StandardTestDispatcher`, `FakeClock`, and builders from `:core:testing` (e.g. `aStepsRecord(day = 13, count = 1200)`).
7. The 14 engine acceptance scenarios (`docs/TESTING.md`) are written before any syncer.

Do not claim a task is done without running the relevant tests. Report failures verbatim.

## Conventions

### Naming
- Packages: `com.<applicationId>.<module>` (applicationId is the same as the old app; see `docs/REPLACING_V1.md`).
- Entities: `XxxEntity`; tables `snake_case` as in the definition (`steps_record`, `daily_steps`, `sync_state`, `dirty_day`, ...).
- Use cases: verb phrase + `UseCase` (`ObserveDashboardUseCase`). Repositories: interface in domain, `XxxRepositoryImpl` in data.
- DTOs from Health Connect: `Hc` prefix (`HcChangesPage`, `HcRecordsPage`, `HcDailyAggregate`).
- Tests: `` `given X when Y then Z` `` style or equivalent readable names.

### Data model
- Times: epoch millis (`Long`) + offset seconds (`Int?`) exactly as Health Connect returns them.
- `local_date`: ISO text `yyyy-MM-dd`, computed on write from the record's offset, falling back to the device zone. Always indexed.
- Every record table has `origin_package` and `last_modified`.
- Days with no data are stored as "no data", **not zero**.
- Schema is exported and versioned in git; **every migration has its own test**.
- `IN (:ids)` queries chunked at 500.

### Sync rules (do not break)
- Request the changes token **before** the initial read.
- One token and one `sync_state` row **per data type**.
- Conditional upsert in Kotlin: write only if incoming `last_modified` >= stored.
- A record moving day marks **both** old and new day dirty.
- Deletions only carry the id: read the stored dates **before** deleting.
- Children (sleep stages, HR samples) replaced as a block in the same transaction.
- Aggregate per local day with `aggregateGroupByPeriod` and **`LocalDateTime`** ranges (never `Instant`).
- Do not filter origins by a hard-coded package name.
- Sync is sequential per type; one run at a time (process-wide `Mutex`); concurrent triggers join the in-flight run.
- Sync is **never** launched from a ViewModel `init`; it comes from the process-level trigger.

### UI
- Collect with `collectAsStateWithLifecycle()`; `stateIn(WhileSubscribed(5_000))`.
- `Loading` exists only until Room's first emission.
- Errors are non-blocking (banner/snackbar). "No records" and "0 steps" use different copy.
- Warn visibly when data is older than 24 h.

### Privacy and security
- Read permissions only; never write to Health Connect.
- Database excluded from backups (`dataExtractionRules`) from v1.
- SQLCipher key protected by Android Keystore without requiring an unlocked device; on key loss, delete DB and resync.
- Never log health data values. Logs may contain counts, types and error classes only.
- No health data leaves the device in v1. Any future LLM provider needs explicit consent (see backlog, post-MVP).

## Commands

Fill in exact commands as the skeleton lands (phase 1); expected set:

```
./gradlew check                    # unit tests + lint + detekt + Kover verification
./gradlew :core:domain:test        # fast JVM tests
./gradlew koverHtmlReport          # coverage report
./gradlew :app:assembleRelease     # release build
```

## Working agreement for agents

- **Pick work from `BACKLOG.md`**, in phase order. Phases 2-8 are first done for **steps only** (vertical slice), then repeated for the other types.
- Update the item's status in `BACKLOG.md` when you start and finish it.
- A new decision, or a change to a closed one, requires a new/updated ADR in `docs/adr/` and an entry in the decision log of the definition. Do not reopen closed decisions without the user.
- Resolve a "Pending verification" item by recording the result in `docs/VERIFICATION_LOG.md` and, if it changes the design, an ADR.
- Ask before: adding a dependency not in the catalog, changing a module boundary, changing the schema outside a migration, or anything outward-facing (Play Console, pushes, releases).
- Keep changes small and focused: one concern per commit, tests with the code they cover.
- Do not commit secrets, keystores or signing configs.

## Out of scope for v1 (do not build)

Writing to Health Connect; exercise routes; medical records, nutrition, hydration and other unlisted types; cloud sync; widgets; Wear OS; AI analysis; per-type detail screens and product questions (all post-MVP).
