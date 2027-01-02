# Task specifications (low-level)

Step-by-step specs for every item in `BACKLOG.md`. They are written so that an agent with limited reasoning can execute them **without making design decisions**. If a task seems to require a decision that is not written here, that is a bug in the spec: STOP and ask the user (see "Hard stops").

- `BACKLOG.md` = what and in which order, and the **only** place where item status lives (`[ ]`, `[~]`, `[x]`, `[!]`).
- `docs/tasks/P<n>.md` = how, for each item. Ticking a step inside a task file is progress inside the item, not item status.
- Sources of truth, in order: `docs/HealthManager_definition.md`, `docs/adr/*`, `AGENTS.md`, then `docs/ARCHITECTURE.md`, `docs/SYNC_ENGINE.md`, `docs/TESTING.md`, then this folder. If this folder contradicts a higher source, the higher source wins and you must report the contradiction.

Files: [P0](P0.md) · [P1](P1.md) · [P2](P2.md) · [P3](P3.md) · [P4](P4.md) · [P5](P5.md) · [P6](P6.md) · [P7](P7.md) · [P8](P8.md) · [P9](P9.md) · [P10](P10.md) · [P11 (lists and detail screens)](P11.md) · [P12 (Material 3)](P12.md) · [P13 (warm visual language)](P13.md) · [P14 (two-tier history sync)](P14.md), [executor prompt](P14-prompt.md) · [P15 (today first, load on demand)](P15.md), [executor prompt](P15-prompt.md) · [P16 (owner decisions of 2026-12-29)](P16.md) · [P17 (quiet refresh for recent Room data)](P17.md) · [P18 (Material 3 Expressive)](P18.md) · [P19 (AI analysis)](P19.md) · [P20 (brief and detailed AI reports)](P20.md) · [P21 (Play release)](P21.md) · [X (post-MVP)](X.md) · [FIX4 (fourth analysis run)](FIX4.md)

---

## 1. Execution protocol (every task, no exceptions)

1. Read `AGENTS.md` fully, then this README sections 1-6 and 9-12, then the task section and its phase-level notes. **Depends on, Goal, Read first, Files, Tests, Steps, Verify, Done when and Do not are required information, but may be inherited from the phase introduction or a shared contract explicitly named by the task.** Read every document named by either the task or its phase introduction. For a multi-slice item, also read the current slice subsection and its common contract.
2. Check **Depends on**. If any dependency is not `[x]` in `BACKLOG.md`, STOP and report; do not start.
3. Check the task against the **Definition of Ready** (section 10). If a required input is missing or ambiguous, STOP and ask; do not fill the gap with a guess. A task may inherit exact file/test/verification rules only where its phase or common subsection names them explicitly; a general phrase such as “same pattern” is insufficient unless that pattern is linked and its scope is unambiguous.
4. Set the item to `[~]` in `BACKLOG.md`.
5. Execute **Steps** in order. Do not skip, merge or reorder steps. Do not widen the task: a change outside **Files** needs the user's approval first. **Files** includes every test, resource, exported schema, DI binding and documentation file named by a step; if one is omitted from **Files**, the spec is not ready.
6. For test-first steps: write the tests, run them, and **confirm they fail for the reason stated in the step** (compile error counts only if the step says so; otherwise the failure must be an assertion or `NotImplementedError`). Paste the failing output summary in your report. Only then write production code.
7. Run every command under **Verify** and compare with the stated expected result. Report failures verbatim. Before P1-07, run the item's module-scoped checks; from P1-07 onwards, finish with `./gradlew check`. A narrowly scoped RED command is the TDD evidence, not a substitute for the final green check. Never declare an item done while another owned test remains intentionally red.
8. Update every file under **Docs to update** in the same change.
9. Set the item to `[x]` only when every **Done when** line is true. A task with a skipped step is not done; mark it `[!]` and say why.
10. Commit once per item (or per sub-item if the file says so). Message format:
   ```
   <ITEM-ID>: <imperative summary under 72 chars>

   <what and why, 1-4 lines>
   ```
   **No trailer and no credit of any kind**: no `Co-Authored-By`, no `Signed-off-by`, no "Generated with" line, no reference to an AI agent, assistant or tool, in the message or anywhere in the artifacts (code, comments, documentation, PR body). Commits carry only the human author (`AGENTS.md`).
11. **Never push** unless the user asks in the current conversation. Never open PRs, never touch Play Console.
12. Report in Spanish (Peninsular) using the template of section 11.

**Repository exception (2026-12-14, amended 2026-12-20):** this repository protects `main` and works with one pull request per **sub-phase**, monitored through the GitHub CLI. The session that starts an item creates its branch and opens the PR once the local checks are green; while it is open, the sub-phase's remaining items are further commits on the same branch. The agent then **detects the merge itself** and continues with the next backlog item without being asked; it never approves or merges. The full, binding rules are `AGENTS.md`, "Mandatory delivery workflow" and its numbered protocol 1-11 — this paragraph summarises them and must not diverge from them. Steps 10-11 (commit format, "never push/open PRs") describe the original upstream protocol; in this repository the pull-request flow wins, while the commit message format and the one-item-per-commit rule stay unchanged.

## 2. Hard stops (stop, report, wait for the user)

Stop immediately and ask when any of these happens. Do not "work around" them.

- A task needs information that is not in the repo or in the task (an applicationId, a key, a URL, a version, a name). This is a **Definition of Ready gate**: do not set the item to `[~]` or write a placeholder to postpone the missing input.
- A library API, class name or artifact differs from what the spec says (verify names against the real library, see section 6, and report the difference; do not guess a replacement).
- You need a dependency that is not in `gradle/libs.versions.toml`.
- You would change a module boundary, add a Gradle project dependency not in the allow-list (section 4), or change a module's type.
- You would change the Room schema outside the task that owns that table, or without a migration after the first released version.
- Code and a document disagree (AGENTS.md rule).
- A test fails and you cannot explain the failure in one sentence after reading its output. Do not "fix" it by loosening the assertion.
- The same command fails twice for an infrastructure reason (Gradle daemon, JDK, adb). Try `./gradlew --stop` once, then stop.
- The task asks for something that touches the outside world: push, PR, Play Console, publishing a URL, installing on a physical device not named in the task.
- Anything in section 3 would be violated.

## 3. Never (violations are bugs, even if tests pass)

1. Never import `androidx.health.connect.*` outside `:core:healthconnect` (production **and** test code, except `src/testFixtures` of `:core:healthconnect`, see SC-03).
2. Never read `Clock.systemUTC()`, `ZoneId.systemDefault()`, `Instant.now()`, `LocalDate.now()`, `Dispatchers.IO/Default/Main` in production code. Inject them.
3. Never sum `steps_record` / `calories_record` rows. Steps and calories totals come only from Health Connect aggregates.
4. Never store a missing day as `0`. Missing = no row.
5. Never write to Health Connect. Never declare a write permission.
6. Never launch a sync from a ViewModel `init`.
7. Never log health data values (steps, bpm, kg, kcal, sleep times, record ids) in any source set, including `src/debug`. Debug screens may **display** values on the device screen for the user to check; they never pass them to `Log`, `println` or a logcat tag.
8. Never call `fallbackToDestructiveMigration` in release builds. Never use `exportSchema = false`.
9. Never filter origins by a hard-coded package name.
10. Never `catch (e: Exception)` without rethrowing `CancellationException` first.
11. Never use `else ->` in a `when` over a sealed type or enum owned by this project.
12. Never use `GlobalScope`, `runBlocking` in production, `Thread.sleep`, `lateinit` for injected test doubles in domain code.
13. Never suppress a lint/detekt finding (`@Suppress`, baseline) to get green. Fix it or STOP.
14. Never commit: `local.properties`, keystores (`*.jks`, `*.keystore`), passwords, API keys, `google-services.json`.
15. Never add the `INTERNET` permission or send data off the device, except for the consented AI path of ADR-037
    and ADR-040 from P19-09 on (SC-08).
16. Never create files under `docs/es/` or translated docs.
17. Never rename an item ID or reuse a removed ID. Phase renumbering requires an explicit owner request and a recorded SC entry that maps old and new phase, item IDs and task file; the latest recorded mapping governs current references.
18. Never edit an Accepted ADR to change its decision. Supersede it with a new ADR and ask the user first.

## 4. Canonical names (use exactly these)

### 4.1 Identity and layout

