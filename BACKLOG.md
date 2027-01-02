# BACKLOG: HealthManager v2

Derived from the development plan in `docs/HealthManager_definition.md`. Work in phase order. Phases 2-8 are walked first for **steps only** (vertical slice) to validate the sync engine early, then repeated per type.

**Phase numbers follow the order of the sections.** On 2026-12-27 the owner asked for the phases to be renumbered so that they are sequential again: former phases 13, 14 and 15 are now 12, 13 and 14, the new phase is 15, and the Play release moved from 12 to 16. On 2026-12-29 a new phase 16 (the owner's decisions on the analysis run `20261228T161529Z`) was added and the Play release moved from 16 to 17 (SC-80). Item IDs moved with their phase (SC-78 in `docs/tasks/README.md` holds the mapping, needed to read older commits and pull requests). The one exception to the order is the steps-only first pass through phases 2-8, described above.

**Status legend:** `[ ]` todo · `[~]` in progress · `[x]` done · `[!]` blocked
**Priority:** P0 critical path · P1 required for MVP · P2 post-MVP. Phase 11 was `P2` when it was written and is `P1` since 2026-12-19, because its screens ship in the build handed to contacts.

Item IDs are stable (`P3-02`); reference them in commits and PRs. They change only when the owner asks for a renumbering, which is recorded as an `SC` row (SC-77, SC-78, SC-80). The 2026-12-15 restructuring regrouped items by deliverable and never renumbered them.

**Every phase has at most three sub-phases**, so a phase closes in at most three review cycles. A sub-phase is a unit of delivery, not a schedule: items inside it may still depend on items in earlier sub-phases.

**Step-by-step specs for every item live in `docs/tasks/`** (start at `docs/tasks/README.md`). UI look and feel: `docs/DESIGN.md` (approved provisional). Architecture note: one feature module per data type (ADR-020).

---

## Milestones

| Milestone | Phases | Exit |
| --- | --- | --- |
| M0 Foundation | 0-1 | `./gradlew check` green on CI |
| M1 Steps vertical slice | 2-8 (steps only) | P5-12 validates the engine on the Pixel; P8-04 validates cache-first-then-update. Both are required |
| M2 All six types | 2-8 (remaining types) | 14 engine scenarios pass for all six types |
| M3 MVP complete | 9-10 | 500 ms start goal met; manual matrix passes; SQLCipher on |
| M4 Screens complete | 11 | Six lists and five details (P11-09..P11-20) merged and verified on the Pixel; hourly tables survive the migration and a DST day |
| M5 AI analysis | 19 | Twelve entry points open a report; no key in a production artifact |
| M6 Contacts release | 20 | Google approves health apps declaration |
| M7 Deferred | Deferred after the MVP | Product questions (X-02), production (X-04), connect-client 1.2.0 (X-05) |

---

## Phase 0. Close the definition (P0)


### 0.1 Decide

- [x] **P0-01** Review and confirm the 20 ADRs in `docs/adr/` (ADR-001..ADR-020; P0-04 adds ADR-021 and P8-02 adds ADR-022).
- [x] **P0-08** Resolve open decisions and spec conflicts with the user (`docs/tasks/README.md` §5). *(added)*
- [x] **P0-04** Define non-functional requirements: languages, dark theme, accessibility baseline.

### 0.2 Design and conventions

- [x] **P0-09** Refine and approve `docs/DESIGN.md`, closing Q1-Q10 before UI implementation. *(added 2026-12-13)*
- [x] **P0-02** Review `AGENTS.md` and adjust conventions (applicationId, package names).

### 0.3 Repository and v1 identity

- [x] **P0-06** Initialise git repository, `.gitignore` (exclude `.idea` user files, keystores, `local.properties`).
- [x] **P0-05** Recover the old app's applicationId, signing key / upload key and last `versionCode`.
- [x] **P0-03** Install Health Connect Toolbox on the Pixel 9 Pro test device.

**Done when:** ADRs and conventions are confirmed; external identity inputs and the UI design gate have explicit owners/statuses.

---

## Phase 1. Project skeleton (P0)


### 1.1 Build baseline

- [x] **P1-01** Gradle Kotlin DSL, `settings.gradle.kts`, `libs.versions.toml`.
- [x] **P1-02** `build-logic` with convention plugins: android-library, compose, hilt, jvm-library, room, testing.
- [x] **P1-03** `compileSdk = 37` (ADR-023), AGP >= 8.9.1, targetSdk 36, minSdk 34.

### 1.2 Modules and wiring

- [x] **P1-04** Room 3.0.x (`androidx.room3`) with KSP and `SQLiteDriver`. **Verify migration testing utilities exist** (record in `docs/VERIFICATION_LOG.md` V-05).
- [x] **P1-05** Create the 18 empty modules (incl. one `:feature:<type>` per data type, ADR-020) with dependency rules enforced (see `AGENTS.md`).
- [x] **P1-06** Hilt in `:app`; WorkManager with `HiltWorkerFactory`, default initializer disabled in manifest.

### 1.3 Quality, tests and CI

- [x] **P1-07** Quality tooling: detekt, ktlint or Spotless, lint warnings as errors, Kover.
- [x] **P1-07b** Re-verify the emulator/device commands in `AGENTS.md` (`installDebug`, `connectedDebugAndroidTest`, adb workarounds, ktlint coverage) on the new skeleton; record in `docs/VERIFICATION_LOG.md`.
- [x] **P1-07c** Adapt or remove `.claude/commands/new_build_version.md` (v1 release command: old paths, JDK 25 export, v1 signing config). **State:** closed 2026-12-21. Rewritten against this repository: no signing config is assumed or invented (the release build type declares none, so the APK is unsigned and the command says so); no `JAVA_HOME` export (the JDK is pinned to 21 by `gradle/gradle-daemon-jvm.properties`); `./gradlew check` replaces the old build-as-verification step; the forbidden `Co-Authored-By` trailer is removed; and the artifact paths are the measured defaults, `app-release-unsigned.apk` and `app-release.aab`, both produced by running `:app:assembleRelease` and `:app:bundleRelease` (no renaming rule exists).
- [x] **P1-08** Test deps in the catalog: coroutines-test, Turbine, AssertK, Robolectric, `connect-testing`, `room-testing`, `work-testing`, Compose UI Test.
- [x] **P1-09** GitHub Actions CI: unit tests, lint, detekt, Kover. Live and observed: `push` to `main` and `pull_request` both trigger it, and every PR since #82 has run the twelve jobs with the results recorded here. The spec's gate was an explicit authorization to push the workflow; that was granted long ago, and the runs themselves are the evidence — not the file's existence.
- [x] **P1-10** One minimal test per module.
- [x] **P1-11** Fill the "Commands" section of `AGENTS.md` with real commands.

**Done when:** `./gradlew check` passes on CI with a minimal test per module.

---

## Phase 2. Domain, steps first (P0)


### 2.1 Models and test toolbox

- [x] **P2-01** Models in `:core:model`: `DailySteps`, `HealthDataType`, `SyncStatus`, `SyncFailure`, `TypeSyncState`, `SyncTrigger`, `SyncReport` (steps first; then `ExerciseSession`, `SleepSession`, `WeightEntry`, `HeartRateDaily`, `DailyCalories`, `ExerciseType`, `UnitSystem`).
- [x] **P2-02** `:core:testing`: `FakeClock`, `MainDispatcherRule`, test data builders.

### 2.2 Time, freshness and ports

- [x] **P2-03** `DayAssigner` test-first: records crossing midnight, sleep to wake-up day, null offset, DST changes.
- [x] **P2-04** Freshness rule (age text, >24 h warning) test-first.
- [x] **P2-05** Repository interfaces (`StepsRepository`, `SyncRepository`, ...).

### 2.3 Use cases and dedup rules

- [x] **P2-06** Use cases: `ObserveDashboard`, `ObserveDailySteps`, `ObserveSyncStatus`, `RequestSync` (steps slice).
- [x] **P2-07** Remaining use cases: `ObserveSleep`, `ObserveExercise`, `ObserveWeight`, `ObserveHeartRate`, `ObserveCalories`.
- [x] **P2-08** Domain constants for dedup thresholds (50 %, 10 min, 1 min) and sleep rules (nap 09:00-20:00 and < 3 h, merge gap < 2 h) with tests.

**Done when:** Domain rules and use cases are green in JVM tests with the 90 % coverage gate.

---

## Phase 3. Persistence, steps first (P0)


### 3.1 Schema and transactions

- [x] **P3-01** Entities, indexes, converters (`LocalDate`, `Instant`); steps tables: `steps_record`, `daily_steps`, `sync_state`, `dirty_day`.
- [x] **P3-02** DAOs (`Flow` for reads, `suspend` for writes), incl. `findVersions` with 500-chunking.
- [x] **P3-03** `applyChangesPage` transaction: conditional upsert, deletions, dirty-day queue, token.
- [x] **P3-04** Exported schema + creation test.

### 3.2 Encryption and data access

- [x] **P3-05** Hilt `SQLiteDriver` injection + key manager ready for SQLCipher (not yet enabled).
- [x] **P3-06** Read repositories in `:core:data` mapping entities to domain.

### 3.3 Remaining types and settings

- [x] **P3-07** Tables for other types: `calories_record`/`daily_calories`, `exercise_session`, `sleep_session`/`sleep_stage`, `weight_record`, `heart_rate_series`/`heart_rate_sample`/`heart_rate_bucket`/`daily_heart_rate`, `source_priority`, `duplicate_of` flags.
- [x] **P3-08** Legacy cleanup: delete the v1 database on first launch of v2 (`docs/REPLACING_V1.md` step 3). **Corrected in the audit:** the cleanup used to run `DELETE FROM sync_state` on the **v2** database — concurrently with the first sync, so it could drop a token mid-import — while the v1 database file stayed on disk. It now calls `LegacyDatabaseCleaner.deleteLegacyDatabase()`; `DeleteLegacyData` is gone, and the completion flag is re-keyed (`legacy_cleanup_done_v2`) so installs of the broken builds run the real cleanup once. **Done when:** a v1 file is deleted, v2 `sync_state` survives, both proven by `LegacyCleanupWiringTest`.
- [x] **P3-09** `SettingsRepository` implementation on Preferences DataStore (D-06). *(added)*

**Done when:** Every table, DAO and transaction exists, and the schema is exported and tested.

---

## Phase 4. Health Connect integration (P0)


### 4.1 Manifest, permissions and SDK access

- [x] **P4-01** Manifest: `<queries>` for Health Connect package; read permissions for six types (+ background, + history); rationale activity and `activity-alias` for Android 14+.
- [x] **P4-02** `HealthConnectClientProvider` (lazy; client only when `SDK_AVAILABLE`) and availability check.
- [x] **P4-03** `HealthConnectDataSource`: `changesToken`, `changes`, paged `read`, `aggregateDaily`, mapping to `Hc*` DTOs. Steps first.

### 4.2 Access state and fakes

- [x] **P4-04** Permission handling via `PermissionController.createRequestPermissionResultContract()`.
- [x] **P4-05** `isBackgroundReadAvailable()` via feature status check.
- [x] **P4-06** Data source tests with `FakeHealthConnectClient` (paging, denied permissions, errors).

### 4.3 Device experiments

- [ ] **P4-07** Real-device permission grant on the Pixel.
- [ ] **P4-08** Run the device experiments V-01 to V-04 (`docs/VERIFICATION_LOG.md`) and record results.
- [ ] **P4-09** Decide on `getChanges` page size (alpha 1.2.0) only if pages prove too large.

**Done when:** The SDK boundary is verified by fakes and by the recorded device experiments.

---

## Phase 5. Sync engine (P0, highest risk)


### 5.1 Rig, state and engine

- [x] **P5-01** Define the 14 acceptance scenarios in `docs/TESTING.md` and build the executable rig; scenario files are created one at a time in 5.2 and 5.3.
- [x] **P5-02** `SyncEngine`, `TypeSyncer` interface, `DailyAggregator` (drain `dirty_day`, ranges <= 31 days, one aggregate call per range).
- [x] **P5-11** Exception mapping to `SyncFailure` (permission, unavailable, quota, transient, RemoteException...), retry and cancellation. `SyncExceptionMapper` maps by class and never by name. **Corrected in the audit:** `SyncWorker` returned `success()` whatever the report said, because the engine turns a type failure into `TypeSyncResult.Failed` instead of throwing; it now reads the report, retries a transient type failure up to `DomainConstants.SYNC_MAX_RETRIES` attempts, and only then succeeds. `TypeSyncRunner` was dead and has been deleted. **Done when:** `SyncWorkerResultTest` proves retry on a partial transient failure and success after the attempt cap.
- [x] **P5-03** `StepsSyncer`: initial load (token first, 7-day blocks newest first, `import_cursor`), incremental, resync.
- [x] **P5-04** Expired token resync with deletion reconciliation. **Corrected in the audit:** the claim was that all six types recover, and only Steps did. Calories, weight, sleep, exercise and heart rate let `TokenExpiredException` escape the syncer, which aborted the run and left the type dead forever; exercise also ignored `page.tokenExpired` and silently lost every change. All six now recover through the same shape — fresh token first, bounded re-read applied as upserts only, one final page that reconciles the window and stores the token — with a safety net in `SyncEngine`, and calories also reissues its token when the granted record classes change. **Done when:** one recovery test per type asserts on Room state.
- [x] **P5-12** Checkpoint: **steps vertical slice runs end to end on device** (M1). Results a–f in `docs/VERIFICATION_LOG.md` (V-12).
- [x] **P5-13** Write the "Adding a data type" recipe in `docs/ARCHITECTURE.md` from the steps slice (model, DAO/entity, migration + test, `Hc` mapper, syncer, repository, card use case, feature module, DI binding in `:app`, scenarios), then follow it for the other five types.

### 5.3 The other five types

- [x] **P5-05** `CaloriesSyncer` (total primary, active secondary, one aggregation request). Delivered in #62.
- [x] **P5-06** `WeightSyncer` (+ dedup by 10-minute rule). Delivered in #63.
- [x] **P5-07** `ExerciseSyncer` (+ overlap dedup). Delivered in #63.
- [x] **P5-08** `SleepSyncer` (stages, wake-up day; the cross-check log line and nap/split-night grouping are not implemented, see the note in #63). Delivered in #63. **Audit 2026-12-22:** the overlap dedup P5-08 depends on (`SleepDuplicateResolver`) was the only duplicate path with **no test at all** — its whole `resolveChunk` body was uncovered, while exercise and weight had one each. `SleepDuplicateResolverTest` now covers the half-overlap rule picking the lower priority as duplicate, a small overlap keeping both, the same origin never duplicating, a priority flip moving the flag, a two-day request resolving both days, and an empty day writing nothing; `resolveChunk` went from 0/20 to 18/20 lines. `SleepDao` gained `duplicateOf(id)`, the reader the exercise DAO already had and sleep was missing.
- [x] **P5-09** `HeartRateSyncer` (samples, per-minute source priority, daily summary). Detail storage, per-minute dedup, the daily summary **and the post-retention bucket summary are done and tested** (`HeartRateApplier`, `HeartRateDayResolver`, `HeartRateSummary`, `HistoricalBucketSummaryTest`). **Corrected in the audit:** the changes token was requested and thrown away, so incremental only ever re-read one 24-hour page (deletions invisible, older data lost, more than one page truncated), and the initial import stored no progress. The token and the import cursor are now persisted, the applier refuses an older `lastModified` and writes its dirty days in the same transaction, and `RESTING_HEART_RATE` is only requested when granted. **The resting selection this row was waiting on is closed by P5-14** (mean of the day's readings, ADR-027), so the last gap is filled. **Named-test audit 2026-12-22:** `HeartRateSyncerTest` and `HeartRateScenario*` never existed under those names — the named assertions live across `HeartRateSyncTest`, `HeartRateDayResolverTest`, `HeartRateRetentionTest`, `HeartRateSummaryTest`, `HeartRateImportResumeTest` and `CondensedDayPriorityRecomputeTest`, all green. Two named cases were genuinely missing and are now covered: the optional resting revocation keeps the cached value (`HeartRateRestingRevokedCacheKeptTest`) and a reorder recomputes only the last 30 days (`HeartRateRecomputeWindowTest`, the defect fixed in the same change). **Done when:** all named tests/scenarios green; summary never uses duplicates; retention remains P6-06. **State:** closed 2026-12-22.
- [x] **P5-14** Resting-heart-rate selection rule. *(split out of P5-09, which cannot close without it)* The rule is **the mean of the day's stored resting readings**, half-up (ADR-027, owner's answer, 2026-12-21). `HeartRateApplier` now stores `HcRestingHeartRateRecord` rows in `resting_heart_rate_record` with their own local date, skips one older than the stored one, and marks a deleted reading's day dirty; `HeartRateDayResolver` writes that mean into `daily_heart_rate.resting_bpm`, and a day with resting readings and no samples now has a row of its own instead of being deleted. **Done when:** the rule is written down, one summary per day carries it, and a test proves it with three concrete readings. **State:** closed 2026-12-21 — `HeartRateRestingMeanTest` (four cases: 52/58/63 → 58, 60/61 → 61, samples plus resting, deletion removes the row); the mutation to "latest" fails it with `expected:<58> but was:<63>`. The card's resting line already existed from P11-19 and needed no layout change.
- [x] **P5-10** Source priority: `source_priority` table, auto-append new origins, recompute-only on change. **Corrected in the audit:** `appendNewOrigins` had no caller, so `source_priority` stayed empty and Settings always said "no sources"; each of the four duplicate resolvers now appends what it read, and `SourcePriorityRepositoryImpl` recomputes the stored days of the type after a reorder under the coordinator's exclusive lock (`SourcePriorityRecomputer`). **Corrected 2026-12-22:** the recompute walked every stored day, but ADR-011 and `SYNC_ENGINE.md` step 71 say the last 30 days only; `SourcePriorityRecomputer` now filters heart-rate days to the detail window, so a year of buckets is not rewritten for nothing (`HeartRateRecomputeWindowTest`). **Done when:** a sync with two origins fills the list and a reorder moves the duplicate flag.

**Done when:** All 14 engine scenarios are green and the steps slice is validated on the Pixel.

---

## Phase 6. Scheduling and concurrency (P0)


### 6.1 WorkManager and triggers

- [x] **P6-01** `SyncCoordinator`: process-wide `Mutex`, join in-flight run, 5-minute throttle, publishes `SyncStatus`. **Corrected in the audit:** it published only for runs started through `SyncRepository.sync`, so a foreground or periodic run left the dashboard "not synced yet"; and a type that failed inside the report still ended as `Idle`, so the banner never appeared. The coordinator now owns a status flow every trigger updates, reads the report for `TypeSyncResult.Failed`, and `runExclusive` takes a separate mutex held for the whole run so a wipe cannot interleave. **Done when:** `SyncCoordinatorTest` and `SyncRepositoryImplTest` prove both, and `ObserveDashboardUseCase` takes `lastSuccessAt` from the persisted rows.
- [x] **P6-02** `ProcessLifecycleOwner` `ON_START` observer.
- [x] **P6-03** Unique `PeriodicWorkRequest` (UPDATE, not KEEP: KEEP silently ignores a changed interval), hourly default; battery not low. Permission and feature are checked per run by the engine, not as WorkManager constraints.

### 6.2 Process-wide coordination

- [x] **P6-04** Schedule/cancel the periodic work as the background permission changes. Optional permissions (history, active calories, resting HR) deliberately do not affect scheduling.
- [x] **P6-05** Local reminder after 25 days without sync (`POST_NOTIFICATIONS` on Android 13+).
- [x] **P6-06** Heart rate retention worker (30 days detail, then 5-minute buckets). Retention, its arithmetic and the daily scheduler were implemented and already had their tests; this item closed the two holes the spec names. **The resolver did not read buckets at all**, so once retention ran a day's summary was *deleted* — the only record the user had was gone. It now summarises from buckets when no detail survives, choosing the winner **per bucket start**, never once for the whole day: a globally preferred origin that recorded nothing in a bucket would otherwise have that bucket filled from the second origin, inventing a reading. Equal ranks are broken by origin name. **That tie-break was missing from the SQL**: `ORDER BY rank` alone returns insertion order in SQLite, so two runs could pick different winners — fixed in `SourcePriorityDao`, which benefits every consumer, not just retention. New tests: `HeartRateRetentionWorkerTest` (success, bounded retry, failure at the limit, unexpected errors propagate) and `HistoricalBucketSummaryTest` (per-bucket winner, no backfill, deterministic tie, an old day that has only buckets).
- [x] **P6-07** Worker tests with `work-testing`.
- [x] **P6-08** Cancel the v1 WorkManager jobs (`HealthManagerPeriodicSync`, `HealthManagerImmediateSync`) before scheduling the new ones. *(added)* Awaited sequentially; the cleanup flag is set last so a failure retries next launch.

**Done when:** Sync runs from the process-level trigger, one at a time, with reminders and revocation handled.

---

## Phase 7. UI foundation and onboarding (P1)


### 7.1 Design system and navigation

- [x] **P7-00** Design system foundations in `:core:designsystem` from the refined `docs/DESIGN.md` (tokens, theme light/dark, shared components). *(added)* Tokens, theme, typography, contrast and the icon licence are in place; the 19 vector drawables land with the P8 screens that use them, because an unused resource is a lint error.
- [x] **P7-00b** App shell: `MainActivity`, `NavHost`, start destination, Hilt `DomainModule`. *(added)* `StartDestinationPolicy` in `:core:domain`; onboarding and dashboard screens are real (title, freshness, honest empty state), not placeholders.

- [x] **P10-06** Dependency hygiene from the 2026-12-15 audit. `androidx.sqlite:sqlite-bundled` was declared in three places (`AndroidRoomConventionPlugin`, `:app`, `:core:data`) and **used by none**: the only driver is `AndroidSQLiteDriver`. Removed from all three plus its catalog entry, with the owner's approval because it is a dependency change. **Measured, not estimated:** the debug APK goes from 49.00 MB to 44.90 MB (−4.10 MB) and `libsqliteJni.so` disappears from all four architectures. If P9-06 needs a bundled driver, re-adding it is one line.
- [x] **P7-01** Availability screen (Health Connect / background read unavailable). Background-read availability is reported by the engine, not on this screen.
- [x] **P7-02** Per-type permission request with partial-grant handling. **Corrected in the audit:** the first dialog worked and every later one (each card's grant button) was an empty lambda; `PermissionViewModel` plus the dashboard launcher now issue a real request, refresh the snapshot and start the sync the new grant enables. **Done when:** `DashboardGrantWiringTest` proves a card tap reaches the requester.
- [x] **P7-03** Rationale screen with privacy policy. The policy link currently finishes onboarding; the hosted policy is part of the Play release checklist.

### 7.3 Permission states and re-entry

- [x] **P7-04** Mandatory background permission request; degraded mode if denied; optional history permission. **Corrected in the audit:** `HmApp` passed `requestPermissions = { }` and never supplied a permission snapshot, so the background and history buttons were no-ops and both cards were permanently hidden. The route now owns the launcher, requests each grant through the ViewModel, feeds `decision = backgroundDecision`, and the dashboard's grant buttons and banner share `PermissionViewModel`. **Done when:** `OnboardingViewModelTest`, `BackgroundStepScreenTest` and `DashboardGrantWiringTest` prove the wiring.
- [x] **P7-05** Check already-granted permissions (supports upgrade path from old app). Real pre-grant verification on a device is part of P7-07.
- [x] **P7-06** First sync on completion; import progress UI ("Importing week 2 of 5"). The progress bar was real and driven by `ImportProgress(completedBlocks, totalBlocks)`; what was missing was the text the spec names. The card now says **"Importing week 2 of 5"** (`Importando semana 2 de 5`), with the block index clamped so a completed run never reads "week 6 of 5". Two tests, and a negative check that changing the string makes them fail. The orphaned `steps_importing` resource was removed — lint flagged it as unused, which is the tool doing its job on my own edit.
- [~] **P7-07** UI test per state; manual test on Android 14+. **Automated part complete 2026-12-23; the manual device rows stay yours.** Every `OnboardingUiState` field state is covered per screen, the process-level trigger is tested (`ForegroundSyncRegistrationTest`), and `OnboardingFlowTest` now walks the whole path — available engine, partial grant, background step, skip or grant, Finish — plus the recovery cases a suite of isolated screens cannot see. That flow test found a real defect: **Finish pressed twice recorded the completion twice**, because `complete()` launched a coroutine per press and the button stays enabled until navigation. The ViewModel now ignores a second press; the test was mutation-checked (removing the guard fails it). **Still open:** the manual device rows (installation, real Health Connect grants and denials, two-type partial grant), which need the owner. **Done when:** every authorized manual row has an observed result.

**Done when:** Onboarding and the design system are implemented and reachable from the app.

---

## Phase 8. Dashboard (P1)


### 8.1 Dashboard shell

- [x] **P8-01** `:feature:dashboard`: `DashboardViewModel` + screen layout with slots (top bar, freshness, sync indicator, banners, grid); `:app` fills the slots (Turbine tests). The `:app` slot-filling route is P8-09; here the frame exists with empty slots.
- [x] **P8-02** Charts library decision (e.g. Vico), recorded as an ADR. ADR-022: Vico 3.2.0, chosen over 3.4.0 because of the Kotlin floor; the dependency is added with the card that uses it (P8-07).

### 8.2 Cards and caching

- [x] **P8-03** Pull to refresh.
- [x] **P8-04** States: initial import, missing permission (card with shortcut), no data vs zero, error banner, degraded-mode notice, >24 h warning. **Corrected in the audit:** a revoked type was never marked `permissionMissing` (so it looked healthy) and a failed first import read as `NEVER_SYNCED` (the steps card said "Loading…" forever); the engine now writes and clears the flag, `TypeSyncStateReader` reports a failed first import as `FAILED`, and the per-type detail lines carry age, failure reason and import progress instead of a bare "Last synced". **Done when:** `SyncEngineTest`, `TypeSyncStateReaderTest` and `SyncRowMapperTest` prove each.
- [x] **P8-05** One `Flow` per table + `distinctUntilChanged()`; mapping with `flowOn(Default)`. Proven for steps; the other five types repeat it in P8-08.

### 8.3 State, errors and polish

- [x] **P8-06** Units and number/date formatters (ADR-016: regional settings, metric default). *(added)*
- [x] **P8-07** `:feature:steps`: steps hero card (ViewModel + composable), first card of the vertical slice. *(added)* The week strip is a Canvas, not Vico: ADR-022 stands for richer charts, and seven bars do not justify the dependency.
- [x] **P8-08** The other five card modules, one each: `:feature:heartrate`, `:feature:sleep`, `:feature:weight`, `:feature:calories`, `:feature:exercise`. *(added)* One commit per card. Sleep also gained the `ObserveSleepCardUseCase` and `SleepSummary` it was missing, so all six cards share one contract: five use cases in `:core:domain`, each with its mapper and its tests.
- [x] **P8-09** `:app` composes the dashboard: passes `StepsCard` as the hero and the other five cards into the `DashboardScreen` slots, in the DESIGN.md §5.1 order, with the permission-request callback wired. *(added; not in the original draft)* Three commits:
  - the engine now returns the canonical `SyncReport` and each syncer counts what it wrote, deleted and recomputed;
  - `SyncRepositoryImpl` exists (it did not) and the six card use cases are bound;
  - `AppDashboardRoute` fills the slots and every card gained the permission shortcut.

  Wiring it exposed three pre-existing defects, all fixed here: an unqualified dispatcher in `StepsRepositoryImpl`, a bare `Function0<ZoneId>` that Dagger could not match, and the heart-rate applier stub below.

**Done when:** The dashboard renders every card cache-first with its age and errors.

---

## Phase 9. Settings and privacy (P1)


### 9.1 Settings surface

- [x] **P9-01** Per-type status (last success, errors) and sync-now button. `ObserveSyncOverviewUseCase` + `SyncRowMapper` with the design's priority (permission → syncing → failed → age → never), a `Sync now` that is one call per accepted click and disabled for the whole run, and a non-blocking error that keeps the cached rows.
- [x] **P9-02** Sync frequency (default 1 h), per-type source priority, history range, units. Four radio groups; history stores the desired range and says it applies to the next full import; units write `null` for system default. Source priority covers weight, exercise, sleep and heart rate, sends the full permutation once per accepted move, and writes nothing for a move that cannot change the order. `SourcePriorityRepositoryImpl` binds the port that had no production implementation; app labels fall back to the package name because no `QUERY_ALL_PACKAGES` is declared.

### 9.2 Data control

- [x] **P9-03** Wipe local data and tokens, back to first-run state. `DataWiper` takes the coordinator's mutex first, then clears every table in one Room operation, resets settings and cancels the three scheduler families, in that order; `WipeResult` is the canonical enum. Four separate stores, so the sequence is an order and not a transaction: each failure leaves exactly what the steps before it wrote, and the tests pin that instead of claiming a rollback. `deleteLocalData(type)` arrived here too, because the port declares both members and P9-07 owns the rest of it. Added `SyncCoordinator.runExclusive`, which P6-01 explicitly forbade; that spec now records why it exists and that it is non-reentrant.
- [x] **P9-04** Exclude DB from backups (`dataExtractionRules`). The XML existed; `BackupRulesTest` now proves all three domains in both sections against the compiled resource, `ManifestBackupTest` pins SC-26, and the negative check (removing one rule fails the test) was run locally.

### 9.3 Privacy and encryption completion

- [x] **P9-05** Privacy policy reviewed, contacted and hosted at an HTTPS URL. Published at <https://davidru85.github.io/privacy/healthmanager/>, contact `david@ruizurraca.com`. **Verified 2026-12-17:** anonymous `curl -L` returns HTTP 200 and the page is titled "HealthManager Privacy Policy"; its text matched v1 behaviour at that date, including that the database was not then encrypted. **Stale after P9-06 (2026-12-22):** the app now encrypts the database, so the published page understates the protection; the corrected sentence is in `docs/PRIVACY_POLICY.md` and updating the live page is the owner's (`docs/user_actions.md`). `PrivacyPolicyLinkImpl` is the single URL source; both the onboarding rationale (which pointed at `SECURITY.md` before) and a new Settings row open that exact value through the system browser. `docs/PRIVACY_POLICY.md` is a mirror of the published page, not a second draft. `verifyProjectRules -Phm.release=true` fails on a placeholder or non-HTTPS URL and on unresolved tokens in the policy documents; proven by seeding a fake domain (the failure named the file) and reverting. Four link tests plus two Settings callback tests.
- [x] **P9-06** Enable SQLCipher: encrypted driver, Keystore-protected random key (no unlocked-device requirement); delete unencrypted DB and resync. **State:** closed 2026-12-22. V-07 verified with `javap`: `net.zetetic:sqlcipher-android` 4.22.0 and `SQLCipherDriver` implement `androidx.sqlite.SQLiteDriver`, key as raw bytes. `EncryptedSqlCipherDriver` does the native load, the verified-plaintext replacement, the key read and the open inside `open`, because Room opens on the first query (measured) and graph construction must stay free of native code; a confirmed `DatabaseKeyLostException` deletes and rebuilds, every other failure preserves the file (SC-56). `EncryptedDatabaseMigrator` replaces only an exact 16-byte `SQLite format 3` legacy file. On `Pixel_9_Pro` (API 37) the file header is `9483d18d…` with no plaintext marker and the plaintext control finds it; 8 instrumentation tests green. JVM tests cover the migrator, the driver and the key-loss paths, each mutation-checked.
- [x] **P9-07** "Unlink from Health Connect" + prompt on detected revocation (delete that type's local data? keep by default). `UnlinkUseCase` revokes then refreshes then clears the prompts, and deletes nothing — the dialog already said saved data is kept. `DeleteTypeDataUseCase` deletes per type in `DATA_TYPE_ORDER`, each its own transaction, stopping on the first failure and clearing only the prompts that actually deleted. `ObserveRevocationPromptUseCase` treats `pendingRevocationPrompts` as the question, not as a cache detector, so a type prompts even with no rows. `HealthAccessRepositoryImpl` now persists a required-permission loss instead of holding it in memory; optional loss never becomes a prompt (SC-48). **Start-destination correction applied**: completed onboarding opens the Dashboard even with zero grants, because otherwise an unlink would hide retained data; `permittedTypeCount` was removed from `StartDestinationPolicy` so the old bug cannot be reintroduced. The Pixel observation (unlink / revoke / re-grant) is still pending an authorized device.

**Done when:** Settings, data deletion and encryption are complete.

---

## Phase 10. Hardening (P1)


### 10.1 Performance

- [~] **P10-01** Baseline Profile + startup Macrobenchmark (target: first frame with cached data < 500 ms, Pixel 9 Pro, release). **Owner approved the module and local signing on 2026-12-27.** Done and verified without a device: the strict release signing (`RELEASE_*` from `local.properties` then environment; no debug or unsigned fallback — debug configures without keys, while a release build without `-Phm.release=true` compiles unsigned as CI's compile check, and `-Phm.release=true` or any benchmark artifact fails naming only the missing keys, as does a path that points at no keystore); the `:baselineprofile` module (`com.android.test`, depends on `:app` only, 19 modules); the plugin moved to **1.5.0** because 1.4.1 refuses AGP 9.5.3; `hasCachedContent` on the cards and `ReportFullyDrawnEffect` wired in the route, with tests and mutation checks. **Still open:** the four `RELEASE_*` values (the owner adds them to `local.properties`), the profile generation and the acceptance `startupCompilationPartial` median on a Pixel — an emulator number is not the acceptance number. **Done when:** the Pixel median is < 500 ms and recorded in `docs/VERIFICATION_LOG.md`.
- [ ] **P10-02** Manual matrix: watch + phone sources, time-zone travel, DST, airplane mode, permission revoked mid-sync, upgrade from old HealthManager.

### 10.2 Accessibility and matrix

- [x] **P10-03** Room migration tests. **State:** closed 2026-12-22, once P9-06 shipped the encrypted driver the baseline could be frozen. `MigrationTestBase` holds the verified `androidx.room3.testing.MigrationTestHelper` (V-05), a unique file per test and the exported schema as input; `Schema1ExportedTest` builds version 1 from `1.json` and fails if an entity is missing from it; `DestructiveFallbackTest` scans production Kotlin and fails on `fallbackToDestructiveMigration` (no production hit). `Migration1To2Test` and `Migration2To3Test` seed real rows (including boundary values) and run only their own link, asserting the rows and the new schema survive. The parity gate was exercised in both directions: copying `3.json` to `4.json` fails naming the mismatch, and removing `Migration2To3Test` fails naming the missing test; both reverted.
- [x] **P10-07** Freeze schema version 1 and run the migration gate on every build. **State:** closed 2026-12-22. `VerifyProjectRulesPlugin` sets `migrationsEnabled = true` unconditionally, so `verifyProjectRules` (and therefore `./gradlew check` and every CI job) runs the schema/migration parity check with no property; verified by running `./gradlew verifyProjectRules` bare, then repeating both negative cases above. Schema version 3 is recorded as frozen in `docs/ARCHITECTURE.md` with the shipped baseline and the per-version rules, and `MIGRATIONS` in `DatabaseModule` is named there as the one list applied.
- [~] **P10-04** Accessibility: TalkBack and large fonts. **Automated half complete 2026-12-22; the manual Pixel pass is P10-08 and is yours.** Two real defects found and fixed: all ten metric refresh buttons had `contentDescription = null` (TalkBack announced an unnamed control), and the source-priority up/down buttons announced only the triangle glyph — they now name the source, the direction and the resulting position. The state matrix the item names is now covered: four onboarding steps with every `HealthAvailability` value and the checking state, dashboard initial/refreshing, settings normal/running/each of the three errors/wipe/unlink/revocation/privacy row, and the six metric lists in their permission state, with a control test that proves the detector fires. `FontScaleTest` and `ScreenFontScaleTest` cover scales 1.3 and 2.0. Every new assertion was mutation-checked. **`enableAccessibilityChecks()` remains a proven no-op under Robolectric**, so the suite asserts semantics directly rather than trusting a green ATF. **Why not `[x]`:** the item requires the manual TalkBack pass, which needs a device and is split into P10-08; reading order, live regions and glyph truncation cannot be observed from the JVM.
- [ ] **P10-08** Manual accessibility pass with TalkBack on a device. *(split out of P10-04, which is automated-only)* The JVM harness proves every clickable is labelled and that values survive font scale 1.3 and 2.0. It **cannot** see glyph truncation, reading order, live-region announcements, or swipe reachability. **Blocked on a device.** **Ready for you:** the section `P10 accessibility` in `docs/VERIFICATION_LOG.md` now records the automated half, the two defects it found and fixed, and the exact list of what a JVM cannot see (truncation, reading order, live regions, swipe reachability, rendered contrast, 48 dp at real density). Fill that same section with the device build, TalkBack version and each observation. **Done when:** swipe order and the font/display-scale matrix are recorded there with device build and TalkBack version, and every finding is fixed.
- [ ] **P10-05** Upgrade test over the old app (`docs/REPLACING_V1.md`).

**Done when:** Performance, accessibility and the manual matrix pass.

---

## Phase 11. List and detail screens

Goal: the dashboard opens a list per data type, and five types open a detail screen (steps day, sleep night, exercise session, heart-rate day, weight entry), with every number computed by a tested formula and every screen reading Room only. Source: the mockup set (`mockups/`, git-ignored, real health data, never committed or quoted) and its requirement document, transcribed into `docs/tasks/P11.md`. Full specs, contracts, tests and the Q1-Q13 decision table: `docs/tasks/P11.md`.

**Gate:** every item below is blocked until **P11-01** is `[x]`. It records the owner's answers to Q1-Q13 in `docs/tasks/mockup-screens-decisions.md`, writes and accepts ADR-024 (hourly aggregates in Room) and ADR-025 (screens in `:feature:metrics`, routes in `:app`), and supersedes the accepted ADRs an answer changes; no screen is coded while a question it depends on is unanswered.

**Out of scope here:** a calories detail screen, date-range selectors (X-01), editing or deleting records, and the AI action behind the disabled pill (X-03). Heart rate and weight are **in** scope: Q4=B and Q5=B added them as P11-19 and P11-20.

### 11.1 Decisions, shared pieces and schema

- [x] **P11-01** Owner decisions Q1-Q13, ADR-024 (hourly aggregates in Room), ADR-025 (screens in `:feature:metrics`, routes in `:app`), ADR-026 (sleep list of recorded sessions), and the document sync they force: definition, DESIGN §6.3, ARCHITECTURE, SYNC_ENGINE, V-13/V-14, X-01 scope note. *(added 2026-12-19)* Documentation only: no Kotlin, Gradle or resource file changes. **Done when:** all thirteen answers are recorded verbatim with their date, the three ADRs are `Accepted` and indexed, every superseded ADR is marked and its decision text untouched, P11-19/P11-20 exist, and the five documents agree with `docs/tasks/P11.md`. **State:** closed 2026-12-20. The thirteen answers are recorded in `docs/tasks/mockup-screens-decisions.md`; the owner accepted ADR-024, ADR-025 and ADR-026; the definition, DESIGN, ARCHITECTURE, SYNC_ENGINE, the verification log (V-13, V-14) and X-01 agree with the spec. A garbled sentence in ADR-025 and an obsolete release-phase reference in the definition were fixed before acceptance rather than after.
- [x] **P11-02** Formatters for the new copy: `shortDateTime` (`19/12/2026 09:42`), `longDate`, `time`, hour label, hour range (`23:00–24:00`), hourly duration (`8.6h`), percent, signed weight, list day label. *(added 2026-12-19)* The record's own offset wins over the injected device zone; the eight existing `Formatters(...)` construction sites move to the new constructor in the same commit. **Done when:** each function has its boundary test (00:00, 23:59, rounding, negative sign, es-ES/en-US) and no formatter exists outside `:core:domain`. **State:** closed 2026-12-20. Nine functions and 18 new tests (30 in `FormattersTest`, green); the zone parameter is required, not defaulted; patterns come from CLDR because the literal short-date pattern printed a month name where the design has a numeric date; `formatHourLabel` was dropped for having no consumer.
- [x] **P11-03** Shared screen chrome and states in `:feature:metrics`: header (back, eyebrow, serif title, refresh on lists only), indeterminate progress only while syncing, freshness line with the >24 h warning, loading skeleton without a spinner, `No records`, permission state, non-blocking banner, `MetricsCard` (one merged semantics node, 48 dp), `MetricsBarChart`, `MetricsLineChart`. *(added 2026-12-19)* "Zero" and "no data" are different inputs to both charts. **Done when:** every composable has light and dark previews, the 200 % font scale test passes, and the icons land with the screen that uses them. **State:** closed 2026-12-20. Scaffold, states, card, two chart primitives and the inert AI pill, with 19 tests; five Material Symbols vectors and the Apache 2.0 `NOTICE` in `:core:designsystem`.
- [x] **P11-04** Schema version 2: `hourly_steps` and `hourly_calories` (primary key `local_date` + `hour`), `Migration(1, 2)`, its test, the exported `2.json`, and the DAO. *(added 2026-12-19)* No data copy, no destructive fallback, `1.json` untouched. **Done when:** the migration test proves the upgrade from a seeded version-1 file, both tables and indices match the entities, and `verifyProjectRules -Phm.migrations=true` passes. **State:** closed 2026-12-20. `hourly_steps` and `hourly_calories`, `Migration(1, 2)` with `2.json`, nine new tests; the migration is mutation-checked and the Gradle rule was proven to fail on a schema gap.
- [x] **P11-05** `aggregateHourly` at the SDK boundary: `AggregateGroupByDurationRequest` sliced by `Duration.ofHours(1)` on a `LocalDateTime` range, steps and calories, active calories only when granted, plus the fake decorator that answers it. *(added 2026-12-19)* Verify the SDK method and slicer against `connect-client` 1.1.0 before implementing (hard stop otherwise). **Done when:** one call returns one bucket per hour, an unmapped type throws, and V-14 records the artifact and the bucket boundary rule. **State:** closed 2026-12-20. `aggregateHourly` on the interface with `HcDurationAggregate`, implemented with `AggregateGroupByDurationRequest` and a one-hour `Duration` slicer after `javap` verified the 1.1.0 artifact (V-14 closed: half-open buckets anchored at the range start on real time, local hour from the bucket's own offset). Nine `HourlyAggregationTest` cases plus the `HourlyAggregatingHealthConnectClient` test decorator (SC-11). Found and fixed a real defect: `aggregateDaily` mapped only `Double`, so `ENERGY_TOTAL`/`ACTIVE_CALORIES_TOTAL` (which decode to `Energy`) were dropped and every stored calorie day looked like a day without data; the metric mapping is now one shared helper and a regression test covers the daily path.
- [x] **P11-06** Hourly writers: a dirty day recomputes its hours in the same drain as its daily row, one aggregate call per contiguous group of at most 31 days, hours with no bucket deleted, a real zero kept. *(added 2026-12-19)* Never a per-hour call, never a sum of `steps_record`/`calories_record`. **Done when:** applying the same page twice leaves the hourly table identical and an aggregate failure leaves `dirty_day` pending. **State:** closed 2026-12-20. `HourlyDayWriter` with `drainSteps`/`drainCalories`: one `aggregateHourly` call per contiguous group of at most 31 days, then one transaction that deletes the group's hours and writes the buckets; called from `StepsDayWriter`/`CaloriesDayWriter` after the daily write, so a failure propagates before the syncer clears `dirty_day`. Thirteen `HourlyDayWriterTest` cases cover the single call, three-hour day, stale-hour deletion, real zero, no-bucket day, missing metric, active-only calories, both metrics, a failing aggregate leaving the table untouched, idempotency, a day losing every bucket, and both writers' new drain. Mutation-checked: dropping the delete fails 2 tests, treating a missing step metric as zero fails 1, and dropping the active-only calories rule fails 1.
- [x] **P11-07** One-shot hourly backfill for the Q7 window, chunks of at most 30 days, newest first, cursor persisted only after the chunk's transaction, resumable after a crash, quota failures leave the cursor, wipe clears it. *(added 2026-12-19)* Runs inside `SyncCoordinator.runExclusive` after the engine run; never blocks the first frame. **Done when:** a kill between chunks resumes with no gap and no duplicate, and the result equals a normal dirty-day recompute. **State:** closed 2026-12-20. `HourlyBackfill` fills the Q7 window (steps 365, calories 30) in chunks of at most 30 calendar days, newest first, through the same `HourlyDayWriter` a dirty day uses; the per-type cursor is stored only after the chunk's transaction returns and the `done` flag only when the oldest chunk of both types completed, so a kill between chunks resumes with no gap and no duplicate. Hooked into `SyncRunner` after `engine.syncAll`, inside the same `runExclusive`; a quota/transient/permission failure logs the class only, leaves the cursor and the flag untouched, and never marks a type failed. Four new `SettingsRepository` members backed by `SettingsKeys`, cleared by `resetToDefaults` (asserted against the real `SettingsRepositoryImpl`). Eleven `HourlyBackfillTest` cases; mutation-checked by shrinking the window and by not storing the cursor.
- [x] **P11-08** DST and 23/25-hour days: tests for both 2026 transitions and the device observation in V-13. *(added 2026-12-19)* If two buckets map to one (`local_date`, `hour`): STOP and ask, do not collapse or add them. **Done when:** both transition days have a test and the observation is recorded with date, zone and hour keys only. **State:** stopped 2026-12-20, as the item requires. The JVM half is done: `HourlyDayWriterDstTest` (six cases) pins the 2026-03-29 day at 23 buckets with no invented 02:00 and 24 rows, and the 2026-10-25 day at 25 buckets. That run found the collision the item was written to detect: on the fall-back day two platform buckets carry hour 2, and `PRIMARY KEY (local_date, hour)` silently keeps one, so 25 buckets become 24 rows and one hour's value is lost. The item says STOP rather than collapse or add, so it stops here; V-13 records the finding and the three options (keep one row and mark the hour partial, add a disambiguating key column, or sum — the last forbidden). An ADR-024 amendment is needed before code changes, and the device observation in V-13 is still `User action required`. **State:** closed 2026-12-20 after the owner decided D-02: the key is the bucket's real start instant, not the wall-clock hour. `HourlyStepsEntity`/`HourlyCaloriesEntity` take `bucket_start_epoch_ms` as primary key with derived `local_date`, `hour` and `utc_offset_seconds`; `HcDurationAggregate` carries the instant and offset; `Migration(2, 3)` rebuilds both tables (non-destructive, not faithful: old rows get offset 0 until a sync rewrites them) with `Migration2To3Test`; the DAO orders by instant; `HourlyDayWriterDstTest` asserts 25 rows on 2026-10-25, 23 on 2026-03-29, two hour-2 rows one real hour apart, a daily total equal to the sum of buckets, the same for calories, and a westbound Madrid-to-Canaries day. The steps chart is positional over real buckets and disambiguates a repeated hour (`02:00-03:00 (2nd)`). Mutation-checked: restoring `(local_date, hour)` fails 2 tests. ADR-024 amended and V-13 closed. **Corrected after the audit:** `MIGRATION_2_3` packed the key by hand as `day * 1_000_000 + hour * 100_000`, so 21st 10h and 22nd 00h landed on the same integer and an upgrade from any schema-2 device with hourly rows aborted on the new primary key; it now derives the instant with `strftime` (`Migration2To3Test` seeds that exact pair).

### 11.2 Steps

- [x] **P11-09** Steps list (`steps`): one clickable card per day with a `daily_steps` row, newest first, `Today`/`Yesterday`/`WEEKDAY DAY MON`, unit per Q13, opening `steps/{date}`. *(added 2026-12-19)* Window per Q7. **Done when:** the window boundary is tested on both sides, a real zero is `0`, and the refresh button issues exactly one `SyncTrigger.MANUAL` per click. **State:** closed 2026-12-20. `ListWindows` (Q7: steps 365, calories 30) and `ObserveStepsListUseCase` on the shared `typeCardFlow`, so the list carries the same phase and freshness as the card; `StepsListMapper` owns the label rule (today/yesterday words, else the uppercased list-day label) and the number format; `StepsListScreen` renders all five `MetricsUiState` states with the shared chrome, the disabled AI pill, one unit on the header (Q13=A) and a chevron per row. Tags `steps.list.row.<date>`, `steps.list.value`, `steps.list.chevron`, `steps.list.refresh`. Twelve domain tests (5 `ListWindowsTest`, 7 use case), 6 mapper, 10 screen and 1 font-scale; mutation-checked by widening the window and by swapping the today/yesterday rule. `init` starts no sync; refresh requests exactly one `SyncTrigger.MANUAL`. The list provider lives in a new `MetricsUseCasesModule` because `DomainModule` already sat at detekt's function threshold.
- [x] **P11-10** Steps day detail (`steps/{date}`): total, hourly bars with the cumulative line, the dashed total line and the legend, and the peak hour and value. *(added 2026-12-19)* Formulas in `StepsChartMath` (peak ties to the earliest hour, cumulative scale, stop at the current hour for today); no hourly data hides the chart and the peak cards. **Done when:** every figure comes from a tested function and the screen survives 200 % font scale. **State:** closed 2026-12-20. `HourlySteps` model, `StepsRepository.observeDay`/`observeHourlyDay` (DAO query plus the hourly DAO already in place), `ObserveStepsDayUseCase` combining the two Room flows, and `StepsChartMath` with the four formulas: peak (ties to the earliest hour), cumulative carry, the scale that can exceed the daily total, and today's cutoff at the current hour. `StepsDetailMapper` turns the detail into bars, the cumulative line and the formatted peak; `StepsDetailScreen` hides the chart and both peak cards when the day has no hourly rows and keeps the summary. Twelve chart-math tests, 5 use case, 10 mapper, 5 screen. Mutation-checked: reversing the peak tie fails 1, and drawing every hour for today fails 3 across domain and mapper. The previews live in their own file because the screen had reached detekt's per-file function threshold.

### 11.3 Sleep

- [x] **P11-11** Sleep list (`sleep`): seven-day duration chart with average and best, then one card per night and per nap (or per session per Q9), newest end first, opening `sleep/{sessionId}`. *(added 2026-12-19)* Naps excluded from the chart; duration per Q1. **Done when:** a split night yields one card, the average ignores missing dates, and the chart is absent when the week has no night. **State:** closed 2026-12-20. `SleepChartMath` (half-up whole-minute mean, best, seven wake dates), `ObserveSleepListUseCase` on `typeCardFlow` over the `[Q7]` 365-day window, `SleepListMapper`/`SleepListStateMapper`, `SleepListScreen` with the chart, both statistics and one card per recorded session (ADR-026). `SleepDay` gained `sessions` so a card is a real session with its own start, end and offsets, and the assembler fills it; the chart still reads the merged night, so a split night is two cards and one bar. Sixteen tests across the three modules. Mutation-checked: dropping the half-up rounding fails 1 test, and collapsing the cards to one per night fails 2.
- [x] **P11-12** Sleep detail (`sleep/{sessionId}`): proportion bar, night progression with four rows, breakdown with floored percentages of time in bed, and the shared heart-rate card for the interval. *(added 2026-12-19)* Stage mapping exhaustive over `SleepStageType`; `SLEEPING`/`UNKNOWN` per Q10; header date per Q2. **Done when:** both denominators are pinned by tests and a night without stages shows `sleep_no_stages`. **State:** closed 2026-12-20. `SleepStageGroup` in `:core:model` (four groups, no fifth) with `SleepStageGrouping.of` exhaustive over `SleepStageType` and `[Q10]=B`; `SleepDetail` model with a `duration <= inBed` invariant; `SleepDetailMath` keeps the two denominators apart (bar over the groups, percentages over time in bed, floored); `SleepRepository.observeDetail(id)` resolves the merged night that names the session and a nap's own span; `ObserveSleepDetailUseCase`; `SleepDetailMapper`; `SleepDetailScreen` with both states and the no-stages line. Twenty-four tests. Mutation-checked: rounding the percentages fails 2, and mapping SLEEPING to AWAKE fails 2. The heart-rate card of P11-15 is composed for the night's own interval since P11-15 landed.

### 11.4 Exercise, weight and calories

- [x] **P11-13** Exercise list (`exercise`): one clickable card per deduplicated session, newest start first, localised type name, title only when non-blank and different from the type, opening `exercise/{sessionId}`. *(added 2026-12-19)* **Done when:** the raw type code never reaches the screen and the title rule is tested on both sides. **State:** closed 2026-12-20. `ObserveExerciseListUseCase` on `typeCardFlow` over the `[Q7]` 365-day window with newest start first; `ExerciseListMapper` turns the raw code into `ExerciseType` and the title rule hides a blank or type-equal title; `ExerciseListScreen` with one clickable card per session, chevron, and every state. The label table lives once: `ExerciseTypeLabels` is a non-composable port bound in `:app` to `:feature:exercise`'s `exercise_type_*` strings, so `:feature:metrics` declares no duplicate (a second copy would collide in `:app`, which depends on both). Fifteen tests. Mutation-checked: reversing the order fails 1, and dropping the title rule fails 2.
- [x] **P11-14** Exercise detail (`exercise/{sessionId}`): date, type and time block, summary rows, heart-rate card, and origin through `AppLabelRepository`. *(added 2026-12-19)* **Done when:** a deleted id renders the header plus `No records`, and the origin falls back to the package name. **State:** closed 2026-12-20. `ExerciseRepository.observeSession(id)` through the DAO; `ObserveExerciseDetailUseCase` resolving the type label through `ExerciseTypeLabels` and the origin through `AppLabelRepository` (never `PackageManager` in a feature), with a `NO_DATA` phase for a deleted id; `ExerciseDetailMapper` (each timestamp in its own offset, `formatDuration`, four rows); `ExerciseDetailScreen` with the header, the summary, the shared heart-rate card and the origin, plus the missing-id case. `ExerciseDetailRowLabels` is the resource-id port bound in `:app`. Fifteen tests. Mutation-checked: reusing the start offset for the end time fails 1 (the test was added because the first mutation survived), and bypassing the label port fails 1.
- [x] **P11-15** Heart-rate range contract and chart card: `observeRange(start, end)` using detail samples when present and the preferred source's 5-minute buckets otherwise, gaps above 10 minutes, min/avg/max, and the card shared by sleep and exercise detail. *(added 2026-12-19)* The bucket selection is extracted so the retention path and the card share one implementation. **Done when:** the gap and bucket arithmetic have boundary tests, no two origins are summed, and a no-data interval composes no card. **State:** closed 2026-12-20. `HeartRatePoint`/`HeartRateRange` in `:core:model`; `DomainConstants.HEART_RATE_CHART_GAP` (10 min); `HeartRateChartMath` (half-up mean, gap separator) and `PreferredBucketSelection` (per bucket start, rank then name); `HeartRateRepository.observeRange` reading detail samples when present and the shared selection over buckets otherwise, through the new `HeartRateRangeDao`; `ObserveHeartRateRangeUseCase`; `HeartRateCardMapper`/`HeartRateCardBox` with the card absent when there is no range. `HeartRateDayResolver.bucketSummary` now calls the shared selection and its own tests stay green untouched. Nineteen tests. Mutation-checked: dropping the rank fails 2, dropping the name tiebreak fails 1, and an 11-minute gap fails 2.
- [x] **P11-16** Weight list (`weight`): trend chart with three Y labels, dashed latest line, four statistics, and one non-clickable row per entry (no chevron per Q5). *(added 2026-12-19)* X axis per Q6. **Done when:** the axis, the change (including `0.0` for one entry) and the units are tested in both unit systems. **State:** closed 2026-12-20. `WeightChartMath` (`[Q6]=A`: floor(min-1), ceil(max+1), one-decimal midpoint, first-to-last X, latest-minus-oldest change with 0.0 for one entry); `ObserveWeightListUseCase` over `[Q7]` newest first; `WeightListMapper` formatting every figure in the resolved unit system and keeping the signed change; `WeightListScreen` with the trend, the four statistics and clickable rows with a chevron (`[Q5]=B`). `WeightStatLabels` is the resource-id port bound in `:app`. Eighteen tests. Mutation-checked: dropping the axis pad fails 2, and formatting the change unsigned fails 1.
- [x] **P11-17** Calories list (`calories`): one non-clickable card per local clock hour, never per record, main figure per Q3, `--` when the main figure is missing, `23:00–24:00` as the last caption, no chart. *(added 2026-12-19)* **Done when:** an hour with neither figure has no card, the current hour shows its partial value, and the list is formula-tested against the Q3 option. **State:** closed 2026-12-20. `HourlyCalories` model (validated hour and at-least-one-figure invariant), `CaloriesRepository.observeHourly` over the existing `hourly_calories` table, `ObserveCaloriesListUseCase` over the 30-day `[Q7]` window with date-then-hour descending, `CaloriesListMapper` (`[Q3]=A`: total main, active secondary, `--` when the main is absent but the other exists, `23:00–24:00` caption), and `CaloriesListScreen` with static cards and no chart. `CaloriesLabels` is the resource port bound in `:app`. Twenty tests. Mutation-checked: promoting the active value into the main slot fails 1, and reversing the order fails 1.

### 11.5 Navigation

- [x] **P11-18** Routes, dashboard entry points and real-graph tests: `steps`, `steps/{date}`, `sleep`, `sleep/{sessionId}`, `weight`, `calories`, `exercise`, `exercise/{sessionId}`; cards gain `onOpen` and the arrow where the answers allow it (steps hero none, heart rate and weight arrive in 12.6, settings per Q11); back and scroll retention proven through the real `HmApp`. *(added 2026-12-19)* **Done when:** every route in the table is reached and popped in a test, a `Grant access` tap does not open the list, a deleted id shows `No records`, `./gradlew check` and `tools/ci-local.sh` are green, and the owner confirms the entry points on the Pixel. **State:** closed 2026-12-20. `Routes` declares every route and its builders (`stepsDay`, `sleepDetail`, `exerciseDetail` with `Uri.encode`, `parseDate`); `HmApp` split from `Routes`; `metricRoutes` registers the seven screens that exist with their `navArgument`s and `hiltViewModel()`; the three detail ViewModels read their argument from `SavedStateHandle` and a malformed date yields `NoData`; the six cards gained `onOpen` and, through one shared `HmCardHeader`/`hmCardClickable` in `:core:designsystem`, a clickable surface plus the arrow exactly when a destination exists (heart rate stays inert until P11-19); the dashboard passes the five callbacks. `RouteArgsTest` (4), `DetailNavigationTest` (2) and `DetailNavigationHiltTest` (1) cover the builders, the argument delivery with an encoded id, back, and the real graph. Mutation-checked: dropping `Uri.encode` fails 1. A missing `navArgument` does NOT fail at runtime, so the declaration is pinned by `RouteArgsTest` instead of an unreachable assertion.

### 11.6 Two screens the answers added

The owner answered Q4=B and Q5=B: heart rate and weight get screens the requirement never designed. Both were described element by element and approved in the session of 2026-12-19; the record is `docs/tasks/mockup-screens-decisions.md`.

- [x] **P11-19** Heart-rate list (`heartrate`) and day detail (`heartrate/{date}`): one card per day with the stored daily summary (average, range, sample count, resting, delivered by P5-14/ADR-027), and a detail with the shared range chart and its min/average/max. *(added 2026-12-19, Q4=B)* Makes the dashboard card clickable. **Done when:** the day boundaries hold on a 23/25-hour day, a day with no samples has no card, and no summary is computed in the UI. **State:** closed 2026-12-20. `ObserveHeartRateListUseCase` over the 365-day window with newest first and a zero-sample day excluded; `ObserveHeartRateDayUseCase` and `HeartRateDay` (summary + the P11-15 range for the whole local day, DST included); `HeartRateListMapper`/`HeartRateDayMapper` reusing the existing `heart_range` copy; `HeartRateListScreen` (four lines, chevron) and `HeartRateDayScreen` (hero, the shared card, `hr_no_samples` when the day has no points); the heart-rate card now opens the list; `HeartRateListLabels` bound in `:app`; the three heart-rate providers moved to `HeartRateUseCasesModule` because the metrics module reached detekt's threshold. Fourteen tests. Mutation-checked: keeping zero-sample days fails 1, and starting the range at 01:00 fails 2. The resting line is mapped but absent while P5-14 has not landed, pinned by a test. **Resting line, 2026-12-22:** the day detail now shows the resting value and no longer calls a resting-only day empty, so the list card and the detail agree.
- [x] **P11-20** Weight entry detail (`weight/{weightId}`): header, hero with the signed change against the previous entry, trend chart with the dashed line at that value, and the four label/value rows including the origin app. *(added 2026-12-19, Q5=B)* Reuses P11-16's chart math; makes the list rows clickable. **Done when:** the change is against the previous entry, the chart is absent with a single point, a deleted id keeps the header, and imperial units work. **State:** closed 2026-12-20. `WeightDao.observeEntry(id)` and `observePreviousBefore(timeEpochMs)` (strictly before, duplicates ignored); `WeightRepository` gains both members; `ObserveWeightDetailUseCase` and `WeightDetail` (entry, previous entry, the 365-day trend, the source label); `WeightDetailMapper` reusing P11-16's `WeightChartMath.axis`, with the dashed line at this entry and no chart for one dot; `WeightDetailScreen` with the hero, the change, the trend and the four rows; the weight row now opens `weight/{weightId}`; `WeightDetailLabels` bound in `:app`. Twenty tests across database, domain, feature and navigation. Mutation-checked: drawing the chart with one point fails 1, and `<=` instead of `<` in the previous query fails 3.

**Done when:** all eleven screens exist (six lists, five details) with every element, state and formula tested, the hourly tables survive the migration and a DST day, and `docs/tasks/P11.md`'s acceptance lines are true.

---

## Phase 12. Material 3 alignment (P1)

*(added 2026-12-24)* Specs: `docs/tasks/P12.md`; the design is `docs/DESIGN.md` §11 and the sections it cites. This section sits before phase 21 on purpose: the UI pass lands before the build is handed to contacts. No item changes business logic, navigation routes, ViewModels or state contracts.

### 12.1 Material 3 pass

- [x] **P12-01** Theme: every `ColorScheme` role, typography and shapes of DESIGN §3.7-3.8, dynamic colour on the `primary` family, `Dp` spacing tokens, and extended colours that follow `HmTheme(darkTheme)`. **Done when:** tests prove no role keeps the library default and the accents follow `darkTheme` in both values, and the contrast tests stay green. **State:** closed 2026-12-24. `HmColorRoles` assigns all 48 colour roles, `HmType.typography()` all fifteen type roles and `HmShapes` the five shape roles; `HmThemeRolesTest` pins each role against the design token written out by hand and against the Material defaults, `withDynamic` replaces only the seven roles §3.7 names, `LocalHmExtendedColors` carries `warning` and the six accents from the `darkTheme` argument, and `HmSpacing`/`HmShape` are `Dp` values so nothing converts at a call site.
- [x] **P12-02** One `HmCard` for dashboard, lists and details (DESIGN §3.9). **Done when:** all six dashboard cards and the metrics cards use it, clickable cards use `Card(onClick)`, the heart rate card shows the arrow, inert cards expose no click action, and the existing test tags still pass. **State:** closed 2026-12-24. `HmCard` is the overload pair of Material `Card`, so a clickable card is one node with one click action and an inert one with none (`HmCardTest` counts `SemanticsActions.OnClick` over the unmerged tree); the steps hero, the five dashboard cards, `MetricsCard`/`MetricsStaticCard` and the revocation prompt render it, `HmCardCaption`/`HmCardHeader` moved into `HmCard.kt`, the heart rate card gained its arrow (`HeartRateCardOpenTest`, red before the change), and the local `hmCardClickable` modifier and the `Surface` wrappers were deleted.
- [x] **P12-03** Dashboard: the DESIGN §9 grid, banner cards, stale data in the warning colour, and a content description for the weekly steps chart. **Done when:** tests cover two and three columns and the 720 dp maximum, and each banner kind renders its icon. **State:** closed 2026-12-24. `DashboardGridPolicy` turns the measured width into two columns below 600 dp, three from 600 dp and a 720 dp cap from 840 dp; `DashboardGridTest` pins the two layouts and the centred cap, `DashboardBannerTone` makes stale a warning rather than an error, `DashboardBannerRow` moved to its own file with `ic_error`/`ic_info`/`ic_warning` per kind and the measured `onWarning`/`warning` pair, and `WeekChart` now carries a spoken description built from resources in both languages.
- [x] **P12-04** Lists and details: a shared `Scaffold`, the same no-data, permission and failure states everywhere, filled skeleton bars, and a readable AI pill. **Done when:** no screen draws default black content in dark theme and each state has a test. **State:** closed 2026-12-24. `MetricsScreen` is a `Scaffold` with the design background and content colour, and its insets arrive as `contentPadding`; `MetricsScaffoldEverywhereTest` renders one state of all eleven screens in the dark theme and asserts the frame, and the skeleton bars are filled with `outline`, the AI pill draws `onSurfaceVariant` on `surface` at full opacity, and the stale line uses `warning` — all pinned as pure functions in `MetricsTones` because a Robolectric capture comes back transparent.
- [x] **P12-05** Settings: `ListItem` rows, section headings, list margins as `contentPadding`, 48 dp choice rows, arrow icons for source priority, and the revocation prompt as `HmCard`. **Done when:** choice rows expose `Role.RadioButton` and the existing settings tests pass. **State:** closed 2026-12-24. Every row is a `ListItem`-style row with a heading-marked section header in the eyebrow style, the screen margins are `contentPadding` (the list now spans the window), choice rows are `selectable(role = Role.RadioButton)` over the full width with a 48 dp minimum, source priority keeps its arrow labels, and the revocation prompt is an inert `HmCard`; `SettingsChoiceRowsTest` asserts the role, the height, the full-width list and the inert prompt.
- [x] **P12-06** Onboarding: the button layout of DESIGN §6.1, cards for background and history, and `ic_check` for granted types. **Done when:** each screen has one filled button and the actions stay reachable at 200 % font scale. **State:** closed 2026-12-24. Availability, permissions, rationale and the background step each draw exactly one filled button (`onboarding.primary`), the second path outlined or tonal as §6.1 says; the background and history options are `HmCard`s, a granted type shows the vendored `ic_check` instead of a text tick, and `OnboardingActionsTest` counts the filled buttons per screen, checks the granted icon and reaches the primary action at 200 % font scale.
- [x] **P12-08** *(split out of P12-03, added 2026-12-24)* The dashboard header, the freshness line and the banners share the grid's 720 dp column. **Why:** found on the emulator at 960 dp after P12-03 landed — the grid was capped and centred, the header was not, so the title began 104 dp to the left of the first card. **Done when:** the header and the first card share a left edge at every width, and a test pins the gutter. **State:** closed 2026-12-24. `DashboardGridPolicy.contentPadding(width)` returns the cap's gutter (never below the 16 dp margin) and the header block reads it from its own `BoxWithConstraints`; `DashboardGridPolicyTest` pins 16 dp to 840 dp and the widening gutter above it.
- [x] **P12-07** Edge-to-edge: remove the global `safeDrawingPadding` and apply insets per screen (DESIGN §3.9). **Done when:** tests or emulator captures show every screen, the standalone rationale included, clear of the system bars with its last item reachable, in light and dark. **State:** closed 2026-12-24. `MainActivity` applies no padding; `EdgeToEdgeContent` is a wrapper node that applies `WindowInsets.safeDrawing` and carries the `edge_to_edge.inset` tag, and the dashboard, the metrics frame, settings and the four onboarding screens (the standalone rationale included) wrap themselves in it. A wrapper rather than a modifier on each screen's root because two `testTag`s on one node silently keep only the first; `EdgeToEdgeInsetsTest` renders seven screens and asserts the wrapper is there.

---

## Phase 13. Warm visual language (P1)

*(added 2026-12-24)* Specs: `docs/tasks/P13.md`; the design is `docs/DESIGN.md` §3, §5, §6, §12 and §13; the decision is ADR-029. Like phase 12 it sits before phase 21 so the build handed to contacts carries it. No item changes navigation routes, use cases, repositories or the schema.

### 13.0 Design

- [x] **P13-00** Design contract for the Stitch reference: tokens with measured contrast, components, screens, charts, ADR-029 and task specs. **Done when:** every visual value an implementer needs is written in `docs/`, with no dependency on the untracked reference files. **State:** closed 2026-12-24 with this document set.

### 13.1 Implementation

- [x] **P13-01** Theme: palette, static gold `primary`, serif figures, shapes, spacing and sleep-stage colours (DESIGN §3). **State:** closed 2026-12-24. Every §3.1-§3.5 value is pinned in `HmTokensTest`, `HmContrastTest` measures the §3.2.1 pairs including the hero wash, and the four stage shades live in the extended colours beside the gold eyebrow and the dark flag.
- [x] **P13-02** Shared components: screen header, round icon button, card border variants, hero card, icon badge, legend and statistic blocks (DESIGN §3.9). **State:** closed 2026-12-24. `HmScreenHeader` keeps the title on its own row (QA-015), `HmRoundIconButton`'s disabled state exposes no click action, `HmHeroCard` paints the 8 % wash, `HmCard` gained `ACCENT`/`NEUTRAL`, and `HmEyebrow`, `HmIconBadge`, `HmStat` and `HmLegend` carry the rest.
- [x] **P13-03** Chart primitives (DESIGN §12), including the fix for the flat cumulative line in the steps day detail. **State:** closed 2026-12-24. `ChartGeometry` holds the arithmetic as pure functions; the three primitives carry the hourly, labeled-bar and trend charts; `StepsDayCumulativeRegressionTest` fails if the step total is passed as the line's `yMax`.
- [x] **P13-04** Dashboard: header actions, hero card, grid cards and type icons (DESIGN §5). **State:** closed 2026-12-24. One `HmScreenHeader`, the hero as `HmHeroCard`, the five grid cards with their badges and arrows, the eyebrow renamed `My health today`, and the seven Material Symbols vectors the cards need.
- [x] **P13-05** The six list screens (DESIGN §6.3). **State:** closed 2026-12-24. `MetricsListRow` is the one row; the frame is the shared header with a round refresh; every list carries the disabled pill; the sleep chart has seven slots and the weight trend its points.
- [x] **P13-06** The five detail screens (DESIGN §6.3). **State:** closed 2026-12-24. Heroes, section eyebrows, the unboxed exercise block and the two peak cards; the sleep stages take `HmStageColors` through an exhaustive pure function; the two old chart primitives are deleted.
- [x] **P13-07** Settings and onboarding (DESIGN §6.1, §6.2). **State:** closed 2026-12-24. Settings has the round back button that pops the back stack, one neutral card per section under its eyebrow; onboarding permission rows lead with the type badge.
- [~] **P13-08** Visual verification on emulator and device, light and dark, 100 % and 200 % font scale. **User action required** for the device. **State:** the emulator pass is recorded in `docs/VERIFICATION_LOG.md` (every screen, four combinations, one seeded steps day, the serif zero read as a zero); the owner's device pass and acceptance are what remain.

**Done when:** every screen matches DESIGN in both themes, `./gradlew check` and `tools/ci-local.sh` are green, and the owner accepts the result on the device.

---

## Phase 14. Fast first sync, full history on demand, newest first

From the owner's manual review of 2026-12-26 (ADR-030). Full specs: `docs/tasks/P14.md`; executor prompt: `docs/tasks/P14-prompt.md`. P14-01..P14-09 are sub-phase 14.1 (one branch, one PR).

- [x] **P14-01** Accept ADR-030 (**owner**) and record the decision in the ADR index, the definition and the Q7 answers. **Done when:** the four documents agree and `verifyProjectRules` is green.
- [x] **P14-02** Steps list newest first: it shows the oldest day at the top today. **Done when:** each of the five sorted lists has a test that fails without its sort.
- [x] **P14-03** Calories list ordered by instant with a unique key per bucket, so a repeated local hour cannot crash the list. **Done when:** both tests pass.
- [x] **P14-04** `FullHistoryStore`: the per-type full-history flag, cleared by the wipe and by deleting a type. **Done when:** its five tests pass.
- [x] **P14-05** The automatic import and the hourly backfill cover 30 days. **Done when:** every syncer reads `HistoryWindowPolicy` and an install that already holds a year keeps it.
- [x] **P14-06** Each 7-day block is aggregated or resolved before the next is read, in all six syncers. **Done when:** the six ordering tests pass.
- [x] **P14-07** `HistoryRepository`: flags a type and imports its full range in the application scope. **Done when:** its six tests pass.
- [x] **P14-08** The six lists request their full history when opened; the calories list reads 365 days. **Done when:** the request is never made from `init` and every list route makes it.
- [x] **P14-09** Lists show "Loading history: X of Y weeks" while their type imports. **Done when:** the caption appears with progress and only then.
- [ ] **P14-10** Device check V-15 (**owner**): timings of the first sync, the background load, ordering. **Done when:** the observations are recorded and accepted.

---

## Phase 15. Today first, load on demand, background freshness (P1)

*(added 2026-12-27)* From the owner's manual review of 2026-12-27: opening the app takes too long to bring Health Connect up to date. Specs: `docs/tasks/P15.md` (decisions D1-D7, answered by the owner on 2026-12-27, and step-level specs); executor prompt: `docs/tasks/P15-prompt.md`. The items replace parts of ADR-006 and ADR-030, so **no code starts before the owner accepts ADR-031 and ADR-032** (P15-01).

### 15.1 Decisions and background sync

- [x] **P15-01** ADR-031 (today first, previous 30 days once a day, 4-hour default) and ADR-032 (history on demand, no history-range setting), and the document sync. **Done when:** both ADRs are `Accepted` with the owner's sentence and the documents agree. *Accepted 2026-12-27 by the owner: "I accept ADR-031 and ADR-032 as written".*
- [x] **P15-02** The periodic sync runs every **4 hours** by default (1 hour today); the user can still change it in Settings. A frequency the user already chose is kept. **Done when:** a new install schedules 4 hours and a stored choice is unchanged.
- [x] **P15-03** With the app closed and the background read permission granted, the periodic sync stores new Health Connect data in Room. **Done when:** a worker test proves the write (the device observation is part of P15-10).

### 15.2 Today first

- [x] **P15-04** Opening the app shows what Room holds at once, regardless of any Health Connect read. **Done when:** tests prove it for a list and for the dashboard while a sync is held.
- [x] **P15-05** Every run starts by reading **today** for every permitted type, before any older day, without moving changes tokens or import cursors. No preemption of a run already in flight. **Done when:** a test proves the order and that the token and cursor are untouched.
- [x] **P15-06** After the normal sync, the **previous 30 days, today excluded,** are re-read at most once per local day and type. **Done when:** the window, the once-a-day rule, the retry after a failure and idempotence are proven by test.

### 15.3 Lists load more on demand

- [x] **P15-07** The six lists show 30 days by default (or the depth already loaded), newest first; opening a list imports nothing; the Settings "history range" option is removed. **Done when:** each list is tested on both sides of the window and the option is gone.
- [x] **P15-08** A "Load more" button is the last item of each list: first press 90 days, second press 365 days, for that type only, then no button. While loading, a spinner replaces it and the list stays at the bottom; the loaded depth survives restarts. **Done when:** button, spinner, appended order, retry after failure and type isolation are tested.
- [x] **P15-09** Without the history permission the button requests it; if denied, the button disappears. **Done when:** tests cover granted, denied and granted later from settings.
- [ ] **P15-10** Device check (**owner**), script in `docs/tasks/P15.md`. **Done when:** the observations are recorded in `docs/VERIFICATION_LOG.md` and accepted.

---

## Phase 16. Owner decisions of 2026-12-29: correctness, module layout and honest states (P1)

*(added 2026-12-29)* The owner answered the open decisions D01-D18, N01 and N02 left by the analysis run
`20261228T161529Z`. The full record, the evidence and the step-by-step instructions are in
`docs/tasks/P16.md`; read its sections 0 and 1 before any item. It runs before the Play release so the build
handed to contacts carries it. One branch and one pull request per sub-phase, one commit per item, in the
order listed. A sub-phase starts only when the previous one is merged.

### 16.1 Delivery, documents, sync engine and data

- [x] **P16-01** (D14) *(delivered by pull request #188, 2026-12-29)* Open one pull request for the 16 fix commits of run `20261228T161529Z`, keeping them separate. **Done when:** the pull request is merged by the owner and `main` holds the 16 commits.
- [x] **P16-02** (D01, D10, D15) Write ADR-033 (heart-rate chunked transactions, token after the page) and ADR-034 (lists and details per type module, shared `:core:ui`). **Done when:** both exist, the ADR index, the definition's decision log and `AGENTS.md` principle 3 agree, and the owner accepts them by merging sub-phase 16.1.
- [x] **P16-03** (D11, D16, D17) Fix the documentation contradictions: 4-hour default, history on demand, `UPDATE` policy, `connect-testing` alpha03. **Done when:** the greps in the spec return nothing. **State:** delivered by commit `61d046aa` on 2026-12-29; only this row's checkbox was left behind. Re-verified 2026-12-30: the triggers table says `UPDATE policy` every 4 hours (ADR-031), frequency No. 6 and history No. 9 carry their amendment notes, ADR-006 records the UPDATE policy and its partial supersession, and the only `alpha04` left under `docs/` is the definition's explanatory parenthetical plus the ADR-023/VERSIONS/task-spec history the spec allows.
- [x] **P16-04** (D18a) Delete the unused retry abstractions and their tests. **Done when:** neither `RetryPolicy`, `AttemptCounter` nor `isRetryable` exists in any module. **State:** delivered by commit `843c537d` on 2026-12-29; only this row's checkbox was left behind. Re-verified 2026-12-30: `grep -rnE 'RetryPolicy|AttemptCounter|isRetryable|BackoffSchedule' --include='*.kt' app core feature` returns nothing, `SYNC_ENGINE.md` keeps WorkManager's retry and `SYNC_MAX_RETRIES`, and `SYNC_MAX_RETRIES` still exists in `DomainConstants`.
- [x] **P16-05** (D07) Make the history `loading` set atomic. **Done when:** the concurrency test passes and fails on the old code.
- [x] **P16-06** (D06) The periodic worker does not sync without the background read permission. **Done when:** the worker returns success and no sync is run when the grant or the feature is missing.
- [x] **P16-07** (D08) A failed v1 cleanup no longer blocks the periodic sync once the v1 work is cancelled and the v1 database is gone. **Done when:** the four cleanup outcomes are tested.
- [x] **P16-08** (D04) The dashboard age is the oldest successful sync among permitted types. **Done when:** a type 48 hours behind shows the stale warning and a type without permission does not count.
- [x] **P16-09** (D03) Heart-rate retention finds the last whole day in the device zone. **Done when:** the `America/Los_Angeles` test keeps 60/90/120.
- [x] **P16-10** (D01) Apply a heart-rate page in transactions of at most 50 series, without losing late samples. **Done when:** the chunking tests pass and applying a page twice leaves the same database.
- [x] **P16-11** (D02) A deletion or edit that touches a condensed day re-reads that day and replaces its buckets. **Done when:** a deleted series stops counting, and without the history permission the summary is kept.

### 16.2 Module layout

- [x] **P16-12** (D15) Create `:core:ui` and move the shared list and detail components into it. **Done when:** `./gradlew check` passes with the module in the allow-list, CI and `tools/ci-local.sh`.
- [x] **P16-13** (D15) Move the steps list and detail to `:feature:steps`. **Done when:** their tests run in that module.
- [x] **P16-14** (D15) Move the sleep list and detail to `:feature:sleep`. **Done when:** their tests run in that module.
- [x] **P16-15** (D15) Move the exercise list and detail to `:feature:exercise`. **Done when:** their tests run in that module.
- [x] **P16-16** (D15) Move the weight list and detail to `:feature:weight`. **Done when:** their tests run in that module.
- [x] **P16-17** (D15) Move the heart-rate list and day detail to `:feature:heartrate`. **Done when:** their tests run in that module.
- [x] **P16-18** (D15) Move the calories list to `:feature:calories` and delete `:feature:metrics`. **Done when:** no file or build script names `:feature:metrics` outside history documents.
- [x] **P16-19** (D15) One dashboard card ViewModel per type module; remove the single one in `:app`. **Done when:** `DashboardCardsViewModel` no longer exists and the dashboard tests pass.

### 16.3 What the user sees

- [x] **P16-20** (D05) The heart-rate chart of a sleep or exercise session shows the record's clock. **Done when:** the +09:00 test shows the same hours in chart and header.
- [x] **P16-21** (D13) Translate the heart-rate chart description and the repeated-hour marker. **Done when:** no production string is built in English in code.
- [x] **P16-22** (D09) All six dashboard cards with nothing saved show "Importing week N of M" and a bar. **Done when:** one test per card passes.
- [x] **P16-23** (N01) The six lists show the sync indicator while a sync runs. **Done when:** a test composing each real route fails without the wiring.
- [x] **P16-24** (N02) Each list shows the age of its own type, with the dashboard's text and 24-hour warning. **Done when:** one test per list covers fresh and stale.
- [x] **P16-25** (D12) Lists and cards tell "not synced yet" and "failed" apart from "no records". **Done when:** the mapping table is tested for lists and cards.
- [x] **P16-26** (D12) The five detail screens show missing permission and failure. **Done when:** each detail ViewModel has both tests.
- [x] **P16-27** (D18b) The degraded-mode notice is a fixed line by the freshness line, not a banner. **Done when:** it stays visible with an error and a stale banner on screen.
- [~] **P16-28** (**owner**) Device check of this phase and publication of the corrected privacy policy. **Agent part done 2026-12-29:** the two owner actions are in `docs/user_actions.md` §15 (the five device observations of `docs/tasks/P16.md`, and republishing `docs/PRIVACY_POLICY.md` after P16-11 changed it). **Waiting on you:** the device run and the live page. **Done when:** the observations are recorded in `docs/VERIFICATION_LOG.md` and accepted.

**Done when:** P16-01..P16-28 are done and the owner has accepted ADR-033 and ADR-034.

---

## Phase 17. Quiet refresh while Room data is recent (P1)

**Goal:** keep the existing sync process and show cached Room data immediately, while hiding every in-progress
sync visual on a surface whose cached data was successfully refreshed less than seven elapsed days ago.
Use the strict seven-day boundary: exactly seven days is stale for this presentation rule. A missing cache or
successful-sync timestamp keeps the existing visible initial/running behavior. Errors remain visible. The
sync engine, triggers, configured intervals and Room write behavior do not change. The full executable
specification is `docs/tasks/P17.md`.

- [x] **P17-01** Hide running-sync presentation for recent cached Room data across the dashboard, all six type lists and existing detail screens. **Closed 2026-12-30.** `QuietRefreshPolicy` (`:core:domain`) is the single rule: `showRunning(status, SurfaceCache, clock)` is true only for `SyncStatus.Running` when the persisted `lastSuccessAt` is missing or `now - lastSuccessAt >= 7` days (strict; a future timestamp is recent). The dashboard derives its cache from `QuietRefreshPolicy.dashboardCache(typeStates, grantedTypes)` — cached only when every permitted, non-permission-missing type has a success, timestamped by the oldest — and every type list passes its own type's cached result (`MetricsUiState.hasCachedContent`) with its own timestamp through `LoadOlderDeps.running(type, cached)`. The five detail screens render no running visual at all, pinned by `DetailNoRunningVisualTest`. 16 domain boundary tests, dashboard ViewModel and screen tests, per-type route tests (6 × under/exactly 7 days and no-cache), a one-run navigation test and an error-with-cache test. Mutation-checked twice: `<=` for `<` fails the exact-7-day test, and ignoring the type's cache in the steps route fails three route tests. `./gradlew check`, all twelve local CI jobs and the PR gate on the final commit; device verification is the owner's, per `docs/tasks/P17.md`. **Done when:** domain boundary and real-route UI tests cover no cache, null timestamp, just under seven days, exactly seven days, older data, future timestamp, mixed dashboard type ages, per-type isolation, errors, successful Room refresh and navigation during one run; mutation checks prove the strict boundary and route wiring; `./gradlew check`, all twelve local CI jobs and the PR gate pass; definition/design/task documentation agrees.

- [x] **P17-02** Show the sync the user asked for. *(added 2026-12-30, owner decision; closed 2026-12-30)* Automatic syncs keep the P17-01 rule; a sync started from any sync control is always shown, also when it joins an automatic run, on every surface including details and Settings. `SyncStatus.Running.userRequested` is process-wide; `SyncCoordinator.sync` takes the flag from the caller (repository `MANUAL` calls mark it, history's "Load more" and the automatic triggers do not); `QuietRefreshPolicy.showRunning` is `Running && (userRequested || !recent)`. The five detail screens gained the shared progress line; Settings "Sync now" stays enabled during a hidden automatic run and a tap joins it. Spec: `docs/tasks/P17.md`. **Done when:** with recent cached data, opening the app shows no running visual anywhere and every sync control shows it; local CI and the PR gate pass. Verified: `./gradlew check`, twelve local CI jobs, PR gate; mutation checks on the join upgrade and the policy.

**Done when:** P17-01 and P17-02 are merged and their required local verification is green. Owner device verification is recorded separately and is not a hidden code-completion prerequisite.

---

## Phase 18. Material 3 Expressive: design tokens and navigation transitions (P1)

*(added 2026-12-30)* **Goal:** refine the design with Material 3 Expressive, keeping the warm palette, and make navigation fluid and organic. No data, sync or contract changes; no new dependency; no experimental Expressive API without approval. Starts after P17-02. Spec: `docs/tasks/P18.md`.

### 18.1 Design

- [x] **P18-01** Design revision of `docs/DESIGN.md` (token tables, transition map) and ADR-036, with the APIs verified on the resolved artifacts. **Done when:** the owner has accepted both.

### 18.2 Design tokens

- [x] **P18-02** Expressive motion scheme in `HmTheme`; custom animations read it. **Done when:** tested, and "remove animations" still stops them.
- [x] **P18-03** Ten-step shape scale, spacing and elevation tokens; literals replaced. **Done when:** every remaining literal is listed with its reason.
- [x] **P18-04** The 15 emphasized type styles, defined and applied. **Done when:** no library default remains and 200 % font scale is checked.
- [x] **P18-05** Distinct warm surface tones for hierarchy; card borders removed. **Done when:** every new pair is measured and meets WCAG in both themes.
- [x] **P18-06** Stable Expressive components, connected list groups and the screen layouts of `docs/DESIGN.md` §14. **Done when:** 48 dp targets, tags and semantics hold.

### 18.3 Navigation

- [x] **P18-07** Transitions per route pair (shared axis, fade through, container cross-fade). **Done when:** every pair is tested on the real graph.
- [x] **P18-08** Predictive back. **Done when:** pop transitions follow the gesture and back-stack rules are unchanged.
- [x] **P18-09** Container transforms from dashboard card to list and list row to detail. **Done when:** all six types open and close with it and an off-screen row falls back safely.

### 18.4 Verification

- [ ] **P18-10** Startup goal, accessibility, both themes and the owner's device run. **Agent part done and recorded 2026-12-30** in `docs/VERIFICATION_LOG.md`: all screens of §14.7 at font scale 1.0 and 2.0 in light and dark on `emulator-5554`, which found and fixed a real defect (the steps legend collapsed to a 13 dp column at 200 % and is now a wrapping `FlowRow`), and the three animator scales at 0, where the destination was fully drawn 250 ms after the tap. **Two things block the item, both with evidence.** (1) The baseline profile needs the release keystore: `RELEASE_KEYSTORE_PATH` is empty in `local.properties`, so `:app:packageRelease` fails naming only the four missing keys and both the benchmark and the profile generator stop there; `app/src/main/baselineProfiles` is unchanged. (2) The device checks that a screenshot cannot make — container transforms, the slow back swipe, TalkBack focus, the wallpaper colours, the serif zero and the startup median — are section 16 of `docs/user_actions.md` and are the owner's. **Done when:** the keystore exists, the profile is regenerated, the owner's observations are recorded and accepted.

**Done when:** P18-01..P18-10 are done and the owner has accepted them on a device.

---

## Phase 19. AI analysis (P2)

Formerly `X-03` (SC-84). Specification: `docs/tasks/P19.md`; decisions ADR-037..040 and ADR-042.

### 19.1 Decisions, entry points and domain

- [x] **P19-01** Accept ADR-037..040 and annotate the v1 invariants they replace. **Accepted 2026-12-31** by the merge of PR #206.
- [x] **P19-02** Verify providers, model ids and on-device availability with real calls (V-19..V-22). **Closed 2026-12-31:** OpenAI `gpt-6-luna` and `gemini-3.5-flash-lite` answered; OpenRouter is deferred, no free private model answered. **V-22 was not run:** the owner postponed device testing and assumes on-device support (`docs/VERIFICATION_LOG.md`); P19-19 checks it.
- [x] **P19-03** `AiPill`: analysis and ask labels, optional action.
- [x] **P19-04** Disabled pill on the dashboard and the five details (twelve screens in total). Screenshots on a device are left to P19-19.
- [x] **P19-05** AI models in `:core:model`.
- [x] **P19-06** Payload builder: dashboard and type trends.
- [x] **P19-07** Payload builder: days, sessions and entries.
- [x] **P19-08** Provider, key and consent ports; routing use case.

### 19.2 Providers, consent and report

- [x] **P19-09** Module `:core:ai`, dependencies and `INTERNET`.
- [x] **P19-10** Prompts and payload serialization.
- [x] **P19-11** Gemini, OpenAI and OpenRouter clients. OpenRouter added on 2027-01-01 (V-24), with the paid `deepseek/deepseek-v4.1-flash-1214` (V-25). **Open, owner:** check its reports' quality.
- [x] **P19-12** On-device provider.
- [x] **P19-13** Build-time keys and Hilt wiring.
- [x] **P19-14** Cloud consent storage and Settings section.
- [x] **P19-15** Module `:feature:insights` and report ViewModel.
- [x] **P19-16** Report screen and Markdown subset.

### 19.3 Activation and production readiness

- [x] **P19-17** Navigation and live pills. **State:** the twelve pills open `insights/{kind}?key={key}` on the real graph (`AiEntryPointsNavigationTest`, with an in-memory database because the JVM has no SQLCipher). Not seen on a device: P19-19.
- [~] **P19-18** Privacy policy, Data safety and documents. **State:** texts, Data safety answers and the onboarding claim are updated in the repository. **Open, owner:** publish the policy and resubmit both Play forms (`docs/user_actions.md` item 17); no build with AI analysis is distributed before that.
- [~] **P19-19** Device verification. **State:** the checklist is in `docs/VERIFICATION_LOG.md`; **open, owner:** run it on the phone (`docs/user_actions.md` item 18).
- [x] **P19-20** User-supplied keys; no key in the artifact. **Done:** `EncryptedAiKeyStore` saves each cloud key as AES-256-GCM ciphertext under its own Keystore alias (`healthmanager_ai_keys`) in the settings DataStore, shows only the last four characters, deletes a key or all of them, and reads an unopenable key as absent instead of crashing; Settings gained one masked field per provider; the three `BuildConfig` fields and `BuildConfigAiKeyProvider` are gone, and `verifyProjectRules` fails a build that adds a key field back.
- [~] **P19-21** Compliance gates for production. **Decided 2027-01-02:** the owner accepted the three negative conditions for an owner-only build (ADR-046) and the consequences stay tracked as P19-37, P19-38 and P19-39, which block distribution. **State, 2027-01-02:** all five conditions answered with a source and a date in `docs/PLAY_RELEASE.md` ("External conditions for production"). **Three answers are negative and P19-21 stops on a negative:** (1) the Gemini terms are for developer and business use, not consumer use, and only permit Paid Services for API clients offered in the EEA, Switzerland or the UK, so a per-reader key in a consumer app falls outside them whatever billing the reader enables; (2) Play requires an in-app control to report or flag offensive AI output, and the app has none. **Decided by the owner:** keep the providers as they are while the app is his alone; the three follow-ups below carry the work that a distributed build needs.
- [ ] **P19-37** In-app control to report or flag offensive AI output. **Deferred by ADR-046 (2027-01-02, owner):** an owner-only build needs no reporting control, so it is not built yet, and it **blocks any distribution** — the P21-03 closed testing track included. **Done when:** a report carries a control that records the reader's report without leaving the app, the record is available to the owner and never carries health values, and a test pins that it needs no network.
- [ ] **P19-38** Decide the Gemini provider against its terms. **Deferred by ADR-046 (2027-01-02, owner):** the owner is the only user, so the consumer-use restriction is not engaged by a build nobody else receives; it **blocks any distribution**. **Done when:** the owner chooses between dropping Gemini, distributing only to a closed tester set, and obtaining written clarification from Google; the choice is an ADR and the prompts and Settings follow it.
- [ ] **P19-39** Decide the OpenAI provider with a reader-supplied key. **Deferred by ADR-046 (2027-01-02, owner):** same reasoning as P19-38; its guidance is against asking a reader to paste a key into an app, which an owner-only build does not do to anyone else, and it **blocks any distribution**. **Done when:** the owner chooses between dropping OpenAI, routing it through OpenRouter's documented BYOK, or obtaining written clarification; the choice is an ADR.

### 19.4 Report quality (one-off fourth sub-phase, SC-86)

- [x] **P19-22** Accept ADR-042 and the prompt texts (`docs/tasks/P19-prompts.md`). **Accepted 2027-01-01** by the merge of PR #212.
- [~] **P19-23** Verify how each provider returns structured answers (V-23). **State, 2027-01-02:** the documented half is done — section 14 of `docs/tasks/P19.md` names the field each provider takes and V-23b confirms all four still match what the code sends, with the models existing in today's public lists. **Open, owner:** a fresh call per cloud provider on the current models, and the on-device call with `base-compact.txt` and its token count on a supported phone. One dated run per provider already exists (V-23, 2027-01-01); documentation is not a substitute for it.
- [x] **P19-24** Prompts as replaceable resource files, behaviour unchanged.
- [x] **P19-25** Consent version 2 and privacy policy. **Open, owner:** publish the policy (`docs/user_actions.md` item 17).
- [x] **P19-26** App-computed comparison figures in the payload.
- [x] **P19-27** Structured report model and parser.
- [x] **P19-28** Visual report screen with the app's own figures.
- [x] **P19-29** The new prompts for the twelve screens.
- [~] **P19-30** Quality check on real providers and the phone. **State, 2027-01-02:** the script and its self-test are complete against the contract (parse, lengths, counts, numbers, wording, causal claims, advice with no finding, Spanish diacritics); the 2027-01-01 run covered 26 calls and 23 passed, with the three failures recorded as model behaviour. Today's work closed one real gap in the check itself: the accent pattern missed the diaeresis and the upper-case forms, so a report whose only diacritic was `ü` would have passed as accent-free, and the self-test now pins both directions. **Open, owner:** run it with their keys in Spanish and English, then read the screens on a phone; the phone column is empty.
- [x] **P19-31** Report in the device's default language, with region and script (owner, 2027-01-01).
- [x] **P19-32** Plain-language assessment with advice (ADR-043, owner, 2027-01-01).
- [x] **P19-33** Report layout: the assessment block, then a segmented list.
- [x] **P19-34** The report as a Markdown or PDF file.
- [x] **P19-35** Export button and the system share sheet.
- [~] **P19-36** A report in another language is never shown (ADR-044, owner, 2027-01-01). **Open, owner:** try the on-device model on a supported phone.

**Done when:** every pill opens a report, cloud use needs consent, and no production artifact carries a key.

---

## Phase 20. Brief and detailed AI reports (P2)

Added by the owner on 2027-01-02. Full specification: `docs/tasks/P20.md`; product decision: ADR-045; visual reference and the collapsed/expanded states: `mockups/prototype/2027-01-02_1131/`. This phase improves plain-language usefulness and lets a reader scan the summary first, then expand the AI-written detail. Objective figures and charts stay visible in both states. It does not change the Health Connect data model or persist generated reports.

- [x] **P20-01** Brief and detailed answer contract. **Done when:** `summary` is a required, validated short field separate from the detailed `assessment`; both provider schemas and parser agree; tests cover missing, blank and overlong summaries. **Done:** `AiReportContent.summary` required and non-blank; `AiAnswerSchema` lists it in `required` for strict and non-strict; `AiAnswerParser` returns `null` on a missing, blank or over-200-character summary and never truncates; `output.txt` and `output-compact.txt` ask for it; the language guard judges it; 26 goldens and every construction site updated.
- [x] **P20-02** Plain-language prompt improvements for all 13 screens and compact mode. **Done when:** 26 prompt goldens and the prompt evaluator's self-test pass; all instructions avoid unsupported inferences and advice. **Done:** every screen prompt has a summary step and an assessment step; the shared rules forbid invented certainty, waking-hours claims, "more is better", unsupported advice and population figures outside `reference`; `output-compact.txt` no longer teaches `topic: sleep`; 26 goldens regenerated from the builder; `evaluate-ai-prompts.py --self-test` passes and now checks the summary's presence, length and sentence count.
- [x] **P20-03** Collapsed and expanded AI summary. **Done when:** new reports open with the short AI summary and an accessible expand control; expanding reveals only the detailed assessment/points inside that card; the complete existing `Details` list remains visible and unchanged in both states; export remains available. **Done:** the hero card shows headline and summary with a labelled `Show detailed analysis` / `Show summary only` button (selected/unselected semantics, 48 dp, direction glyph as its own text); only the assessment and the two point sections open; the list below moved to `AiReportDetails.kt` untouched; expansion is saveable, keyed by the report so another report starts collapsed, and never calls the model; previews cover both states in both themes at 200 %.
- [x] **P20-04** Locale and export parity. **Done when:** PDF and Markdown always include the brief summary and full detail in the device language, regardless of UI expansion state. **Done:** `reportDocument` writes the summary before the assessment, so both `MarkdownReport` and `PdfReport` carry it from one document, independent of the screen state; the language guard and the translation prompt keep both fields; tests assert the order and that the detail is never dropped.
- [ ] **P20-05** Provider, device and quality review. **Done when:** invented-data evaluation has a dated result for each screen/provider run and owner-reviewed device results for both report states; failures get a follow-up item before phase closure.
- [x] **P20-06** Visual exports: figures, tables and charts inside the PDF and Markdown files. **Done (merge of #219, 2027-01-02):** `ReportBlock.Bar` and `StackedBar` are built from `AiReportFigures` only; a compared figure draws its difference with the app's sentence under it, an uncompared figure draws none; `Bars` and `Line` draw each point against the highest, `Stages` one stacked bar of the four shares; Markdown uses `█`/`░` cells so no renderer is needed and a screen reader hears the sentence; `PdfReport` keeps `android.graphics.pdf.PdfDocument` with `ReportBars.kt` holding the drawings. **Done when:** both formats draw the app's own figures as a readable table *and* as a drawing/bar representation, the trend charts appear as bars in the PDF and as text bars plus a data table in Markdown, and no number in a file comes from the model.

**Done when:** P20-01..P20-06 are complete, the owner has reviewed the provider outputs and both AI-text states on a device, the existing `Details` list matches current main in both states, both themes and app languages are covered, and exports contain the full report with its figures and charts drawn.

---

## Phase 21. Google Play release (P1)

**Runs after phase 19 (SC-85):** the build handed to contacts carries AI analysis. The declarations and Data safety answers recorded here were made for a manifest without `INTERNET` and must be revalidated after P19-18; no new artifact is uploaded before phase 19 is verified (P19-19).

**Why this phase comes last:** the owner put the screens (phase 11) ahead of the Play handoff on 2026-12-19, so the first build that reaches contacts carries them, and the later phases (12-15) were placed before the release for the same reason.

### 21.1 Play declarations

- [~] **P21-01** Health apps declaration in Play Console, consistent with the manifest permissions. **Drafted and verified locally; the console submission is the owner's.** `tools/check-health-permissions.rb` parses the actual merged release manifest with REXML and prints `health permissions: 10; table differences: none`; it exits 2 when the manifest is missing, proven by moving the file aside. Ten justifications measured at 101–140 chars, all under 500. **A finding the spec did not predict:** the merged manifest carries five non-health permissions, not one — `FOREGROUND_SERVICE`, `WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED` and `ACCESS_NETWORK_STATE` arrive from `androidx.work:work-runtime:2.12.0`. `INTERNET` is absent and there is no network client in the source, but `ACCESS_NETWORK_STATE` is a network permission and must be declared honestly in the Data safety form. Recorded in `PLAY_RELEASE.md` for the owner's review; not decided here.
- [~] **P21-05** Submit the Health apps declaration in Play Console. *(split out of P21-01, which is drafted and verified locally)* The ten-permission table matches the merged manifest (`health permissions: 10; table differences: none`) and every justification is measured at 101–140 chars, under the 500 limit. **Not yet confirmed as submitted:** the owner reported the Data safety form (P21-06) and not this declaration, so it stays `[~]` rather than being closed on an assumption. **Done when:** the console shows the declaration submitted, with its date and status text recorded in `PLAY_RELEASE.md`.
- [x] **P21-02** Data safety form and published privacy policy. **Closed 2026-12-23:** the policy is live and verified, the answer table and its evidence are in `docs/PLAY_RELEASE.md`, the local checks in `docs/VERIFICATION_LOG.md`, and the form was submitted by the owner (P21-06). The `ACCESS_NETWORK_STATE` discrepancy was resolved by describing the permission in the policy rather than stripping it, and `docs/PRIVACY_POLICY.md` was re-verified line by line against the published page.
- [x] **P21-06** Submit Data safety, after settling `ACCESS_NETWORK_STATE`. *(split out of P21-02)* **Submitted 2026-12-23; recorded as submitted by the owner, Google review pending.** The mismatch was settled by option B (the policy names the permission) and Play's own guidance made the collection answer `No`: "Collect" means transmitting data off the device, and a permission without collection is not declared (`answer/10787469`). Evidence for every answer: `INTERNET` absent from the merged release manifest, zero network clients in `app`/`core`/`feature`, a release runtime classpath with no analytics, crash or ads SDK, `health permissions: 10; table differences: none`, and a policy re-verified line by line against the live HTML. Eight-row answer table in `docs/PLAY_RELEASE.md`; local checks in `docs/VERIFICATION_LOG.md` ("P11 data safety").
- [~] **P21-03** Closed testing track with contacts. *(started 2026-12-28: local artifact preparation only)* **Blocked on the upload keystore and on your console actions.** `./gradlew :app:bundleRelease -Phm.release=true -Phm.migrations=true` stops with `Release signing is not configured. Missing keys: RELEASE_KEYSTORE_PATH, RELEASE_KEYSTORE_PASSWORD, RELEASE_KEY_ALIAS, RELEASE_KEY_PASSWORD`; all four `local.properties` slots are blank and no `healthmanager-upload.jks` exists. The release gate cannot run before it, so no signed AAB, hash or baseline-profile inspection exists. **Ready for you:** `tools/inspect-release-aab.rb` reads an artifact's own manifest through `apkanalyzer` and fails on a missing artifact, wrong ids, `INTERNET`, `health.WRITE_*`, a health-permission set difference, or a broken backup attribute, with `--self-test` for the logic; it is proven end to end on the debug APK (`health permissions: 10; health permission differences: none; INTERNET absent`). The checklist, the script's observed output and the English release-note draft are in `docs/PLAY_RELEASE.md` ("Closed testing artifact"). `bundletool` is not installed, so reading the three exclusions out of the AAB's compiled `data_extraction_rules.xml` still needs it. **Done when:** you create the keystore and fill the four slots, the signed gate passes, the script reports PASS on that AAB, and you confirm the upload, submission and track status with dates. It stays `[~]` until then, never `[x]`.

### 21.3 Release checks

- [ ] **P21-09** Close the three ADR-046 gaps before any build reaches another person. **Depends on** P19-37, P19-38 and P19-39. **Done when:** all three are closed, ADR-046 is superseded by the decision that replaces it, and `docs/PLAY_RELEASE.md` no longer lists them as blockers for distribution.
- [ ] **P21-04** Verify the release checklist end to end on the Play track before production promotion. *(added 2026-12-15: the release phase needs a close-out check of its own; the post-MVP X items are not release work)*

**Done when:** The Play declarations are approved and the release is verified.

---

## Deferred after the MVP (P2)

- [ ] **X-00** Write the detailed task spec for an X item (prerequisites, exact contracts, tests, verification) and get the user's review **before** any code. X items are not executable until this is done (SC-40).
- [x] **X-01** Per-type detail screens: 7/30/90 day history with chart and list. **Scope moved:** the list and detail screens are delivered by phase 11 (P11-09..P11-20) without a 7/30/90 selector; this item stays `[ ]` until they are merged and then closes as delivered by that phase, or is re-scoped to the range selector alone. **State:** closed 2026-12-20, delivered by phase 11: six lists (`steps`, `sleep`, `exercise`, `weight`, `calories`, `heartrate`) and five details (`steps/{date}`, `sleep/{sessionId}`, `exercise/{sessionId}`, `heartrate/{date}`, `weight/{weightId}`), all merged. The 7/30/90 selector was explicitly out of scope, so no range control exists and this item does not become one.
- [ ] **X-02** Product questions (sleep enough? moving enough? weight trend?) via personal baseline; no health scores or medical advice.
- [ ] **X-04** Google Play production release.
- [ ] **X-05** Migrate to `connect-client` 1.2.0 once beta/stable.

---

---

## Analysis fixes (2026-12-21)

Fixes from the repository analysis run `20261221T100335Z` (`project_analysis/`, not tracked). One PR per group:
1 data integrity, 2 permissions and errors, 3 build and release, 4 previews and docs. The five REC items of the
analysis are not approved and are not part of this list.

- [x] **FIX-001** [CRITICAL] A per-type delete leaves `hourly_steps` / `hourly_calories` and the one-shot backfill flag behind, so deleted health data stays visible. **Done when:** deleting STEPS or CALORIES empties that type's hourly table, leaves the other type alone, and clears the backfill cursor and done flag (`DataWiperHourlyTest`). **State:** closed 2026-12-21: `TypeWipeDao` gained `clearHourlySteps`/`clearHourlyCalories`, called in the same transaction, and the backfill cursor and flag are reset after it.
- [x] **FIX-002** [HIGH] The heart-rate initial import stores the changes token only after the last block, so an interrupted import that resumes from a new token loses every change made in between. **Done when:** the token is stored before the first block and a resumed import reports no second token request (`HeartRateImportResumeTest`). **State:** closed 2026-12-21: `initialImport` stores the token before the first block and reuses the stored one on resume.
- [x] **FIX-003** [HIGH] A later history grant never imports older data, because only the initial import and the expiry resync read the readable window. **Done when:** a completed import whose stored window is narrower than the current one reopens once, keeps its token, and no import reopens without a wider window (`ReopenImportTest`). **State:** closed 2026-12-21: `SyncStateStore.reopenImportIfWindowWidened` runs at the start of every syncer's `sync`, so a grant or a longer range re-imports the older window once.
- [x] **FIX-004** [HIGH] `POST_NOTIFICATIONS` is declared but never requested, so the 25-day reminder of degraded mode never shows. **Done when:** finishing onboarding without the background permission asks for notifications once and opens the dashboard whatever the answer, and with background granted it opens the dashboard directly. **Verification:** `:app:testDebugUnitTest` and `:app:assembleDebug`; the system dialog needs a device and is not verified here. **State:** closed 2026-12-21: `OnboardingRoute` owns the `RequestPermission` launcher; skip and finish without background both route through it, and both outcomes complete onboarding.
- [x] **FIX-005** [MEDIUM] Health Connect rate limiting is reported as an unexpected error, because the library wraps `ERROR_RATE_LIMIT_EXCEEDED` in a plain `IllegalStateException`. **Done when:** an `IllegalStateException` whose `HealthConnectException` cause carries that code maps to `QuotaExceeded`, and every other one stays `Unexpected` (`SyncExceptionMapperQuotaTest`). **State:** closed 2026-12-21: `SyncExceptionMapper` reads the `HealthConnectException` cause's `errorCode` and maps `ERROR_RATE_LIMIT_EXCEEDED` to `QuotaExceeded`; the code path is unobserved on a device (V-04b).
- [x] **FIX-006** [MEDIUM] The Compose convention plugin adds `ui-test-manifest` as `implementation`, so its exported `ComponentActivity` was merged into every release build. **Done when:** `:app:dependencies --configuration releaseRuntimeClasspath` no longer lists the artifact, the merged release manifest has no such activity, and debug builds keep it via the per-module `debugImplementation`. **Verification:** the dependency report and the merged manifest; no device needed. **State:** closed 2026-12-21: the line is gone from `AndroidComposeConventionPlugin`; release lists no artifact, the merged release manifest has no such activity, and the debug configuration keeps it.
- [x] **POT-001** [POTENTIAL, MEDIUM] `versionCode 1` cannot update a device still carrying the v1 build with `versionCode 2`. **Done when:** the installed code on the device that must upgrade is read first and, only if it is 2 or more, `versionCode` becomes 3. **State:** **confirmed and fixed 2026-12-29** from the v1 source history, which is authoritative and needs no device: the last v1 build declared `versionCode = 2`, `versionName = "1.0.1"` (v1 `app/build.gradle.kts` at `fcc8466`, raised by `99c874ba`), no earlier v1 commit declared more than `1`, and nothing was ever uploaded to Play (D-02), so `2` is the ceiling any device can carry. `versionCode` is now `3` with `versionName = "1.0.0"` (ADR-035, which supersedes ADR-028's starting value but not its deployment policy), and `PackagedVersionCodeTest` pins the floor (red first: `versionCode 1 does not beat the last v1 build (2)`). No v1 APK or AAB exists locally, so a device-run upgrade check remains P10-05's job.
- [x] **FIX-007** [LOW] The hourly backfill catches `IOException` and `SecurityException` but not `RemoteException`, so a binder failure escapes after the engine already succeeded and the run is reported as failed. **Done when:** a `RemoteException` from the steps writer returns `RESUMED_CHUNK` (`HourlyBackfillRemoteTest`). **State:** closed 2026-12-21: `writeChunk` catches `RemoteException` alongside the other two and stops that type with the cursor intact.
- [x] **FIX-008** [LOW] Four composables in `:feature:metrics` — `SleepListScreen`, `HeartRateListScreen`, `HeartRateDayScreen`, `HeartRateCardBox` — were rendered by no `@Preview`, which `AGENTS.md` requires for every composable. **Done when:** each one has a light and a dark preview with static data, `:feature:metrics:testDebugUnitTest detekt spotlessCheck` is green, and no preview touches a ViewModel, DI, Health Connect, Room, WorkManager or the network. **State:** closed 2026-12-21: each of the four has a light and a dark preview built from static data, formatted by Spotless, with detekt and the module's tests green.
- [x] **FIX-009** [LOW] The Play declaration says `READ_RESTING_HEART_RATE` adds the value to the heart-rate card, which is false: `HeartRateDayResolver` writes `restingBpm = null` and `HeartRateApplier` keeps only heart-rate series. **Done when:** `docs/PLAY_RELEASE.md` stops claiming it is displayed and points at BACKLOG P5-14 for the decision. **State:** closed 2026-12-21: the row says the value is not displayed yet and names P5-14 as the decision; the table's preamble records why.

### Second analysis run (2026-12-21, `20261221T154252Z`)

Fixes from the repository analysis run `20261221T154252Z`. One PR per group: 1 sync (FIX-010 to FIX-016 plus POT-002 and POT-003), 2 UI (FIX-017, FIX-018), 3 modules (FIX-019, FIX-020). REC-010 to REC-012 are not approved and are not part of this list. IDs continue from FIX-009.

- [x] **FIX-010** [CRITICAL] A failed manual refresh kills the process: nine metrics ViewModels launched `requestSync` with no catch and the coordinator rethrows. **Done when:** a throwing sync leaves `refresh()` with no escaping exception (`StepsListViewModelRefreshFailureTest`). **State:** closed 2026-12-21: `feature/metrics/ui/ManualSync.kt` swallows everything but `CancellationException`; the banner the coordinator already publishes is the user-visible result.
- [x] **FIX-011** [HIGH] "Grant access" did nothing on the six list screens and the steps detail one, because every route passed `onGrant = {}`. **Done when:** no metric route wires a grant button to an empty lambda (`DetailRoutesGrantTest`). **Verification:** static source guard plus `:app` tests; the system dialog is not driven by a test.
- [x] **FIX-012** [HIGH] A calories token issued for total calories alone was relabelled as covering active calories by a resumed import, so active-calorie changes never arrived. **Done when:** a resume with a new granted class requests a new token (`CaloriesTokenReuseSignatureTest`). **State:** closed 2026-12-21: the stored token is reused only when its class signature matches; otherwise it is reissued and the import restarts. Installs already carrying a wrong signature are not healed (needs a migration nobody asked for).
- [x] **FIX-013** [HIGH] A reopened import stored a block total with no window; if the history window then narrowed, every run failed in `ImportPlanner`. **Done when:** an import reopened and then narrowed still syncs (`ReopenThenNarrowWindowTest`). **State:** closed 2026-12-21: all six syncers reuse a stored total only when the window it belongs to is stored.
- [x] **FIX-014** [MEDIUM] The hourly backfill caught `IOException`, `SecurityException` and `RemoteException` but not the `IllegalStateException` the platform uses for its rate limit. **Done when:** a rate-limited chunk returns `RESUMED_CHUNK` (`HourlyBackfillQuotaTest`).
- [x] **FIX-015** [MEDIUM] A source-priority change skipped days that exist only as 5-minute buckets, because `distinctDates` read `heart_rate_sample` alone. **Done when:** a fully condensed day is listed for recomputation (`CondensedDayPriorityRecomputeTest`).
- [x] **FIX-016** [MEDIUM] A cancelled sync owner left the status on `Running`, keeping the progress line and Settings "Sync now" stuck until the next trigger. **Done when:** cancelling the caller publishes `Idle` (`SyncCoordinatorCancellationStatusTest`).
- [x] **POT-002** [POTENTIAL, MEDIUM] A heart-rate token issued with `RESTING_HEART_RATE` may throw forever once that grant is revoked. **Confirmed on device:** after revoking the resting grant the type came back `permission_missing` with its `last_success_at` frozen at the pre-revoke run. **Done when:** the token is reissued when the covered class is no longer granted (`HeartRateRestingRevokedTest`). **State:** closed 2026-12-22. `HeartRateSyncer.incremental` compares the classes the stored token covers with the classes granted now and throws `TokenExpiredException` when `RESTING_HEART_RATE` left the set, so the existing expiry path reissues the token and resyncs; `HeartRateRestingRevokedTest` covers it and was mutation-checked (removing the guard fails it). Installs already carrying such a token heal on their next run, with no schema change.
- [x] **POT-003** [POTENTIAL, MEDIUM] Resolving a year of dense heart rate loaded every dirty day's samples at once. **Confirmed on device:** a seeded 365-day, 5-second fixture raised the Java heap to 206,736 KB against a 196,608 KB limit and the process died with `OutOfMemoryError`. **Done when:** the same import peaks well below the limit; measured 131,872 KB (67 %) after chunking, no OOM. **State:** closed 2026-12-22. `resolveAndClear` hands the resolver at most `RESOLVE_DAYS_PER_PASS` (30) sorted days per call, then clears every dirty day once; `HeartRateResolveChunksTest` pins 365 days as twelve 30-day passes plus a five-day remainder, with no day dropped, duplicated or reordered, and was mutation-checked (a single 365-day call fails it).
- [x] **FIX-017** [MEDIUM] The permission rationale screen drew its title under the status bar on the path Health Connect opens. **Done when:** the column applies `safeDrawingPadding()` before its own margin.
- [x] **FIX-018** [LOW] Four shared components had no `@Preview`: `HmCardHeader`, `MetricsStaticCard`, `SyncRow`, `WeekChart`. **Done when:** each renders in the preview pane from static data and touches no ViewModel, DI, Room, Health Connect, WorkManager or network.
- [x] **FIX-019** [MEDIUM] `:app` held `PermissionViewModel`, which is permission logic; `:app` should only assemble. **Done when:** the class lives in `:feature:dashboard` and every route imports it from there; `HiltGraphTest` and `:app` tests stay green.
- [x] **FIX-020** [LOW] `steps_unit` was declared in both `:feature:metrics` and `:feature:steps`, so one silently overrode the other at merge. **Done when:** the string has one declaration, in `:core:designsystem`, and all three call sites read it there.
- [x] **POT-004** [POTENTIAL, MEDIUM] `versionCode 1` may not update a phone still carrying a v1 build. **State:** **confirmed and fixed 2026-12-29** together with POT-001 (ADR-035): the v1 source history shows the last build at `versionCode = 2`, so `1` could not have updated it. The app now declares `3`; the phone reading is no longer needed to justify the value, and `docs/user_actions.md` item 8 records what a device reading still tells the upgrade test.

- [x] **QA-001** [HIGH] Exercise type codes did not match the Health Connect SDK: `RUNNING` was 79 and `WALKING` 37, while connect-client 1.1.0 defines 56 and 79 (37 is hiking). A running session read as the generic "Exercise" and a hiking session as "Walking". **Done when:** `ExerciseTypeCodeTest` asserts every enum entry against `ExerciseSessionRecord.EXERCISE_TYPE_*` (red first: `code 56 expected:<RUNNING> but was:<UNKNOWN>`). **State:** closed 2026-12-27; the raw code is what is stored, so no migration. Owner approved the shared-constant change.
- [x] **QA-002** [HIGH] Trend charts drew the Y axis labels upside down: `drawTrendFrame` put `[min, mid, max]` index 0 at the top while the line plots the minimum at the bottom, so every weight and heart-rate value was read inverted. **Done when:** `ChartGeometry.gridlineY` places index 0 on the baseline and `ChartGeometryTest` pins all three. **State:** closed 2026-12-27.
- [x] **QA-008** [MEDIUM] The sleep "Stage proportion" bar was empty: each segment had `weight` and `fillMaxWidth` but no height. **Done when:** `SleepDetailScreenTest` asserts a segment is 14 dp tall. **State:** closed 2026-12-27.
- [x] **QA-009** [LOW] Seven-night chart value labels were drawn over the bars: the label band was reserved (`plot = height - 2 * band`) but the bars were never offset by it. **Done when:** `ChartGeometry.labeledBar` moves the extent below the band and the tallest bar starts at `band`. **State:** closed 2026-12-27.
- [x] **QA-006** [MEDIUM] Periodic background sync was not scheduled after the first onboarding until a process restart: `HealthAccessRepositoryImpl` was unscoped, so `BackgroundSyncController` seeded a copy before the grant and never saw the refresh. **Done when:** the repository is a `@Singleton` (`HealthAccessScopeTest`). **State:** closed 2026-12-27.
- [x] **QA-004** [HIGH] A pending full-history request re-imported data after "Delete all local data": `HistoryRepositoryImpl.request` calls `coordinator.sync` up to three times and the wipe only serialises with the run in flight, and no entry point checked that onboarding was still completed. **Done when:** with `mayRun` false the coordinator reads and writes nothing (`SyncCoordinatorTest`, `HistoryRepositoryImplTest`; mutation check `expected:<0> but was:<3>`). **State:** closed 2026-12-27; `SYNC_ENGINE.md` updated.
- [x] **QA-003** [HIGH] Unlinking did not stop the app reading: on Android 14+ the grants stay effective until the process dies, the `unlinked` flag was per instance and no sync path consulted it. **Done when:** `HealthAccessRepository.isUnlinked` feeds the coordinator's `mayRun` and `HealthAccessRepositoryImplTest` pins both transitions. **State:** closed 2026-12-27; the dialog's promise now holds for the rest of the process.
- [x] **QA-005** [HIGH] "Grant access" silently did nothing once background read was permanently declined, because the card's request bundled background and history with the data types and the system closed the whole request. **Done when:** the card asks for the data types only (`PermissionViewModelRequestTest`). **State:** closed 2026-12-27; owner approved the trade-off (the card no longer offers history access, which keeps its own entry point).
- [x] **QA-010** [LOW] Onboarding permission rows did not refresh on return from settings: the route had no resume hook. **Done when:** `RefreshPermissionsOnResume` re-reads the snapshot on `ON_RESUME` (`OnboardingResumeRefreshTest`, mutation-checked). **State:** closed 2026-12-27.
- [x] **QA-012** [MEDIUM] `:baselineprofile` is a `com.android.test` module, and such a module compiles from `src/main`; its two files (`BaselineProfileGenerator.kt`, `StartupBenchmark.kt`) sat in `src/androidTest`, where nothing looks. Every build was green while `:baselineprofile:compileBenchmarkReleaseKotlin` reported `NO-SOURCE`, so the module could not have run at all and `docs/user_actions.md` named a task that never existed. **Done when:** the files live in `src/main`, CI compiles the module, and `verifyProjectRules` refuses any `com.android.test` module with Kotlin under `src/androidTest`. **State:** closed 2026-12-28; the rule was proven by moving a file back (`baselineprofile/src/androidTest holds Kotlin that com.android.test never compiles`), and the documented command is corrected to `connectedBenchmarkReleaseAndroidTest` plus `collectNonMinifiedReleaseBaselineProfile`.
- [ ] **QA-007, QA-011, QA-016** [OPEN, needs your decision] Three findings from the 2026-12-27 audit are now investigated, each with its own question; none has a diff, because each changes a user-visible rule rather than fixing a bug. **QA-007:** ADR-008/011 promise that a source-priority change recomputes the stored days, and `SourcePriorityRecomputer` does recompute them — but it only rewrites days that already exist, so a day never imported under the new order has nothing to rewrite. **QA-011:** `Formatters` is a `@Singleton` over `Locale.getDefault()`, evaluated when a string is built, so an already-composed screen keeps the old language until it recomposes; nothing observes the configuration. **QA-016:** `DegradedMode.BACKGROUND_PERMISSION_MISSING` always offers "Turn on", and `PermissionState` has no field saying the system will no longer show the dialog, so after a permanent denial the button cannot do anything. **State:** no diff offered until the owner chooses a rule (see `docs/INCIDENTS.md` for why an unrequested behavioural change is not acceptable here). Four findings from the 2026-12-27 audit need an investigation or a decision first: aggregate staleness after a Health Connect priority change (which days, which trigger, ADR), locale formatting after a live language change, crashed instrumentation runs in modules with no test sources, and the background banner after a permanent denial. No diff is offered for them.

### Third analysis run (2026-12-27, `20261227T170722Z`)

Fixes from the repository analysis run `20261227T170722Z` on `90853646`. One PR for the whole list.
REC-001 to REC-005 are not approved and are marked SKIPPED. IDs continue per type from the previous runs.

- [x] **FIX-021** [HIGH] Heart rate dropped every sample older than the 30-day cutoff whose series start day already had any bucket, even when that sample was never counted: backdated data from a second app never reached the summary. **Done when:** a late sample for a slot with no bucket becomes its own per-origin bucket once, the day is dirty, and no detail sample is stored (`HeartRateApplierTest`; red first `expected:<[1, 1]> but was:<[1]>`). **State:** closed 2026-12-27; `SYNC_ENGINE.md` rule 5 records the rule. A late sample for a slot that already has a bucket for its origin is still dropped as counted.
- [x] **FIX-022** [HIGH] Exercise dedup ignored the type, so a real workout of another type recorded by a second app and overlapping by half was hidden. **Done when:** the candidate query selects `exercise_type` and only equal or generic types are deduped (`ExerciseDuplicateResolverTest`, red first `expected to be null but was:<"a">`). **State:** closed 2026-12-27; a Room projection change only, no schema change.
- [x] **FIX-023** [HIGH] The sleep detail derived its duration only from stage segments, so a night or nap without stages read 0 min. **Done when:** a stage-less session contributes its whole span (`SleepRepositoryImplTest`, red first `expected:<PT8H> but was:<PT0S>`). **State:** closed 2026-12-27.
- [x] **FIX-024** [HIGH] A date with several nights kept the one ending latest, so a short early-morning session replaced the main night on the card, the chart and the averages. **Done when:** the night chosen is the one longest in bed (`SleepAssemblerTest`, red first `expected:<[long]> but was:<[short]>`). **State:** closed 2026-12-27.
- [x] **FIX-025** [HIGH] `STAGE_TYPE_AWAKE_IN_BED` mapped to `UNKNOWN`, so time awake in bed counted as light sleep on the detail screen. **Done when:** the stage keeps its type (`SleepMapperTest`, red first `expected:<AWAKE_IN_BED> but was:<UNKNOWN>`). **State:** closed 2026-12-27; rows already stored keep `UNKNOWN` until their session is read again.
- [x] **FIX-026** [HIGH] The degraded-mode banner's "Turn on" launched `allPermissions()`, which never asks for background reads, so background sync could not be enabled from the app. **Done when:** the banner requests the background permission alone (`PermissionViewModelRequestTest`, red first as a compile error). **State:** closed 2026-12-27; after a permanent denial the system may not show the dialog and Health Connect settings remain the fallback.
- [x] **FIX-027** [LOW] Every degraded mode offered "Turn on", including a device where background reads are unavailable. **Done when:** the action exists only for `BACKGROUND_PERMISSION_MISSING` and the notice stays (`DashboardBannerMapperTest`). **State:** closed 2026-12-27.
- [x] **FIX-028** [MEDIUM] `toHcExerciseRecord`, `toHcHeartRateRecord` and `toHcRestingHeartRateRecord` had no test, which is how FIX-025 went unnoticed. **Done when:** `SessionAndHeartMapperTest` pins the fields of all three. **State:** closed 2026-12-27; characterization test, no production change.
- [x] **POT-005** [POTENTIAL, CRITICAL] Every `GeneralSecurityException` from decrypt — including one from `KeyStore.getKey` — was read as "key lost", so a transient Keystore fault deleted the key and the database. **Confirmed** by code inspection; the owner accepted the narrowed definition in ADR-010 (2026-12-27). **Done when:** only `AEADBadTagException` and `KeyPermanentlyInvalidatedException` delete the key (`docs/adr/010-database-encryption.md`, `docs/tasks/P3.md`). **State:** closed 2026-12-27. Trade-off accepted: a key broken in another way fails on every start instead of recreating the database.
- [x] **POT-006** [POTENTIAL, MEDIUM] A `PERMISSIONS_GRANTED` trigger that arrived during a run joined it, and the engine had already read the grants, so the new type stayed unsynced until the next trigger. **Confirmed** by `SyncCoordinatorTest` (`expected:<2> but was:<1>`) and accepted by the owner as an exception to "concurrent triggers join the in-flight run". **Done when:** that trigger waits on the run mutex and runs again, and `PermissionViewModel.onResult` sends it (`SyncCoordinatorTest`). **State:** closed 2026-12-27; `SYNC_ENGINE.md` and the AGENTS.md sync rule record the exception.
- [x] **POT-007** [POTENTIAL, MEDIUM] The day resolver loaded up to 30 days of samples at once. **Confirmed** with a seeded 1 Hz fixture: 3 days grew the heap by 99 MB and 30 days died with `OutOfMemoryError` (rule: 64 MB). **Done when:** each call resolves one day and the year-long chunk test pins 365 single-day passes. **State:** closed 2026-12-27; `SYNC_ENGINE.md` rule 5 updated.
- [x] **POT-008** [POTENTIAL, LOW] Settings' back button popped the back stack with no `RESUMED` guard, unlike the metric routes. **Confirmed** by driving two pops before recomposition: the back stack emptied (`route=null size=0`). **Done when:** the guard is the same one the metric routes use. **State:** closed 2026-12-27; the visual double-tap was not reproduced on a device (none attached), the deterministic two-pop path was.

### Fourth analysis run (2026-12-31, `20261231_090351`)

Fixes from the run `20261231_090351` (a screen recording and a screenshot), on `5e53ad6d`. One PR for both, one commit each. Step-by-step specification: [`docs/tasks/FIX4.md`](docs/tasks/FIX4.md). IDs continue from FIX-028.

- [x] **FIX-029** [HIGH] A tap right after Back opens a step-day detail instead of the tapped section: the leaving list is drawn above the dashboard, invisible, and its rows still navigate for about 1.2 s. **Done when:** a navigation from a screen that is no longer current is ignored and the leaving screen is gone within 900 ms (`SourceGuardedNavigationTest`, `NavSourceWiringTest`). The owner chose (2026-12-31) to keep the container transform, so a tap inside the remaining window is ignored. **State:** closed 2026-12-31; `openFrom` guards every navigation on the current route and the bounds springs settle at one pixel (`DESIGN.md` §14.8). The device run (tap after Back, button and gesture) is still pending.
- [x] **FIX-030** [MEDIUM] The night-progression names on the sleep detail break mid-word ("Despiert/o", "Profund/o") in a fixed 44 dp column. **Done when:** the four names stay on one line in Spanish at font scales 1, 1.5 and 2 and the lanes stay aligned (`SleepProgressionLabelTest`). **State:** closed 2026-12-31; the column is measured with the drawn style, never wrapped, and the lane keeps an 8 dp gap (`DESIGN.md` §14.7). The phone check of the sleep detail in Spanish is still pending.

### Tooling follow-up (2026-12-31)

- [x] **FIX-031** [LOW] detekt 1.23.8 (Kotlin 2.0) reports `RedundantSuspendModifier` on functions that do suspend, because it cannot resolve calls compiled with Kotlin 2.3; four files in `core/domain/.../ai/` suppress the rule. Checked with the CLI on `:core:domain`: 2.0.0-alpha.3 and alpha.8 report none of the 13 false positives and still report a really redundant one. Own PR, after sub-phase 19.1 merges (owner, 2026-12-31). **Done when:** detekt 2.0 runs through Gradle with the project rules, the four suppressions are gone, `docs/VERSIONS.md` is updated and `./gradlew check` passes. **State:** closed 2026-12-31 on 2.0.0-alpha.3. `detekt.yml` now holds only the eight project settings, with limits converted to the 2.0 meaning. 2.0 also registers a task per Android variant and source set: they are disabled, so `check` runs the same three tasks as before. **Not done:** enabling them reports findings in Android modules (generated code excluded), including `RedundantSuspendModifier` ones not yet checked; that would be a new, wider gate and needs its own item.
- [x] **FIX-032** [LOW] `HistoryRepositoryImplTest` opened a Room database without Robolectric: the open failed on a background thread with `not mocked`, and the test broke only when that happened before it ended (seen in the CI `coverage` job of PR #210). Fixed by running the class under Robolectric.

### Fifth analysis run (2027-01-02, `20270102T154119Z`)

The run's single finding is `POT-001` inside the analysis package; it is entered here as `POT-009` because
`POT-001` already names the 2026-12-29 versionCode finding and an ID is never reused.

- [x] **POT-009** [POTENTIAL, MEDIUM] The stated requirement asks for an approximately hourly, configurable background sync, while ADR-031 decision 4, the definition and all the code defaulted to 4 hours (the run's `POT-001`, `F-001`). **Done when:** the owner's decision is recorded in an ADR, the source-of-truth documents and the implementation agree, and the tests that fixed the default are updated. **State:** **resolved 2027-01-02** by ADR-047, which supersedes decision 4 of ADR-031 (its today-first, daily-30-day and no-preemption decisions stand): the default is 1 hour in `DomainConstants`, `AppSettings`, `SettingsKeys` and the Settings screen, the four choices and a stored choice are unchanged. Red first: `DomainConstantsTest`, `InvariantsTest`, `SettingsRepositoryImplTest` (five cases), `BackgroundSyncControllerTest` and `DataWiperTest` failed with `expected:<PT1H> but was:<PT4H>`; green after the change. `docs/HealthManager_definition.md`, `docs/DESIGN.md` §6.2, `docs/SYNC_ENGINE.md` §7, `docs/tasks/README.md` §4.3 and SC-89, the ADR index and the phase-15 task history carry the new value.

### Sixth analysis run (2027-01-02, `20270102_171623`)

Six findings of the audit run `20270102_171623` on `2f0dccd2`. The audit numbers them `QA-001`..`QA-008`, but
those IDs were spent by the 2026-12-27 and 2026-12-31 runs, so each item here carries the next free `FIX-` ID
with the audit's number in brackets. The two blocked findings are entered as potential items, not as fixes.
One branch, one commit per item, one pull request.

- [x] **FIX-033** [CRITICAL] Settings closed the app on a normal swipe once cloud AI was allowed. `AiSettingsSection` called `LazyListScope.item(key = "ai_key_<PROVIDER>")` from inside the composable content lambda of `section(...)`, so every composition registered the three cards again at the end of the list and the keys repeated (`IllegalArgumentException: Key "ai_key_GEMINI" was already used`). The cards are now ordinary content of the section's own column. **Done when:** `AiSettingsSectionTest` proves the field is a descendant of the key section and that three rounds of swipes up and down leave the screen working (red first: the duplicate-key exception and a missing ancestor). (audit `QA-001`) **State:** closed 2027-01-02.
- [x] **FIX-034** [CRITICAL] The sleep detail merged every non-nap session of the wake date across origins and across separate nights and then **summed** their durations, so overlapping sessions made `asleep` exceed `inBed` and `SleepDetail`'s `require` threw inside the flow the detail ViewModel collects; a second, later session also stretched the night to 19 h against a 7 h card. `SleepAssembler.nightOf` now names the same merged night the card is computed from (or the nap's own span), and `SleepRepositoryImpl.toDetail` reads the in-bed and asleep figures from it. **Done when:** `SleepRepositoryImplTest` pins the exact `inBed` and `duration` for a night plus a daytime session and for two origins, and no session combination throws (red first: `asleep (PT9H) must not exceed time in bed (PT8H)`, `expected:<PT7H> but was:<PT19H>`). (audit `QA-002`, `QA-003`) **State:** closed 2027-01-02.
- [x] **FIX-035** [HIGH] Two overlapping night sessions from one app were split into two nights, because `SleepAssembler.mergeOrigin` required a non-negative gap, so the card showed 5 h for an 8 h night. A negative gap is an overlap and now joins the group; the two-hour separation rule is unchanged. **Done when:** `SleepAssemblerTest` proves one night with 8 h in bed for 23:00-03:00 and 02:00-07:00, and that a contained session does not stop a later continuation joining (red first: `expected:<[a, b]> but was:<[b]>` and `expected:<[a, b, c]> but was:<[a]>`). The detail case is mutation-checked: restoring the guard fails it with `expected:<PT8H> but was:<PT4H>`. (audit `QA-004`) **State:** closed 2027-01-02.
- [x] **FIX-036** [MEDIUM] A night with a staged and an unstaged session counted the staged one's recorded awake time as asleep on the card (6 h 30 instead of 5 h 30), because `toNight` used stages only when every session had them. The asleep intervals are now decided per session. **Done when:** `SleepAssemblerTest` pins 330 minutes for a staged half with one hour awake plus an unstaged half (red first: `expected:<PT5H30M> but was:<PT6H30M>`). (audit `QA-006`) **State:** closed 2027-01-02.
- [x] **FIX-037** [MEDIUM] `ASLEEP_STAGES` left out `SleepStageType.UNKNOWN`, which `SleepStageGrouping` counts as Light (`[Q10]=B`), so the card showed 4 h where the detail showed 8 h. **Done when:** `SleepAssemblerTest` pins 8 h for a night with a LIGHT and an UNKNOWN stage (red first: `expected:<PT8H> but was:<PT4H>`), and the awake stages stay excluded. (audit `QA-005`) **State:** closed 2027-01-02.
- [ ] **POT-010** [POTENTIAL, MEDIUM] [blocked: owner decision] After a permission has been denied twice, "Grant access" on the dashboard, the lists and the details opens nothing: the flags come back `USER_SET|USER_FIXED` and the system shows no dialog. Onboarding already offers "Open settings" after two empty results; the other entry points do not, and `docs/DESIGN.md` does not say what they should do (open Health Connect settings, open app settings, or explain). **Done when:** the owner picks the behaviour and each entry point implements it. (audit `QA-007`) **State:** open 2027-01-02, waiting for the decision.
- [ ] **POT-011** [POTENTIAL, MEDIUM] [blocked: rule decision] Records deleted while a capability was not granted stay in the app: `HeartRateSyncer.incremental` drops the old token when the resting grant changes and `restartImport` re-reads with upserts only, while `initialImport` deletes nothing, so a series Health Connect no longer has survives in Room. The fix changes token and reconciliation rules in `docs/SYNC_ENGINE.md`. **Done when:** a failing engine test syncs a type, deletes the series in the fake, grants resting heart rate, syncs, and asserts the series is gone; then the agreed rule is implemented and documented. (audit `QA-008`) **State:** open 2027-01-02, needs the owner's choice of rule.

---

## Cross-cutting risks to track

| Risk | Mitigation item |
| --- | --- |
| Duplicates across sources | P5-06..P5-10, scenario 13 |
| Token expiry without background permission | P6-03, P6-05, P5-04 |
| Quotas without published figures | P5-11, P4-08 (measure on device) |
| Data unprotected at rest | P9-04, P9-06 |
| Background read unavailable/denied | P7-04, P6-05 |
| Changes outside readable window | V-02 |
| Late heart-rate samples for an already-bucketed slot | FIX-021 residual: dropped as counted (`docs/SYNC_ENGINE.md` rule 5) |
| Exercise dedup with an unspecified type | FIX-022: generic type is deduped against any type |
| Keystore transient faults | POT-005/ADR-010: only permanent failures delete the key |