| Thing | Value |
| --- | --- |
| applicationId (release) | `com.ruizurraca.healthmanager` (D-01; same as v1) |
| applicationId (debug) | `com.ruizurraca.healthmanager.debug` (`applicationIdSuffix = ".debug"`) |
| Base package | `com.ruizurraca.healthmanager` (SC-01) |
| Module packages | `<base>.core.model`, `<base>.core.domain`, `<base>.core.database`, `<base>.core.healthconnect`, `<base>.core.data`, `<base>.core.designsystem`, `<base>.core.testing`, `<base>.core.ai`, `<base>.feature.onboarding`, `<base>.feature.dashboard`, `<base>.feature.metrics`, `<base>.feature.settings`, `<base>.feature.steps`, `<base>.feature.heartrate`, `<base>.feature.sleep`, `<base>.feature.weight`, `<base>.feature.calories`, `<base>.feature.exercise`, `<base>.app` for `:app` classes (`HealthManagerApplication`, `MainActivity`) in `<base>` itself |
| Source roots | `src/main/kotlin`, `src/test/kotlin`, `src/androidTest/kotlin`, `src/testFixtures/kotlin` |
| Gradle project paths | `:app`, `:core:model`, `:core:domain`, `:core:database`, `:core:healthconnect`, `:core:data`, `:core:designsystem`, `:core:testing`, `:core:ui`, `:core:ai`, `:feature:onboarding`, `:feature:dashboard`, `:feature:settings`, `:feature:steps`, `:feature:heartrate`, `:feature:sleep`, `:feature:weight`, `:feature:calories`, `:feature:exercise`, `:feature:insights`, `:baselineprofile` (21 modules in total: 18 from ADR-020, P10-01's `com.android.test` module, approved 2026-12-27, P19-09's `:core:ai` and P19-15's `:feature:insights`); included build `build-logic` |
| Directories | `app/`, `core/model/`, ... `feature/exercise/`, `build-logic/` |
| Convention plugin ids | `healthmanager.android.application`, `healthmanager.android.library`, `healthmanager.android.compose`, `healthmanager.android.hilt`, `healthmanager.android.room`, `healthmanager.jvm.library`, `healthmanager.testing`, `healthmanager.quality` |

### 4.2 Runtime names

| Thing | Value |
| --- | --- |
| Room database file | `healthmanager_v2.db` (v1 used `health_manager_database`; never reuse) |
| Legacy database to delete | `health_manager_database` (use `Context.deleteDatabase`) |
| Settings store | Preferences DataStore named `settings` (D-06) |
| Periodic work unique name | `healthmanager.periodic_sync` |
| Reminder work unique name | `healthmanager.expiry_reminder` |
| Legacy work names to cancel | `HealthManagerPeriodicSync`, `HealthManagerImmediateSync` |
| Notification channel id | `sync_reminders` |
| Heart-rate retention work unique name | `healthmanager.hr_retention` |
| Database encryption key alias | `healthmanager_db_key` (Android Keystore, AES-256-GCM, `setUnlockedDeviceRequired(false)`) |
| DataStore file | `datastore/settings.preferences_pb` (Preferences DataStore named `settings`) |
| Hilt qualifiers | `@IoDispatcher`, `@DefaultDispatcher`, `@ApplicationScope` (no `@MainDispatcher` in production code) |
| Time zone | `ZoneId` provided by `TimeModule`; use a provider (`() -> ZoneId`) wherever the device zone can change at runtime |
| Table names | exactly as in the definition (`steps_record`, `daily_steps`, `calories_record`, `daily_calories`, `exercise_session`, `sleep_session`, `sleep_stage`, `weight_record`, `heart_rate_series`, `heart_rate_sample`, `heart_rate_bucket`, `daily_heart_rate`, `resting_heart_rate_record`, `source_priority`, `sync_state`, `dirty_day`) |

### 4.3 Fixed constants (domain, with tests; values from ADRs)

| Constant | Value | Source |
| --- | --- | --- |
| `INCREMENTAL_THROTTLE` | 5 minutes | definition §6 |
| `STALE_AFTER` | 24 hours (strictly greater means stale) | definition UI rules |
| `EXPIRY_REMINDER_AFTER` | 25 days | ADR-007 |
| `TOKEN_EXPIRY` (documentation only) | 30 days | HC docs |
| `IMPORT_BLOCK` | 7 days | definition §1 |
| `AGGREGATE_MAX_RANGE` | 31 days | definition §Components |
| `NO_HISTORY_WINDOW` | 30 days | definition |
| `DEFAULT_HISTORY_RANGE` | 365 days (1 year) | ADR-009 |
| `IN_CLAUSE_CHUNK` | 500 | definition |
| `HR_APPLY_CHUNK` | 50 | ADR-033 |
| `HR_DETAIL_RETENTION` | 30 days | ADR-011 |
| `HR_BUCKET` | 5 minutes | ADR-011 |
| `SLEEP_OVERLAP_THRESHOLD` | 0.5 (of the shorter session) | ADR-008 |
| `WEIGHT_DUPLICATE_WINDOW` | 10 minutes | ADR-008 |
| `HR_MINUTE_WINDOW` | 1 minute | ADR-008 |
| `NAP_START_FROM` / `NAP_START_TO` | 09:00 / 20:00 local | ADR-013 |
| `NAP_MAX_DURATION` | strictly less than 3 hours | ADR-013 |
| `SPLIT_NIGHT_MAX_GAP` | strictly less than 2 hours | ADR-013 |
| `SYNC_MAX_RETRIES` | 3 | definition §7 |
| `DEFAULT_SYNC_INTERVAL` | 1 hour (minimum allowed by WorkManager: 15 minutes) | ADR-047 (supersedes ADR-031 decision 4: 4 hours; ADR-006 had set 1 hour) |
| `MIN_SYNC_INTERVAL` | 15 minutes | WorkManager; `AppSettings` invariant |
| `REMINDER_MIN_INTERVAL` | 7 days | P6-05 spec decision |
| `SLEEP_CROSSCHECK_TOLERANCE` | 60 seconds | SC-24 |
| `READ_PAGE_SIZE` | 1000 records | P4-03 |
| `GENERIC_EXERCISE_TYPE_CODE` | `0` ("other workout"; **verify** the SDK constant in P4-03) | P2-08 |
| `STARTUP_BUDGET` | 500 ms | goals |
| Coverage gate | domain and sync engine >= 90 % line | AGENTS |

Boundary rules: "under 3 hours" means `duration < 3h`; "gap under 2 hours" means `gap < 2h`; "at least 50 %" means `overlap >= 0.5 * shorter`; "10 minutes apart or less" means `abs(diff) <= 10 min`; "older than 30 days" means `time < now - 30d`. Every constant has a boundary test on both sides.

### 4.4 Allowed Gradle project dependencies (enforced by P1-05)

| Module | May depend on (project) |
| --- | --- |
| `:app` | everything |
| `:core:model` | nothing |
| `:core:domain` | `:core:model` |
| `:core:database` | `:core:model` (plus external coroutines/Room; no reflection/proxy requirement) |
| `:core:healthconnect` | `:core:model` |
| `:core:data` | `:core:model`, `:core:domain`, `:core:database`, `:core:healthconnect` |
| `:core:designsystem` | nothing (no `:core:model`, no `:core:domain`; SC-43) |
| `:core:testing` | `:core:model`, `:core:domain` |
| `:feature:*` | `:core:model`, `:core:domain`, `:core:designsystem` |
| any module, **test configurations only** | `:core:testing`; `testFixtures(project(":core:healthconnect"))` is allowed to `:core:data` tests only |
| `:app` main configurations | every module **except** `:core:testing` |
| `:baselineprofile` | `:app` only (P10-01: a `com.android.test` module, exempt from the other rows) |
| `:core:data` test configurations | `:core:testing`, `testFixtures(project(":core:healthconnect"))` |
| `:core:healthconnect` test-fixture configurations only | `:core:testing` (neutral record-to-SDK builders; no production dependency) |

`:core:domain` exposes `:core:model` with `api(...)`. Every other dependency is `implementation(...)`.

If P10-01 is approved, the added `:baselineprofile` module (an `com.android.test` module) depends on `:app` only; it is exempt from the table above and is added to the rule task by P10-01.

**Feature modules never depend on each other** (ADR-020). `:feature:dashboard` defines the screen with composable slots; `:app` fills them with the cards of `:feature:steps`, `:feature:heartrate`, `:feature:sleep`, `:feature:weight`, `:feature:calories`, `:feature:exercise`.

## 5. Open decisions and spec conflicts (user must answer before the blocked tasks)

**These are the places where the existing docs are silent or contradict each other.** Each has a proposed default. Task **P0-08** presents them to the user; until the user answers, every task marked "Blocked by" must not start. After the user answers, record the answers in the table below (change `Proposed` to `Decided <date>`), and add an ADR when the answer changes a closed decision.

Rows SC-26 onwards record contradictions found during refinement passes and the resolution applied to the task files **in the same change**. An `SC` row is an editorial resolution, not a user decision and not an ADR. It has status `Resolved <date>` when the named files implement it, or `Pending edits` until then. If the user disagrees with one, it becomes a normal `D-xx` question before the affected task starts; if it changes an Accepted ADR, stop and request a superseding ADR instead.

### 5.1 Decisions (D)

| ID | Question | Proposed default | Blocks | Status |
| --- | --- | --- | --- | --- |
| D-01 | applicationId | `com.ruizurraca.healthmanager` (release), `com.ruizurraca.healthmanager.debug` (debug, `applicationIdSuffix = ".debug"`); same as the old app so v2 replaces it as an update | P1-01 | Decided 2026-12-13 |
| D-02 | Old app signing key / upload key location, and the **last `versionCode` published on Play** | **No build was ever uploaded to Play** (only local beta builds): v2 starts at `versionCode = 3`, `versionName = "1.0.0"`. v1's last build declared `versionCode = 2`, so `3` installs over it (ADR-035). Signing/upload-key location still comes from the developer's own `local.properties` and is never committed | P0-05, P10-05, P11 | Decided 2026-12-13 (signing location still user-owned); starting value amended 2026-12-29 (ADR-035) |
| D-03 | Versions of AGP, Gradle, Kotlin, KSP, Hilt, Room 3, Compose BOM, WorkManager, Turbine, AssertK, Robolectric, detekt, Spotless, Kover (definition requires AGP >= 8.9.1, `compileSdk 36`, `connect-client 1.1.0`, `connect-testing 1.0.0-alpha03 (ADR-023)`, Room `androidx.room3` 3.0.x). v1 used AGP 9.x; the definition says 8.9.1+ | agent proposes a table with source URLs (official release notes), user approves | P1-01 | Delegated 2026-12-13 (agent proposes; table in `docs/VERSIONS.md`) |
| D-04 | Test stack | JUnit 4 + `kotlin.test` + AssertK + Turbine + Robolectric. JUnit 5 is **not** used anywhere (Robolectric, Compose UI Test, `MigrationTestHelper`, `work-testing` need JUnit 4) | P1-08 | Decided 2026-12-13 |
| D-05 | Formatter/linter | detekt + **Spotless with ktlint** (the plain ktlint Gradle plugin did not cover main sources on AGP 9 in v1) | P1-07 | Decided 2026-12-13 |
| D-06 | Where settings live (sync interval, history range, onboarding flags, pending revocation prompts, last reminder) | Preferences DataStore (`androidx.datastore:datastore-preferences`) behind `SettingsRepository` | P2-05, P3-09 | Decided 2026-12-13 |
| D-07 | Charts library | Vico, as the evaluation policy: P8-02 records it in an ADR and may only deviate with a superseding ADR. No chart dependency is added before P8-02 | P8-02 | Decided 2026-12-13 |
| D-08 | SQLCipher artifact/driver that works with Room 3 `SQLiteDriver` | verify in P3-05 and P9-06; record in `docs/VERIFICATION_LOG.md` as V-07 | P3-05, P9-06 | Open |
| D-09 | Non-functional requirements (P0-04): UI languages, dark theme, accessibility baseline | Languages: English (default) + Spanish (`values-es`). Dark theme: follows system. Dynamic color: enabled on Android 12+. Accessibility: every interactive element >= 48 dp, every icon has a `contentDescription` or is decorative, contrast AA, layouts survive 200 % font scale, TalkBack reads each card as one logical unit | P0-04, P7 | Decided 2026-12-13 |
| D-10 | Public URL where the privacy policy is hosted | user decides | P9-05, P21-02 | Open |
| D-11 | Which `.idea` files stay in git | none (`.idea/` fully ignored; remove tracked files from the index) | P0-06 | Decided 2026-12-13 |
| D-12 | One feature module per data type; how the Dashboard composes the cards; fate of `:feature:metrics` | App composes via slots; `:feature:metrics` kept (post-MVP detail). Recorded as ADR-020 | P1-05, P8-01 | Decided 2026-12-13 |

### 5.2 Spec conflicts (SC) and how this folder resolves them

| ID | Conflict found in the docs | Resolution used by these tasks | Status |
| --- | --- | --- | --- |
| SC-01 | `AGENTS.md` says packages are `com.<applicationId>.<module>`, but the applicationId already starts with `com.` | Base package equals the applicationId; module packages are `<base>.core.model`, etc. | Resolved 2026-12-13 |
| SC-02 | `:core:testing` is documented as an Android library, but `:core:domain` is a pure JVM module and cannot put an Android library on its test classpath | `:core:testing` becomes a Kotlin JVM module (`healthmanager.jvm.library`). Everything it holds (fakes, `FakeClock`, `MainDispatcherRule`, model builders) is pure Kotlin. Changes only the module type, not boundaries | Resolved 2026-12-13 |
| SC-03 | Test builders such as `aStepsRecord(day = 13, count = 1200)` must produce Health Connect SDK `Record` objects for `FakeHealthConnectClient`, but no HC type may leave `:core:healthconnect` | SDK-record builders live in `:core:healthconnect/src/testFixtures` (names `aSdkStepsRecord`, ...). `:core:data` tests may use `testImplementation(testFixtures(project(":core:healthconnect")))`. Model-level builders (`aStepsRecord` returning neutral test types) live in `:core:testing`. Production code never sees SDK types outside `:core:healthconnect` | Resolved 2026-12-13 |
| SC-04 | Scenarios 12, 13, 14 depend on components built after P5-01; intentional failures cannot remain in a green build | P5-01 owns the named inventory and real test rig; each scenario is added with its owning implementation (steps 1-4/6-10 in P5-03, 5 in P5-04, 12 in P6-01, sleep 11/13/14 in P5-08/P5-10). Before activation there is a checklist entry only, not a stub, ignored test or red test | Resolved 2026-12-13 |
| SC-05 | Definition says dirty days are recomputed "on completion" of the initial load, but the UI must fill "as soon as possible" with per-block progress | After each completed 7-day block, drain only that block's dirty days (one aggregate call), then update `import_cursor` |
| SC-06 | Definition: "JUnit 5 or kotlin.test"; "ktlint or Spotless" | D-04 and D-05 |
| SC-07 | Phase 9 places "exclude DB from backups" late, but AGENTS.md says "from v1" | The manifest attributes and XML rules are created in P1-06. P9-04 becomes a verification task |
| SC-08 | v1 declared `INTERNET`; v2 sends no data off the device | v2 manifest has no `INTERNET` permission |
| SC-09 | `REPLACING_V1.md` steps 3 and 4 (delete old DB, cancel old WorkManager jobs) have no backlog item | New items **P3-08** (delete legacy DB/preferences) and **P6-08** (cancel legacy work) |
| SC-10 | No backlog item for the design-system base, `MainActivity` and navigation | New items **P7-00** (design system foundations) and **P7-00b** (app shell and navigation) |
| SC-11 | `FakeHealthConnectClient` may not implement every call the engine needs (aggregation, token expiry, injected failures); the docs assume it does | V-06 in P4-06 probes what the fake supports. Whatever it lacks is added as a **test decorator** (`class X(private val d: HealthConnectClient) : HealthConnectClient by d`) in `:core:healthconnect/src/testFixtures` (e.g. `AggregatingHealthConnectClient`, `FaultyHealthConnectClient`). Test doubles may sum records; production code never does. No user approval needed, record the result in V-06 |
| SC-12 | Settings persistence is not in the tech stack | D-06 |
| SC-13 | `SyncFailure` variants are not enumerated; backlog lists permission, unavailable, quota, transient, Room error | Exactly: `PermissionMissing`, `Unavailable`, `QuotaExceeded`, `Transient`, `StorageError`, `Unexpected(errorClass: String)` |
| SC-14 | Column names in the definition are prose ("start, end, offsets") | Exact names defined in P3-01 (`*_epoch_ms`, `*_offset_s`) |
| SC-15 | Scenario 2 says "no other day recomputed" but engine tests must assert on Room state, not calls | Every `daily_*` row has `computed_at_epoch_ms`; the test advances `FakeClock` and asserts only the target day's `computed_at` changed |
| SC-16 | `HealthConnectDataSource.changes(token)` has no type parameter | `changes(type, token)` takes the type explicitly for mapping. The SDK token remains opaque; record-class scope is a separate persisted `token_record_classes` signature, never decoded from token text |
| SC-17 | `sync_state` in the definition has no column for "permission missing" or for import progress/boundaries, but `TypeSyncState` (phase, progress) needs both | Add columns `permission_missing INTEGER NOT NULL DEFAULT 0`, `import_total_blocks INTEGER`, `import_completed_blocks INTEGER`, `import_cursor_epoch_ms`, `import_window_start_epoch_ms`, `import_window_end_epoch_ms`; update the definition's table in P3-01 |
| SC-18 | Rules say "every migration has its own test" but nothing says when versioning starts | Until the first build is distributed to anyone besides the developer (P16-03) the schema stays at **version 1** and is edited in place (regenerate the exported JSON; reinstall the app with `adb uninstall`). From the first distributed build onwards every schema change bumps the version and ships a migration with its test |
| SC-19 | `RestingHeartRateRecord` is read (definition) but no table stores it, and deletions only carry the id | New table `resting_heart_rate_record` (P3-07); update the definition's table list in P3-07 |
| SC-20 | The docs never say where Hilt `@Module`s live | All `@Module` classes live in `:app`, package `com.ruizurraca.healthmanager.di` (`TimeModule`, `CoroutinesModule`, `DatabaseModule`, `HealthConnectModule`, `DataModule`, `DomainModule`, `WorkModule`). Classes with `@Inject constructor`, `@HiltViewModel`, `@HiltWorker` stay in their own module |
| SC-21 | Duplicate-flag columns are not in the definition's tables | `duplicate_of TEXT NULL` on `exercise_session`, `sleep_session`, `weight_record`; `is_duplicate INTEGER NOT NULL DEFAULT 0` on `heart_rate_sample` (P3-07) |
| SC-22 | A page of changes is a set of upserts and a set of deletions, but the SDK returns them in order | The `:core:healthconnect` mapper keeps the **last** change per record id: an id upserted then deleted in the same page appears only in `deletedIds`; an id deleted then upserted appears only in `upserts` (P4-03) |
| SC-23 | `HealthConnectDataSource.aggregateDaily(type, days, zone)` has a `zone` parameter, but Health Connect period aggregation takes `LocalDateTime` ranges and needs no zone | Remove the `zone` parameter from the contract; definition and ARCHITECTURE are updated in this refinement pass. No accepted ADR is changed |
| SC-24 | Sleep must be "cross-checked against `SLEEP_DURATION_TOTAL`" but nothing says what to do on a mismatch | Diagnostic only: difference above 60 s logs a count (`sleep cross-check mismatch days=<n>`), no state change (P5-08) |
| SC-25 | Execution order: backlog says phases 2-8 for steps first, then repeated per type, but some items (P2-07, P2-08, P3-07, P5-05..P5-10, P6-06, P8-08) belong to the second pass | Section 9 fixes the passes |
| SC-26 | Backup: P1-06 sets `allowBackup="true"` + `dataExtractionRules`, P9-04 and P16-03 assert `allowBackup="false"` | `allowBackup="true"` with `dataExtractionRules` excluding `database`, `sharedpref` and `file` domains for `<cloud-backup>` and `<device-transfer>`. `allowBackup=true` is Android's default; the exclusions are the mechanism AGENTS.md names. P1-06, P9-04 and P16-03 are aligned to this and the `P9-04`/`P16-03` assertions change to "the rules exclude the database", not `allowBackup == false` |
| SC-27 | The definition and BACKLOG name the calories model `CaloriesDaily`; P2-01 names it `DailyCalories` | `DailyCalories` everywhere (matches `DailySteps` and the `daily_calories` table); definition, ARCHITECTURE and BACKLOG are corrected in the same change |
| SC-28 | P7-02 puts `HealthPermissionRequester` in `:core:domain` with `ActivityResultContract`, but `:core:domain` is pure JVM and features cannot depend on `:core:healthconnect` | Superseded editorially by SC-47: features emit domain `HealthPermissionRequest`; `:core:data` translates via `HealthAccessRepository.permissionsToRequest(request)` and `:app` launches the SDK contract. No SDK/Android type enters a feature |
| SC-29 | P3-05 creates `TimeModule`/`CoroutinesModule`; P7-00b creates `ClockModule`/`DispatchersModule`/`ApplicationScopeModule` as "the only place" | Hilt modules live only in `:app/di` and are created once: `TimeModule` (Clock + `() -> ZoneId`), `CoroutinesModule` (qualifiers and application scope), `DatabaseModule`, `HealthConnectModule`, `DataModule`, `DomainModule`, `WorkModule`. P7-00b creates only `DomainModule`; the others already exist |
| SC-30 | P3-05 names the key API `getOrCreatePassphrase()`; P9-06 calls `getOrCreateKey()` | `DatabaseKeyManager.getOrCreatePassphrase(): ByteArray` and `deleteKey()`; P9-06 is corrected |
| SC-31 | P8-08 maps exercise types through "an exhaustive enum from `:core:model`", but P2-01 forbids such an enum | `:core:model` gets `enum class ExerciseType(val code: Int, val labelKey: String) { OTHER(0, "exercise_type_other"), RUNNING(...), WALKING(...), BIKING(...), STRENGTH(...), SWIMMING(...), YOGA(...), UNKNOWN(-1, "exercise_type_other") }`; the six codes are **verified against the SDK constants in P4-03** (hard stop if a constant differs). Every other int maps to `UNKNOWN`. The label strings live in each card's `strings.xml`; the card uses a `when` over the enum (exhaustive, no `else`) |
| SC-32 | Freshness thresholds exist twice: `AgeBucket` (P2-04) and `AgeText` (P8-06) | One domain type only: `AgeBucket` (`JustNow`, `Minutes(n)`, `Hours(n)`, `Days(n)`). The feature maps it to a string resource with exhaustive `when`; `:core:designsystem` receives formatted strings only. `AgeText` is removed from P8-06 |
| SC-33 | P3-03 appends a page with `StepsChangePage` (token mandatory); P5 defines `PageUpdate` (token and cursor optional) | `StepsChangePage` carries `nextToken: String?`, `tokenObtainedAtEpochMs: Long?`; `apply(page, cursor: CursorUpdate? = null, extraDirtyDays: Set<LocalDate> = emptySet())` writes the token only when non-null, always writes the cursor when non-null, enqueues the extra days. `PageUpdate` is the engine-level input; each syncer maps it to its applier |
| SC-34 | Several domain ports are used by later tasks but not declared: permission snapshot, revoke, settings reset, units override | `HealthAccessRepository` adds `suspend fun permissionState(): PermissionState` and `suspend fun revokeAllPermissions()`; `SettingsRepository` adds `suspend fun resetToDefaults()`, `suspend fun setUnitsOverride(units: UnitSystem?)`; `AppSettings` adds `val unitsOverride: UnitSystem?`; P3-09 stores it under key `units_override` (absent = system) |
| SC-35 | `verifyProjectRules` is owned by P1-05, but P7-00, P8-08 and P10-03 describe adding patterns "to P1-04" | P1-05 owns the task and the full pattern list (README §4.4 rules, SC-28/SC-35 patterns, `Color(0x` outside `core/designsystem/.../theme/`, migration file/test parity in P10-03). Later tasks add patterns by editing that task, not by creating a second rule task |
| SC-36 | P10-01 adds a `:baselineprofile` module, so "18 modules" stops being true | **Resolved 2026-12-27:** the owner approved the module; README §4.1 and §4.4 count 19 and list `:baselineprofile` (depending on `:app` only), and `VerifyProjectRules` allows exactly that edge |
| SC-37 | P5-12 allows "today total" in a debug **log**, contradicting README §3 rule 7 | No health value is ever logged. The debug experiments screen may **display** counts and one user-facing total on the device screen; the screen is `src/debug` only and its text is never written to logcat |
| SC-38 | `aggregateDaily` still carries `zone: ZoneId` in the definition and ARCHITECTURE; `isHistoryReadAvailable` is missing from both; several contracts (`SyncFailure`, `TypeSyncState`, `SyncReport`) exist only in P2-01 | Definition and ARCHITECTURE are corrected in the same change as this folder: no `zone` parameter, `isHistoryReadAvailable` present, and the P2-01 model block copied into both |
| SC-39 | BACKLOG P0-01 says "19 ADRs"; the repository has 20 and P0-04 adds ADR-021 | The item title says "20 ADRs (ADR-001..ADR-020)"; P0-04 creates ADR-021 and P8-02 creates ADR-022. No ADR is renumbered |
| SC-40 | X.md is a planning stub, but the user asked for every task to be executable | X items stay **non-executable** until a detailed task file exists. X.md defines, per item, the prerequisites, the deliverables and the questions that must be closed first; the execution protocol (section 1) applies only after the detailed file is written and reviewed by the user. Existing BACKLOG IDs remain the only status home; no X-xxa duplicates | Resolved 2026-12-13 |
| SC-41 | Tasks add V-06..V-10 to the verification log, but its table has only V-01..V-05 | `docs/VERIFICATION_LOG.md` gains V-06 (fake client capabilities, P4-06), V-07 (SQLCipher driver, D-08/P9-06), V-08 (installDebug, P1-07b), V-09 (connected instrumentation, P1-07b), V-10 (formatter coverage, P1-07b), all `Open` until closed by their task |
| SC-42 | P9-02 lets the user pick a 1-year history range, but the engine caps the import at 30 days without the history permission; nothing says what a stored range above the permission means | The stored range is the **desired** range; the engine always uses `min(storedRange, NO_HISTORY_WINDOW)` when the history permission is missing. Settings disables the options above 30 days while the permission is missing, and the hint says the choice applies to the next full import. No hidden second value is stored |
| SC-43 | P8-06 puts `HmFormatters` in `:core:designsystem`, but that module may not depend on `:core:model`/`:core:domain` (README §4.4), so it cannot see `UnitSystem`, `AgeBucket` or the domain types | Formatters are pure Kotlin in `:core:domain` (`...core.domain.format`), which features already depend on. `LocaleProvider` is a domain interface implemented in `:app/di`. `:core:designsystem` keeps only visual components and takes already-formatted strings |
| SC-44 | `:app`'s composition of the dashboard (hero + five cards in the slots) had no owning item | New item **P8-09** (`:app` dashboard composition) with its composition test. It is added to `BACKLOG.md` and to the pass-1/pass-2 order of section 9 |
| SC-45 | P9-05 asks for a test that "fails until the URL is set", which would keep `./gradlew check` red for every later task (P10, P11) | Guards that depend on a value owned by a later task are **build-type or property conditional**, never a permanently failing test. The privacy-policy placeholder is caught by a `verifyProjectRules` check that fails only when the Gradle property `hm.release=true` is set (the release bundle path in P16-03); `./gradlew check` stays green in development. Same rule for any other "test fails until X" guard |
| SC-46 | P2-07 (card use cases) depends on its type's syncer and the syncer depends on P2-07: a cycle in the pass-2 order | Remove the cycle: P2-07 owns only pure use cases and depends on the type's repository port/P3 implementation, never on its syncer. The port already exists from P2-05. Each per-type slice is one commit sequence whose subtask status is tracked in the task checklist, not by violating dependency gates |

### 5.3 Backlog additions introduced by this folder

`P0-08`, `P0-09`, `P3-08`, `P3-09`, `P6-08`, `P7-00`, `P7-00b`, `P8-06`, `P8-07`, `P8-08`, `P8-09`, plus the post-MVP `X-00`. Items added later by a refinement pass are tagged `*(added)*` in `BACKLOG.md` with the date of the pass; they are never renumbered.

The 2026-12-19 pass added **P11-01..P11-18** (phase 11, list and detail screens). They are `P1`, run before the Play release, are specified only in `docs/tasks/P11.md`, and are gated by P11-01: it records the owner's answers to the thirteen design questions (Q1-Q13) before any screen is coded. P11-01 also writes and accepts ADR-024 (hourly aggregates are stored in Room) and ADR-025 (screens live in `:feature:metrics`, routes in `:app`); neither ADR exists yet.

### 5.4 Editorial resolutions added in the second refinement pass

These rows resolve spec-only omissions; none silently changes an Accepted ADR. Rows whose proposed behaviour touches a closed product decision are **blocked pending user approval** instead of being implemented.

| ID | Conflict or omission | Binding resolution | Status |
| --- | --- | --- | --- |
| SC-47 | UI features reference SDK-owned `HealthPermissions` and `SYNC_ORDER` | Add domain-owned `HealthPermissionRequest` and `DATA_TYPE_ORDER`; only `:core:data`/`:app` map it to SDK permission strings | Resolved 2026-12-13 |
| SC-48 | Optional active-calories/resting-HR permission loss was treated as type revocation | A type runs when its required permission is granted. Optional capabilities are requested/read only when granted; their loss is not `PermissionMissing`, does not enqueue a deletion prompt, and their previously stored values remain cached until a fresh successful read replaces them | Resolved 2026-12-13 |
| SC-49 | Expiry reconciliation deletes records newer than the re-read window | Compute `seenIds` per SDK record class and compare only ids of that class. An imported record newer than `windowEnd` is retained; re-read through `now` and reconcile only the persisted local window | Resolved 2026-12-13 |
| SC-50 | Exercise/weight records spanning dates were compared only within one day | Exercise dedup candidates use interval overlap across both stored local dates; weight dedup candidates include the adjacent day. Clear and recompute flags for the complete candidate set in one transaction | Resolved 2026-12-13 |
| SC-51 | Legacy cleanup marked completion before real WorkManager cancellation existed | P3-08 cleans only the legacy database; P6-08 adds cancellation before the same flag is committed. A failed/absent cancellation never sets the flag. No no-op production scheduler/canceller is allowed | Resolved 2026-12-13 |
| SC-52 | Local recompute before P6-01 would bypass the single-writer mutex | `LocalRecompute` is supplied by `SyncCoordinator`; P5-10 starts only after P6-01 in the weight slice. P3-07 creates the `source_priority` table earlier without a repository or recompute call | Resolved 2026-12-13 |
| SC-53 | A stored 365-day default conflicted with the 30-day history cap | `AppSettings.historyRange` is always the desired range (default 365 days). The runner uses `min(desiredRange, 30 days)` when history is unavailable/denied. UI shows the desired choice and its effective cap | Resolved 2026-12-13 |
| SC-54 | A permanent privacy URL/contact requirement made onboarding impossible before hosting | P7-03 renders rationale text and a disabled `Privacy policy available before release` row until P9-05 supplies both a reviewed policy and an HTTPS URL/contact. `hm.release=true` rejects placeholders. P9-05, not P7-03, is blocked on those user inputs | Resolved 2026-12-13 |
| SC-55 | DESIGN.md remains draft and has Q1-Q10 open | New P0-09 obtains UI/UX review and user answers before P7/P8 implementation. Until closed, P7-00, P7-00b and all UI implementation are blocked; non-UI domain/data/engine work is not | Resolved 2026-12-13 |
| SC-56 | A wrong/corrupt encrypted database must not be deleted before the cause is known | Only verified plaintext legacy DBs or confirmed `DatabaseKeyLostException` are deleted/recreated. Generic I/O/corruption errors preserve the file and surface `StorageError`; no blanket delete-on-open-failure | Resolved 2026-12-13 |
| SC-57 | Retention buckets collide across origins and lose previously condensed samples | `heart_rate_bucket` primary key is `(origin_package, bucket_start_epoch_ms)`; retain one bucket per contributing source. For each 5-minute bucket select the highest-priority origin present and aggregate only the selected buckets into the daily summary; never sum origins. Priority changes recompute only the last 30 days (ADR-011). Merge existing same-origin bucket + newly expired samples using exact `bpm_sum` and counts; derive rounded mean only for display before deleting details | Resolved 2026-12-13 |
| SC-58 | Settings, retention, onboarding and revocation use cases are referenced before they are specified | P2-05 owns all repository ports; P2-06 owns shell policies; P7/P9 own their feature use cases with exact signatures. P6-06 owns the complete retention scheduler; no no-op placeholders | Resolved 2026-12-13 |
| SC-59 | Device commands assume physical-device installation without authorization and exact paths that AGP may not produce | Every physical-device install/change is **User action required**; resolve the actual APK/AAB paths from the build output, select a device with `-s`, and never print tokens, health values, ids or secrets | Resolved 2026-12-13 |
| SC-60 | `dependsOn` between root and subproject `check` tasks creates Gradle cycles | `verifyProjectRules` is a root task with serialized file inputs; every module's `check` depends on it. It never depends on a module `check`, and no module `check` depends on the root `check` | Resolved 2026-12-13 |
| SC-61 | P5-11 guessed quota failures by class-name substring | V-04b is a hard dependency of the final error mapper. Unknown failures map to `Unexpected` without retries; no class-name substring heuristic or broad `RuntimeException` mapping | Resolved 2026-12-13 |
| SC-62 | X.md is a planning table rather than executable task definitions | X-01..X-05 each receive an explicit planning contract in X.md; X-00 produces a separate detailed file only after the listed product inputs and approvals exist. No implementation is implied by the planning contract | Resolved 2026-12-13 |
### 5.5 Third refinement: integrated execution corrections

The following corrections are normative and already applied to the referenced task files; they are not requests for the executing agent to resolve them again.

| ID | Integrated correction | Status |
| --- | --- | --- |
| SC-63 | P5-02/P5-11 cycle and missing real retry tests | P5-11 follows P4-08 and owns mapper/persistence tests; P5-02 depends on it. P5-03 owns runner retry tests | Resolved 2026-12-13 |
| SC-64 | SDK tokens were treated as decodable class containers | SDK tokens are opaque. `sync_state.token_record_classes` persists sorted enum names; a missing/different signature selects full resync | Resolved 2026-12-13 |
| SC-65 | Opening an encrypted DB could not be represented by a fake `HealthDatabase` | `DatabaseAccess`/`LazyDatabaseAccess` (P3-01) is the sole access boundary. P9-06 supplies encrypted opening and propagates failures without fake DB/proxy or data deletion | Resolved 2026-12-13 |
| SC-66 | Dedup/expiry/retention could delete or merge the wrong records | Epoch-overlap windows, per-record-class reconciliation, adjacent-day/interval candidates, per-origin `bpm_sum` buckets and per-bucket preferred-origin selection are binding | Resolved 2026-12-13 |
| SC-67 | Routine task verification omitted the repository-wide final gate | Every item from P1-07 ends with `./gradlew check`; named scoped tests provide fast feedback, not completion evidence | Resolved 2026-12-13 |
| SC-68 | UI navigation/settings/start policy had incompatible types/owners | Domain `HealthPermissionRequest`, `DATA_TYPE_ORDER` and `StartDestinationPolicy(onboardingCompleted)` are canonical. `AppDashboardRoute` is the sole stateful Dashboard route; P2-06 owns import progress | Resolved 2026-12-13 |
| SC-69 | DESIGN.md linked a missing screenshot and allowed pre-approval UI code | The missing link is removed; P0-09 must obtain the image or explicit text-only-review approval and close Q1-Q10 before any P7/P8 UI implementation | Resolved 2026-12-13 |

### 5.6 Fourth refinement: list and detail screens (2026-12-19)

Phase 11 adds lists per type and details. These rows resolve the spec-only gaps the mockup requirement exposed; none changes an Accepted ADR silently (P11-01 supersedes the ones the owner's answers contradict).

| ID | Conflict or omission | Binding resolution | Status |
| --- | --- | --- | --- |
| SC-70 | The hourly tables arrive after the schema was first written, and SC-18 says the schema is edited in place "until the first build is distributed"; nothing says what happens if a task opens the migration ledger early | The hourly tables bump `HealthDatabase` to **version 2** with a real `Migration(1, 2)`, its own test and the exported `2.json` in the same commit (P11-04), regardless of whether version 1 was distributed. In-place editing stops at this point: every later schema change follows the same three-part rule. `1.json` is never edited | Resolved 2026-12-19 |
| SC-71 | `docs/HealthManager_definition.md` states "Steps and calories: always the Health Connect aggregate, never sum records locally", but the list and detail screens need per-hour values that no existing table stores; nothing said which query is allowed | Hourly values come **only** from `aggregateHourly` (`AggregateGroupByDurationRequest`, one-hour slices, `LocalDateTime` ranges) and are persisted by a dirty-day writer (P11-04..P11-06). No screen, repository or DAO ever sums `steps_record` or `calories_record`; a missing hour is a missing row, and a real zero is a stored `0` | Resolved 2026-12-19 |
| SC-72 | DESIGN.md §6.3 reserves one "detail" screen per type with a 7/30/90 segmented control, X-01 repeats that wording, and the mockup set designs five lists plus three detail screens with no selector | The screens of phase 16 are lists per type and details only for steps, sleep and exercise; there is **no** range selector, and the history window is a constant per type (Q7). DESIGN §6.3 and the definition are corrected by P11-01; X-01 either closes as delivered or is re-scoped to the selector alone | Resolved 2026-12-19 |
| SC-73 | `Formatters` is constructed with a `LocaleProvider` only, but the new screens must print an instant in the record's own offset and fall back to the device zone, and nothing may read `ZoneId.systemDefault()` outside `:app/di` | `Formatters` gains a **required** `() -> ZoneId` constructor parameter injected from `TimeModule` (P11-02); every construction site is updated in the same commit. It is required, not defaulted, so no caller can silently fall back to `ZoneId.systemDefault()`. Date patterns are derived from CLDR (see `ARCHITECTURE.md`, "Formatting"); a literal short-date pattern prints a month name where the design has a numeric date | Resolved 2026-12-20 |
| SC-74 | ADR-020 keeps `:feature:metrics` for post-MVP detail but never said where the routes, the argument parsing and the card callbacks live, and the card modules cannot see each other or `:feature:metrics` | ADR-025: every screen lives in `:feature:metrics`; `Routes`/`DetailRoutes` and the `NavHost` entries live in `:app`; the six card modules only gain an `onOpen: (() -> Unit)?` parameter. No feature module imports another and none imports `:core:data` | Resolved 2026-12-19 |
| SC-75 | The definition listed the Play release as phase 11 and the detail screens as post-MVP (`After the MVP`), and DESIGN, X-01 and the backlog milestones all repeated that order; the owner wanted the screens before the release | **The execution order changed: phase 11 runs before phase 12.** Before the renumbering of SC-77 the screens kept number 12 and the release number 11; after it the screens are phase 11 and the release phase 12, so the order and the numbering now agree. The screens are no longer "post-MVP": they are part of the build handed to contacts (`P1`), and the milestones are M4 screens, M5 contacts, M6 post-MVP. ADR-001 is not superseded: its distribution decision is untouched | Resolved 2026-12-19 |
| SC-76 | The mockup requirement defines eight screens, but two owner answers (Q4=B heart rate, Q5=B weight) ask for screens it never designed; nothing said where they go, who owns them or how the navigation item covers them | Two new items: **P11-19** (heart-rate list and day detail) and **P11-20** (weight entry detail), as sub-phase **11.6** in their own pull request **after** P11-18. P11-18 declares all three extra routes in `Routes` but wires only the screens that exist; it asserts the heart-rate card is inert until P11-19. Both screens were described element by element and approved by the owner before this row was written | Resolved 2026-12-19 |
| SC-77 | The owner asked for the two phases to be **renumbered** as well as reordered (screens become phase 11, release becomes phase 12), but README §3 rule 17 and `BACKLOG.md` say item IDs are never renamed, and the two namespaces were both occupied, so a one-directional rename would collide | A **recorded renumbering**, not a silent rename. Old → new: `P12-NN` (screens) → `P11-NN`; `P11-NN` (release) → `P12-NN`; sub-phases `12.x` → `11.x` and `11.x` → `12.x`; task files `docs/tasks/P12.md` ↔ `docs/tasks/P11.md`. The mapping lives in this row and in `docs/tasks/mockup-screens-decisions.md`, **PR #109/#110 and every commit before 2026-12-19 that says `P11-01` refer to the Play declaration (now `P12-01`) and that says `P12-09` to the steps list (now `P11-09`)**. From this row onwards every new reference uses the new numbers; no further renumbering without a new SC row | Resolved 2026-12-19 |
| SC-78 | The owner added a phase (2026-12-27) and asked for the phases to be renumbered so that they are sequential, which §3 rule 17 forbids without a recorded exception | A **recorded renumbering**. Old → new: phase 13 → 12, 14 → 13, 15 → 14, the new phase (planned as 16) → 15, 12 (Play release) → 16; item IDs, sub-phases and task files moved with their phase (`P15-prompt.md` → `P14-prompt.md`). **Commits and pull requests before 2026-12-27 use the old numbers**: their `P12-NN` is now `P16-NN`, and their `P13-NN`, `P14-NN`, `P15-NN` are now `P12-NN`, `P13-NN`, `P14-NN`. SC-75, SC-77 and the renumbering record of `mockup-screens-decisions.md` keep the numbers of their day. Branch names are not rewritten | Resolved 2026-12-27 |
| SC-79 | The owner's manual review of 2026-12-27 changed three behaviours at once (ADR-031, ADR-032): the background sync defaults to **4 hours** instead of 1, the Settings **history range** setting is removed, and **opening a list no longer imports a year** — every list shows 30 days and loads 3 months and then a year from a button at its end | ADR-030 is superseded by ADR-032 and ADR-006 in part by ADR-031; ADR-009 is amended. The definition's decision rows No. 6 and No. 9, its decision log, `docs/DESIGN.md` §6.2/§6.3/§7, `docs/SYNC_ENGINE.md` and the phase-15 task file carry the new behaviour. The owner answered D1-D7 in `docs/tasks/P15.md` §0.4: today on every open, the previous 30 days once per local day, no preemption, the depth remembered per type, the button asking for the history permission, the setting gone, the button shown even when the stretch may be empty, and charts reading only what Room holds | Resolved 2026-12-27 |
| SC-80 | The owner asked (2026-12-29) for a new phase with the decisions on the analysis run `20261228T161529Z`, placed before the Play release, and for the phases to stay sequential | A **recorded renumbering**. Old → new: phase 16 (Play release) → 17; `P16-NN` → `P17-NN` and `docs/tasks/P16.md` → `P17.md`. The **new** phase 16 reuses the `P16-NN` ids, so a `P16-NN` in a commit or pull request dated before 2026-12-29 means today's `P17-NN`. Rows SC-1..SC-79 keep the numbers that were true when written | Resolved 2026-12-29 |
| SC-82 | The owner requested a new quiet-refresh phase before Play release on 2026-12-30 | A **recorded renumbering**. Old → new: Phase 17 (Google Play release) → Phase 18; release item IDs `P17-NN` → `P18-NN`; release spec `docs/tasks/P17.md` → `docs/tasks/P18.md`. New Phase 17 owns `P17-01` and `docs/tasks/P17.md`. SC-80 and documents written before this date retain their historical numbering; current references to release work use Phase 18 / `P18-NN`. | Resolved 2026-12-30 |
| SC-87 | On 2027-01-01 the owner added two tasks to sub-phase 19.4: a plain-language assessment at the top of the report, and export as PDF or Markdown, delivered in PR #214 | `P19-32`..`P19-35` (`docs/tasks/P19.md` section 17, ADR-043). No item is renumbered. |
| SC-88 | On 2027-01-02 the owner added a phase for brief and detailed AI reports before the Google Play release | A **recorded renumbering**. The current Phase 20 (Google Play release) becomes Phase 21; its `P20-NN` items become `P21-NN`, and `docs/tasks/P20.md` becomes `docs/tasks/P21.md`. The new Phase 20 uses `P20-01`..`P20-05` in `docs/tasks/P20.md`. Phase 19 AI analysis is unchanged. Current order: Phase 19 AI analysis → Phase 20 brief/detailed AI reports → Phase 21 Google Play release. Historical rows and artifacts keep the numbers they had when recorded. |
| SC-86 | On 2027-01-01 the owner asked for a fourth sub-phase in phase 19, to improve the AI reports, as a strictly one-off exception | Sub-phase 19.4 (`P19-22`..`P19-31`, `docs/tasks/P19.md` sections 12 to 16). No item is renumbered. It does not set a precedent: another sub-phase needs a new request |
| SC-85 | On 2026-12-31 the owner decided that AI analysis is built **before** the Google Play release | A **recorded renumbering**, superseding the numbers in SC-84 and earlier rows. Phase 20 (AI analysis) → Phase 19, `P20-xx` → `P19-xx`, `docs/tasks/P19.md`; Phase 19 (Google Play release) → Phase 20, `P19-xx` → `P20-xx`, `docs/tasks/P20.md`; sub-phases follow their phase. Execution order: phase 19, then 20. Play declarations and Data safety are revalidated after `P19-18` |
| SC-84 | On 2026-12-31 the owner asked for "After the MVP (P2)" to become Phase 20 and limited it to AI analysis | A **recorded renumbering**. `X-03` → Phase 20 (`P20-01`..`P20-21`, `docs/tasks/P20.md`); the ID `X-03` is retired. `X-00`, `X-02`, `X-04`, `X-05` stay under "Deferred after the MVP". Phase 20 no longer depends on `X-02` or `P19-03` (ADR-037). The `X.md` section for X-03 is replaced by a pointer |
| SC-83 | The owner asked (2026-12-30) for a new Material 3 Expressive phase before the Play release | A **recorded renumbering**. Old → new: Phase 18 (Google Play release) → Phase 19; release item IDs `P18-NN` → `P19-NN`; sub-phases `18.x` → `19.x`; release spec `docs/tasks/P18.md` → `docs/tasks/P19.md`. The **new** phase 18 reuses the `P18-NN` ids and `docs/tasks/P18.md`, so a `P18-NN` in a commit or pull request dated before this row means today's `P19-NN`. Rows SC-1..SC-82 keep the numbers that were true when written | Resolved 2026-12-30 |
| SC-81 | ADR-025 kept every list and detail in `:feature:metrics`, and ADR-020 kept the cards in the per-type modules; the owner moved the screens (2026-12-29, D15) | ADR-034 supersedes ADR-025: each list and detail lives in its type's module, the shared chrome in the new `:core:ui`, and each type module owns its card ViewModel. `:feature:metrics` is deleted; its tests and strings move with their screens | Resolved 2026-12-29 |
| SC-89 | POT-001 of the analysis run `20270102T154119Z`: the stated product requirement asks for an approximately hourly, configurable background sync, while ADR-031 decision 4 and every document that repeated it said 4 hours. The owner resolved it on 2027-01-02 in favour of the requirement | ADR-047 supersedes decision 4 of ADR-031 (its today-first, daily-30-day, no-preemption and changes-log-only decisions stand). The default is 1 hour in `DomainConstants`, `AppSettings`, `SettingsKeys` and the Settings screen, it stays configurable at 15 min / 1 h / 2 h / 4 h, and a stored choice is kept with no migration. The definition's No. 6 row and decision log, `DESIGN.md` §6.2, `SYNC_ENGINE.md` §7 and this file's §4.3 carry the new value | Resolved 2027-01-02 |

## 6. Verifying library facts (do this, never guess)

Library class names in these specs are the **expected** ones. Before using one for the first time in a task:

1. Add the dependency, sync, and open the class (IDE) or run `unzip -l <aar/jar>` / `javap -cp <jar> <class>` on the artifact from `~/.gradle/caches`.
2. If name, package or signature differs from the spec, STOP and report the exact difference (hard stop). Do not pick a similarly named class. For third-party symbols, use the symbol/signature from the verified artifact as an evidence-backed spec correction only after the user approves it; do not silently rewrite canonical contracts.
3. Record non-trivial findings in `docs/VERIFICATION_LOG.md` (new `V-xx` row).

## 7. Definition of Done (applies to every item)

- All steps ticked, every **Done when** line true.
- `./gradlew check` green (from P1-07 onwards). Before then, whatever Gradle tasks exist for the touched module.
- No new warning. No suppression. No `TODO` left in production code, no ignored test, and no intentionally failing owned test.
- Coverage not reduced below the gates.
- Docs listed in the task updated; `BACKLOG.md` status updated.
- One commit with the item ID in the subject.

## 8. Test conventions (all modules)

- Test names: `` `given X when Y then Z` ``.
- One behaviour per test. Arrange / Act / Assert separated by blank lines.
- Coroutine tests: `runTest(StandardTestDispatcher())` or `MainDispatcherRule`; never `Thread.sleep`, never real time.
- Time: `FakeClock` (mutable, `advanceBy(Duration)`), fixed `ZoneId` per test (use `ZoneId.of("UTC")` unless the test is about zones; name zones explicitly: `Asia/Tokyo` for +09:00, `Europe/Madrid` for DST).
- Assertions: AssertK (`assertThat(x).isEqualTo(y)`).
- Flows: Turbine `test { ... }`.
- Fixtures: no random data, no `Instant.now()`. A fixed epoch day for all tests: `2026-12-15` is "today" (`TestDates.TODAY`). Day numbers in scenarios ("day 13") mean `2026-12-<n>`.
- Each production class gets a test class with the same name + `Test`, in the same package under `src/test/kotlin`.

## 9. Execution passes (SC-25)

**Pass 1, milestone M1 (steps vertical slice):** P0-* (P0-09 before UI) → P1-* (order in P1.md) → P2-02, P2-01, P2-03, P2-04, P2-05, P2-06 → P3-01..P3-06, P3-09, P3-08 → P4-01..P4-06 → P4-08/P4-09 device verification → P5-11 → P5-01..P5-04 → P4-07 → P5-12 → P5-13 → P6-01..P6-05, P6-07, P6-08 → P7-00, P7-00b, P7-01..P7-05 → P8-02, P8-06, P8-01, P8-07, P8-09, P8-03, P8-04 → P7-06 → P7-07. V-04a/V-04b gate P5-11, not unrelated domain/Room work. P8-04 validates device cache-first; P5-12 validates the engine checkpoint.
M1 exit: steps sync end to end on the Pixel, cache first then update.

**Pass 2, milestone M2 (all six types):** per type in this order: **calories, weight, exercise, sleep, heart rate**, following the recipe of P5-13: P3-07 (that type's tables) → P2-07 (that type's use cases; P2-08 before weight) → DTO mapper + data source tests (P4-03/P4-06 pattern) → P5-05..P5-09 (that type's syncer; P5-10 in the weight slice **after P6-01**) → P8-08 (that type's card module; P2-07 remains `[~]` but its current-type checklist entry is the concrete dependency, not its global `[x]` status) → P8-09 (add the card). P6-06 after heart rate. A multi-type item uses its own checklist and is never treated as a missing dependency when its current-type entry is done.
M2 exit: the 14 scenarios pass for all six types.

**Then (M3):** P9-*, P10-*.

**Pass 3, milestone M4 (lists and detail screens):** P11-01 (answers and ADRs; nothing else starts before it) → P11-02 → P11-03 → P11-04 → P11-05 → P11-06 → P11-07 → P11-08 → P11-09 → P11-10 → P11-11 → P11-15 (may run in parallel with P11-11) → P11-12 → P11-13 → P11-14 → P11-16 → P11-17 → P11-18 → P11-19 → P11-20. P11-04 depends on P11-01 only; P11-05..P11-08 are the data work; P11-09..P11-17 are the eight screens the requirement defined plus the shared heart-rate card (P11-15, which P11-12 and P11-14 reuse); P11-18 is the first item that edits `:app` navigation; P11-19 and P11-20 are the two screens the owner's answers added (Q4=B, Q5=B) and run after it as one pull request.

**Pass 4, milestone M6 (Play release; after pass 9):** P21-01 → P21-05 → P21-02 → P21-06 → P21-03 → P21-04. It runs after the screens (SC-75) and the phases were renumbered to match that order (SC-77, SC-82, SC-83, SC-88). Phase 17's quiet-refresh work now precedes it. Post-MVP: the remaining X-*.

**Pass 5 (owner review of 2026-12-26):** P14-01 → P14-09 in one pull request, then P14-10 on a device. It runs before the remaining Play-release items.

**Pass 6 (owner review of 2026-12-27):** P15-01 → P15-10, one pull request per sub-phase. It also runs before the remaining Play-release items.

**Pass 7 (owner decisions of 2026-12-29):** P16-01 → P16-28 in the order of the numbers, one pull request per sub-phase (16.1, 16.2, 16.3; P16-01 has its own, separate pull request). It also runs before the remaining Play-release items.

**Pass 8 (owner request of 2026-12-31):** P19-01 → P19-19 in the order of the numbers, one pull request per sub-phase. The remaining Play-release items (phase 21) run after phase 20 (SC-85, SC-88). P19-20 and P19-21 wait for the owner's production decision and precede production promotion (P21-04).

**Pass 9 (owner request of 2027-01-02):** P20-01 → P20-02 → P20-03 → P20-04 → P20-05. It refines the AI prompt and report contract before the Play release (SC-88). P20-05 requires the owner-run provider and device review; provider output is not called verified without it.

Within a pass, never start an item before its **Depends on** items are `[x]`.

---

## 10. Definition of Ready (check before setting `[~]`)

A task is ready only when all of these are true. If one is false, STOP and report which one; do not start.

1. **Dependencies:** every item under **Depends on** is `[x]` in `BACKLOG.md`.
2. **Inputs:** every fact the task needs (id, key, URL, version, name, design value, user decision) is in the repo or in the task text. "The agent chooses" is not an input.
3. **Contracts:** any type, function or file the task creates or changes is named with its exact package, signature and file path, or the task points to the section that defines it.
4. **Files:** the task lists every file it creates or edits (or a rule that generates them, e.g. "one file per type").
5. **Tests:** the task lists the test names and the behaviour each one asserts, either under **Tests** or, for test-first items, inside **Steps**; a test that only checks compilation is labeled as such. A step that says "write tests" without naming them is a spec bug.
6. **Verification:** every **Verify** command has an expected observable result (exit status, text, count, file). Automated checks are scoped to the changed behavior; manual/device checks are explicitly labeled, select the device and state exact commands and observations. Long-running measurements belong only to their measurement/release items, not to routine task verification.
7. **Scope:** the task does not require a new dependency, module boundary, schema change, outward-facing action, or decision that another task owns.
8. **User actions:** any step that needs a human (install, grant, publish, approve) is labeled **User action required** and the task says what to do while waiting.

## 11. Specification lint (documentation changes)

After editing task specifications, run the repository's documentation checks. **The first one no longer
needs running by hand**: `verifyProjectRules` enforces it, so `./gradlew check` and the `rules` job fail when a
backlog item has no `## <id>` section or a section has no backlog item. It lived here as a snippet for
months and seven items drifted without a section before anyone noticed — a check in a document is a check
nobody runs.

**All five checks live in `verifyProjectRules` now**, not in this section: backlog/spec coverage, specification
placeholders, the `example.invalid` guard-fixture rule, internal Markdown links, and the `docs/TESTING.md`
scenario table (every test file it names must exist). Each was exercised by
seeding a violation (an unresolved reference, a deleted section, a placeholder, a `<contact email>` line, a
broken link) and confirming the build fails naming the file and line.

The Ruby snippet below is kept because it prints the coverage count, which the Gradle check does not:

```bash
# Every backlog item has one task heading (post-MVP planning rows are handled by X.md).
ruby -e '
backlog = File.read("BACKLOG.md").scan(/^- \[[ x~!]\] \*\*((?:P\d+|X)-[0-9A-Za-z]+)\*\*/).flatten.uniq
specs = Dir["docs/tasks/P*.md"].flat_map { |f| File.read(f).scan(/^## ((?:P\d+)-[0-9A-Za-z]+)\b/).flatten }
missing = backlog.grep(/^P/) - specs
unknown = specs - backlog
abort "Missing specs: #{missing}; unknown headings: #{unknown}" unless missing.empty? && unknown.empty?
puts "Task coverage: #{backlog.grep(/^P/).length} unique P items"
'

# No absolute workstation paths, unresolved specification placeholders, or executable stubs.
# Search executable task and ADR content. README.md documents this command, so
# including it in its own search would always report the expression above.
! grep -R -n -E '/Users/|<contact email|TODO\("P|val [A-Za-z]+ = \.\.\.' docs/tasks/P*.md docs/tasks/X.md docs/adr
# An intentional example of a release-guard forbidden token must be described as such.
hits=$(grep -R -n -E 'example\.invalid' docs/tasks docs/adr || true)
if [ -n "$hits" ]; then printf '%s\n' "$hits" | grep -v 'must fail when' && exit 1; fi

# Every internal Markdown link target exists.
ruby -e '
Dir["{AGENTS.md,BACKLOG.md,docs/**/*.md}"].each do |file|
  File.read(file).scan(/\]\(([^)#]+)(?:#[^)]+)?\)/).flatten.each do |target|
    next if target.match?(/\A(?:https?|mailto):/)
    path = File.expand_path(target, File.dirname(file))
    abort "Broken link: #{file}: #{target}" unless File.exist?(path)
  end
end
puts "Internal Markdown links: OK"
'
```

A `grep` hit is a finding to fix, not something to exclude silently. These checks complement, not replace, a human consistency review of shared contracts.

## 12. Report template (last step of every item)

```markdown
### <ITEM-ID> <title>

- Status: done | blocked | partial ([!] reason)
- Steps executed: 1..n (list skipped steps and why)
- RED evidence: <test name> failed with <error> before the implementation
- Commands run:
  | command | result (BUILD SUCCESSFUL / failure line) |
- Files changed: <paths>
- Docs updated: <paths>
- Coverage: domain <x>% / engine <y>% (or "not applicable")
- Device evidence: <adb command + observed output, or "not applicable">
- Deviations: <none or exact difference + hard-stop section reference>
- Questions for the user: <none or list>
```

A report without the command/result table is incomplete, even when the change "looks right".
