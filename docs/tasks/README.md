# Task specifications (low-level)

Step-by-step specs for every item in `BACKLOG.md`. They are written so that an agent with limited reasoning can execute them **without making design decisions**. If a task seems to require a decision that is not written here, that is a bug in the spec: STOP and ask the user (see "Hard stops").

- `BACKLOG.md` = what and in which order, and the **only** place where item status lives (`[ ]`, `[~]`, `[x]`, `[!]`).
- `docs/tasks/P<n>.md` = how, for each item. Ticking a step inside a task file is progress inside the item, not item status.
- Sources of truth, in order: `docs/HealthManager_definition.md`, `docs/adr/*`, `AGENTS.md`, then `docs/ARCHITECTURE.md`, `docs/SYNC_ENGINE.md`, `docs/TESTING.md`, then this folder. If this folder contradicts a higher source, the higher source wins and you must report the contradiction.

Files: [P0](P0.md) · [P1](P1.md) · [P2](P2.md) · [P3](P3.md) · [P4](P4.md) · [P5](P5.md) · [P6](P6.md) · [P7](P7.md) · [P8](P8.md) · [P9](P9.md) · [P10](P10.md) · [P11](P11.md) · [X (post-MVP)](X.md)

---

## 1. Execution protocol (every task, no exceptions)

1. Read `AGENTS.md` fully, then this README sections 1-5 and 10-11, then the task file section for your item, then every document the task lists under **Read first**.
2. Check **Depends on**. If any dependency is not `[x]` in `BACKLOG.md`, STOP and report; do not start.
3. Check the task against the **Definition of Ready** (section 10). If a required input is missing or ambiguous, STOP and ask; do not fill the gap with a guess.
4. Set the item to `[~]` in `BACKLOG.md`.
5. Execute **Steps** in order. Do not skip, merge or reorder steps. Do not widen the task: a change outside **Files** needs the user's approval first.
6. For test-first steps: write the tests, run them, and **confirm they fail for the reason stated in the step** (compile error counts only if the step says so; otherwise the failure must be an assertion or `NotImplementedError`). Paste the failing output summary in your report. Only then write production code.
7. Run every command under **Verify** and compare with the stated expected result. Report failures verbatim.
8. Update every file under **Docs to update** in the same change.
9. Set the item to `[x]` only when every **Done when** line is true. A task with a skipped step is not done; mark it `[!]` and say why.
10. Commit once per item (or per sub-item if the file says so). Message format:
   ```
   <ITEM-ID>: <imperative summary under 72 chars>

   <what and why, 1-4 lines>

   Co-Authored-By: <the attribution line given in the session>
   ```
11. **Never push** unless the user asks in the current conversation. Never open PRs, never touch Play Console.
12. Report in Spanish (Peninsular) using the template of section 11.

## 2. Hard stops (stop, report, wait for the user)

Stop immediately and ask when any of these happens. Do not "work around" them.

- A task needs information that is not in the repo or in the task (an applicationId, a key, a URL, a version, a name).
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
15. Never add the `INTERNET` permission (no health data leaves the device in v1; see SC-08).
16. Never create files under `docs/es/` or translated docs.
17. Never rename an item ID, reuse a removed ID, or renumber.
18. Never edit an Accepted ADR to change its decision. Supersede it with a new ADR and ask the user first.

## 4. Canonical names (use exactly these)

### 4.1 Identity and layout

| Thing | Value |
| --- | --- |
| applicationId (release) | `com.ruizurraca.healthmanager` (D-01; same as v1) |
| applicationId (debug) | `com.ruizurraca.healthmanager.debug` (`applicationIdSuffix = ".debug"`) |
| Base package | `com.ruizurraca.healthmanager` (SC-01) |
| Module packages | `<base>.core.model`, `<base>.core.domain`, `<base>.core.database`, `<base>.core.healthconnect`, `<base>.core.data`, `<base>.core.designsystem`, `<base>.core.testing`, `<base>.feature.onboarding`, `<base>.feature.dashboard`, `<base>.feature.metrics`, `<base>.feature.settings`, `<base>.feature.steps`, `<base>.feature.heartrate`, `<base>.feature.sleep`, `<base>.feature.weight`, `<base>.feature.calories`, `<base>.feature.exercise`, `<base>.app` for `:app` classes (`HealthManagerApplication`, `MainActivity`) in `<base>` itself |
| Source roots | `src/main/kotlin`, `src/test/kotlin`, `src/androidTest/kotlin`, `src/testFixtures/kotlin` |
| Gradle project paths | `:app`, `:core:model`, `:core:domain`, `:core:database`, `:core:healthconnect`, `:core:data`, `:core:designsystem`, `:core:testing`, `:feature:onboarding`, `:feature:dashboard`, `:feature:metrics`, `:feature:settings`, `:feature:steps`, `:feature:heartrate`, `:feature:sleep`, `:feature:weight`, `:feature:calories`, `:feature:exercise` (18 modules in total, ADR-020); included build `build-logic` |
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
| `HR_DETAIL_RETENTION` | 30 days | ADR-011 |
| `HR_BUCKET` | 5 minutes | ADR-011 |
| `SLEEP_OVERLAP_THRESHOLD` | 0.5 (of the shorter session) | ADR-008 |
| `WEIGHT_DUPLICATE_WINDOW` | 10 minutes | ADR-008 |
| `HR_MINUTE_WINDOW` | 1 minute | ADR-008 |
| `NAP_START_FROM` / `NAP_START_TO` | 09:00 / 20:00 local | ADR-013 |
| `NAP_MAX_DURATION` | strictly less than 3 hours | ADR-013 |
| `SPLIT_NIGHT_MAX_GAP` | strictly less than 2 hours | ADR-013 |
| `SYNC_MAX_RETRIES` | 3 | definition §7 |
| `DEFAULT_SYNC_INTERVAL` | 1 hour (minimum allowed by WorkManager: 15 minutes) | ADR-006 |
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
| `:core:database` | `:core:model` |
| `:core:healthconnect` | `:core:model` |
| `:core:data` | `:core:model`, `:core:domain`, `:core:database`, `:core:healthconnect` |
| `:core:designsystem` | nothing (no `:core:model`, no `:core:domain`; SC-43) |
| `:core:testing` | `:core:model`, `:core:domain` |
| `:feature:*` | `:core:model`, `:core:domain`, `:core:designsystem` |
| any module, **test configurations only** | `:core:testing`; `testFixtures(project(":core:healthconnect"))` is allowed to `:core:data` tests only |
| `:app` main configurations | every module **except** `:core:testing` |
| `:core:data` test configurations | `:core:testing`, `testFixtures(project(":core:healthconnect"))` |

`:core:domain` exposes `:core:model` with `api(...)`. Every other dependency is `implementation(...)`.

If P10-01 is approved, the added `:baselineprofile` module (an `com.android.test` module) depends on `:app` only; it is exempt from the table above and is added to the rule task by P10-01.

**Feature modules never depend on each other** (ADR-020). `:feature:dashboard` defines the screen with composable slots; `:app` fills them with the cards of `:feature:steps`, `:feature:heartrate`, `:feature:sleep`, `:feature:weight`, `:feature:calories`, `:feature:exercise`.

## 5. Open decisions and spec conflicts (user must answer before the blocked tasks)

**These are the places where the existing docs are silent or contradict each other.** Each has a proposed default. Task **P0-08** presents them to the user; until the user answers, every task marked "Blocked by" must not start. After the user answers, record the answers in the table below (change `Proposed` to `Decided <date>`), and add an ADR when the answer changes a closed decision.

Rows SC-26 to SC-42 were added during the 2026-12-13 refinement pass: they record contradictions found after the first draft and the resolution applied to the task files **in the same change**. They do not need a user decision; if the user disagrees with one, it becomes a normal `D-xx` question before the affected task starts.

### 5.1 Decisions (D)

| ID | Question | Proposed default | Blocks | Status |
| --- | --- | --- | --- | --- |
| D-01 | applicationId | `com.ruizurraca.healthmanager` (found in v1 `app/build.gradle.kts` at commit `fcc8466`; confirm it is the one on Google Play) | P1-01 | Proposed |
| D-02 | Old app signing key / upload key location, and the **last `versionCode` published on Play** (v1 repo shows `versionCode = 2`, `versionName = "1.0.1"`; Play may be higher) | user supplies | P0-05, P10-05, P11 | Open |
| D-03 | Versions of AGP, Gradle, Kotlin, KSP, Hilt, Room 3, Compose BOM, WorkManager, Turbine, AssertK, Robolectric, detekt, Spotless, Kover (definition requires AGP >= 8.9.1, `compileSdk 36`, `connect-client 1.1.0`, `connect-testing 1.0.0-alpha04`, Room `androidx.room3` 3.0.x). v1 used AGP 9.x; the definition says 8.9.1+ | agent proposes a table with source URLs (official release notes), user approves | P1-01 | Open |
| D-04 | Test stack | JUnit 4 + `kotlin.test` + AssertK + Turbine + Robolectric. JUnit 5 is **not** used anywhere (Robolectric, Compose UI Test, `MigrationTestHelper`, `work-testing` need JUnit 4) | P1-08 | Proposed |
| D-05 | Formatter/linter | detekt + **Spotless with ktlint** (the plain ktlint Gradle plugin did not cover main sources on AGP 9 in v1) | P1-07 | Proposed |
| D-06 | Where settings live (sync interval, history range, onboarding flags, pending revocation prompts, last reminder) | Preferences DataStore (`androidx.datastore:datastore-preferences`) behind `SettingsRepository` | P2-05, P3-09 | Proposed |
| D-07 | Charts library | Vico (decided by ADR in P8-02) | P8-02 | Proposed |
| D-08 | SQLCipher artifact/driver that works with Room 3 `SQLiteDriver` | verify in P3-05 and P9-06; record in `docs/VERIFICATION_LOG.md` as V-07 | P3-05, P9-06 | Open |
| D-09 | Non-functional requirements (P0-04): UI languages, dark theme, accessibility baseline | Languages: English (default) + Spanish (`values-es`). Dark theme: follows system. Dynamic color: enabled on Android 12+. Accessibility: every interactive element >= 48 dp, every icon has a `contentDescription` or is decorative, contrast AA, layouts survive 200 % font scale, TalkBack reads each card as one logical unit | P0-04, P7 | Proposed |
| D-10 | Public URL where the privacy policy is hosted | user decides | P9-05, P11-02 | Open |
| D-11 | Which `.idea` files stay in git | none (`.idea/` fully ignored; remove tracked files from the index) | P0-06 | Proposed |
| D-12 | One feature module per data type; how the Dashboard composes the cards; fate of `:feature:metrics` | App composes via slots; `:feature:metrics` kept (post-MVP detail). Recorded as ADR-020 | P1-05, P8-01 | Decided 2026-12-13 |

### 5.2 Spec conflicts (SC) and how this folder resolves them

| ID | Conflict found in the docs | Resolution used by these tasks (needs user OK in P0-08) |
| --- | --- | --- |
| SC-01 | `AGENTS.md` says packages are `com.<applicationId>.<module>`, but the applicationId already starts with `com.` | Base package equals the applicationId; module packages are `<base>.core.model`, etc. |
| SC-02 | `:core:testing` is documented as an Android library, but `:core:domain` is a pure JVM module and cannot put an Android library on its test classpath | `:core:testing` becomes a Kotlin JVM module (`healthmanager.jvm.library`). Everything it holds (fakes, `FakeClock`, `MainDispatcherRule`, model builders) is pure Kotlin. Changes only the module type, not boundaries |
| SC-03 | Test builders such as `aStepsRecord(day = 13, count = 1200)` must produce Health Connect SDK `Record` objects for `FakeHealthConnectClient`, but no HC type may leave `:core:healthconnect` | SDK-record builders live in `:core:healthconnect/src/testFixtures` (names `aSdkStepsRecord`, ...). `:core:data` tests may use `testImplementation(testFixtures(project(":core:healthconnect")))`. Model-level builders (`aStepsRecord` returning domain/DTO types) live in `:core:testing`. Production code never sees SDK types outside `:core:healthconnect` |
| SC-04 | Scenarios 12, 13, 14 depend on components built after P5-01 | In P5-01 write all 14 test classes against **stubs** whose bodies are `TODO("P<id>")`. They must fail with `NotImplementedError`. Each later task turns its scenarios green |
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
| SC-16 | `HealthConnectDataSource.changes(token)` has no type parameter | The token itself encodes the record types requested at `changesToken(type)`. The mapping `HealthDataType -> set of SDK record classes` lives in `:core:healthconnect` (STEPS: StepsRecord; CALORIES: TotalCaloriesBurnedRecord + ActiveCaloriesBurnedRecord; EXERCISE: ExerciseSessionRecord; SLEEP: SleepSessionRecord; WEIGHT: WeightRecord; HEART_RATE: HeartRateRecord + RestingHeartRateRecord) |
| SC-17 | `sync_state` in the definition has no column for "permission missing" or for import progress, but `TypeSyncState` (phase, progress) needs both | Add columns `permission_missing INTEGER NOT NULL DEFAULT 0`, `import_total_blocks INTEGER`, `import_completed_blocks INTEGER`; update the definition's table in P3-01 |
| SC-18 | Rules say "every migration has its own test" but nothing says when versioning starts | Until the first build is distributed to anyone besides the developer (P11-03) the schema stays at **version 1** and is edited in place (regenerate the exported JSON; reinstall the app with `adb uninstall`). From the first distributed build onwards every schema change bumps the version and ships a migration with its test |
| SC-19 | `RestingHeartRateRecord` is read (definition) but no table stores it, and deletions only carry the id | New table `resting_heart_rate_record` (P3-07); update the definition's table list in P3-07 |
| SC-20 | The docs never say where Hilt `@Module`s live | All `@Module` classes live in `:app`, package `com.ruizurraca.healthmanager.di` (`TimeModule`, `CoroutinesModule`, `DatabaseModule`, `HealthConnectModule`, `DataModule`, `DomainModule`, `WorkModule`). Classes with `@Inject constructor`, `@HiltViewModel`, `@HiltWorker` stay in their own module |
| SC-21 | Duplicate-flag columns are not in the definition's tables | `duplicate_of TEXT NULL` on `exercise_session`, `sleep_session`, `weight_record`; `is_duplicate INTEGER NOT NULL DEFAULT 0` on `heart_rate_sample` (P3-07) |
| SC-22 | A page of changes is a set of upserts and a set of deletions, but the SDK returns them in order | The `:core:healthconnect` mapper keeps the **last** change per record id: an id upserted then deleted in the same page appears only in `deletedIds`; an id deleted then upserted appears only in `upserts` (P4-03) |
| SC-23 | `HealthConnectDataSource.aggregateDaily(type, days, zone)` has a `zone` parameter, but Health Connect period aggregation takes `LocalDateTime` ranges and needs no zone | Remove the `zone` parameter from the contract (definition and ARCHITECTURE updated in P4-03). Requires user approval in P0-08 because it edits a documented contract |
| SC-24 | Sleep must be "cross-checked against `SLEEP_DURATION_TOTAL`" but nothing says what to do on a mismatch | Diagnostic only: difference above 60 s logs a count (`sleep cross-check mismatch days=<n>`), no state change (P5-08) |
| SC-25 | Execution order: backlog says phases 2-8 for steps first, then repeated per type, but some items (P2-07, P2-08, P3-07, P5-05..P5-10, P6-06, P8-08) belong to the second pass | Section 9 fixes the passes |
| SC-26 | Backup: P1-06 sets `allowBackup="true"` + `dataExtractionRules`, P9-04 and P11-03 assert `allowBackup="false"` | `allowBackup="true"` with `dataExtractionRules` excluding `database`, `sharedpref` and `file` domains for `<cloud-backup>` and `<device-transfer>`. `allowBackup=true` is Android's default; the exclusions are the mechanism AGENTS.md names. P1-06, P9-04 and P11-03 are aligned to this and the `P9-04`/`P11-03` assertions change to "the rules exclude the database", not `allowBackup == false` |
| SC-27 | The definition and BACKLOG name the calories model `CaloriesDaily`; P2-01 names it `DailyCalories` | `DailyCalories` everywhere (matches `DailySteps` and the `daily_calories` table); definition, ARCHITECTURE and BACKLOG are corrected in the same change |
| SC-28 | P7-02 puts `HealthPermissionRequester` in `:core:domain` with `ActivityResultContract`, but `:core:domain` is a pure JVM module and cannot reference Android types; features cannot depend on `:core:healthconnect` | Features never launch the system dialog themselves. The ViewModel emits `RequestPermissions(permissions: Set<String>)`; the **route composable receives an `onRequestPermissions: (Set<String>) -> Unit` callback** created in `:app` with `HealthPermissionContractProvider().contract()`. `Set<String>` is a plain Kotlin type, so nothing Android leaks into `:core:domain`. P7-02, P7-04 and P9-02 use this mechanism |
| SC-29 | P3-05 creates `TimeModule`/`CoroutinesModule`; P7-00b creates `ClockModule`/`DispatchersModule`/`ApplicationScopeModule` as "the only place" | Hilt modules live only in `:app/di` and are created once: `TimeModule` (Clock + `() -> ZoneId`), `CoroutinesModule` (qualifiers and application scope), `DatabaseModule`, `HealthConnectModule`, `DataModule`, `DomainModule`, `WorkModule`. P7-00b creates only `DomainModule`; the others already exist |
| SC-30 | P3-05 names the key API `getOrCreatePassphrase()`; P9-06 calls `getOrCreateKey()` | `DatabaseKeyManager.getOrCreatePassphrase(): ByteArray` and `deleteKey()`; P9-06 is corrected |
| SC-31 | P8-08 maps exercise types through "an exhaustive enum from `:core:model`", but P2-01 forbids such an enum | `:core:model` gets `enum class ExerciseType(val code: Int, val labelKey: String) { OTHER(0, "exercise_type_other"), RUNNING(...), WALKING(...), BIKING(...), STRENGTH(...), SWIMMING(...), YOGA(...), UNKNOWN(-1, "exercise_type_other") }`; the six codes are **verified against the SDK constants in P4-03** (hard stop if a constant differs). Every other int maps to `UNKNOWN`. The label strings live in each card's `strings.xml`; the card uses a `when` over the enum (exhaustive, no `else`) |
| SC-32 | Freshness thresholds exist twice: `AgeBucket` (P2-04) and `AgeText` (P8-06) | One domain type only: `AgeBucket` (`JustNow`, `Minutes(n)`, `Hours(n)`, `Days(n)`). `:core:designsystem` formatting takes `AgeBucket` and returns the localized string; `AgeText` is removed from P8-06 |
| SC-33 | P3-03 appends a page with `StepsChangePage` (token mandatory); P5 defines `PageUpdate` (token and cursor optional) | `StepsChangePage` carries `nextToken: String?`, `tokenObtainedAtEpochMs: Long?`; `apply(page, cursor: CursorUpdate? = null, extraDirtyDays: Set<LocalDate> = emptySet())` writes the token only when non-null, always writes the cursor when non-null, enqueues the extra days. `PageUpdate` is the engine-level input; each syncer maps it to its applier |
| SC-34 | Several domain ports are used by later tasks but not declared: permission snapshot, revoke, settings reset, units override | `HealthAccessRepository` adds `suspend fun permissionState(): PermissionState` and `suspend fun revokeAllPermissions()`; `SettingsRepository` adds `suspend fun resetToDefaults()`, `suspend fun setUnitsOverride(units: UnitSystem?)`; `AppSettings` adds `val unitsOverride: UnitSystem?`; P3-09 stores it under key `units_override` (absent = system) |
| SC-35 | `verifyProjectRules` is owned by P1-05, but P7-00, P8-08 and P10-03 describe adding patterns "to P1-04" | P1-05 owns the task and the full pattern list (README §4.4 rules, SC-28/SC-35 patterns, `Color(0x` outside `core/designsystem/.../theme/`, migration file/test parity in P10-03). Later tasks add patterns by editing that task, not by creating a second rule task |
| SC-36 | P10-01 adds a `:baselineprofile` module, so "18 modules" stops being true | The module is added only with the user's approval; when approved, README §4.1, BACKLOG P1-05 and any "18 modules" sentence are updated to 19. Until then the docs keep 18 |
| SC-37 | P5-12 allows "today total" in a debug **log**, contradicting README §3 rule 7 | No health value is ever logged. The debug experiments screen may **display** counts and one user-facing total on the device screen; the screen is `src/debug` only and its text is never written to logcat |
| SC-38 | `aggregateDaily` still carries `zone: ZoneId` in the definition and ARCHITECTURE; `isHistoryReadAvailable` is missing from both; several contracts (`SyncFailure`, `TypeSyncState`, `SyncReport`) exist only in P2-01 | Definition and ARCHITECTURE are corrected in the same change as this folder: no `zone` parameter, `isHistoryReadAvailable` present, and the P2-01 model block copied into both |
| SC-39 | BACKLOG P0-01 says "19 ADRs"; the repository has 20 and P0-04 adds ADR-021 | The item title says "20 ADRs (ADR-001..ADR-020)"; P0-04 creates ADR-021 and P8-02 creates ADR-022. No ADR is renumbered |
| SC-40 | X.md is a planning stub, but the user asked for every task to be executable | X items stay **non-executable** until a detailed task file exists. X.md defines, per item, the prerequisites, the deliverables and the questions that must be closed first; the execution protocol (section 1) applies only after the detailed file is written and reviewed by the user |
| SC-41 | Tasks add V-06..V-10 to the verification log, but its table has only V-01..V-05 | `docs/VERIFICATION_LOG.md` gains V-06 (fake client capabilities, P4-06), V-07 (SQLCipher driver, D-08/P9-06), V-08 (installDebug, P1-07b), V-09 (connected instrumentation, P1-07b), V-10 (formatter coverage, P1-07b), all `Open` until closed by their task |
| SC-42 | P9-02 lets the user pick a 1-year history range, but the engine caps the import at 30 days without the history permission; nothing says what a stored range above the permission means | The stored range is the **desired** range; the engine always uses `min(storedRange, NO_HISTORY_WINDOW)` when the history permission is missing. Settings disables the options above 30 days while the permission is missing, and the hint says the choice applies to the next full import. No hidden second value is stored |
| SC-43 | P8-06 puts `HmFormatters` in `:core:designsystem`, but that module may not depend on `:core:model`/`:core:domain` (README §4.4), so it cannot see `UnitSystem`, `AgeBucket` or the domain types | Formatters are pure Kotlin in `:core:domain` (`...core.domain.format`), which features already depend on. `LocaleProvider` is a domain interface implemented in `:app/di`. `:core:designsystem` keeps only visual components and takes already-formatted strings |
| SC-44 | `:app`'s composition of the dashboard (hero + five cards in the slots) had no owning item | New item **P8-09** (`:app` dashboard composition) with its composition test. It is added to `BACKLOG.md` and to the pass-1/pass-2 order of section 9 |
| SC-45 | P9-05 asks for a test that "fails until the URL is set", which would keep `./gradlew check` red for every later task (P10, P11) | Guards that depend on a value owned by a later task are **build-type or property conditional**, never a permanently failing test. The privacy-policy placeholder is caught by a `verifyProjectRules` check that fails only when the Gradle property `hm.release=true` is set (the release bundle path in P11-03); `./gradlew check` stays green in development. Same rule for any other "test fails until X" guard |
| SC-46 | P2-07 (card use cases) depends on its type's syncer and the syncer depends on P2-07: a cycle in the pass-2 order | Split each type's P2-07 work in two commits: the pass-through `Observe<Type>UseCase` before the syncer (it is what the syncer's data flow needs) and the `Observe<Type>CardUseCase` right after the syncer. Both belong to P2-07, which stays `[~]` until the heart-rate card exists. This is the only allowed "start before dependencies are `[x]`" exception and it is written in P2-07 |

### 5.3 Backlog additions introduced by this folder

`P0-08`, `P3-08`, `P3-09`, `P6-08`, `P7-00`, `P7-00b`, `P8-06`, `P8-07`, `P8-08`, `P8-09`, plus the post-MVP `X-00`. Items added later by a refinement pass are tagged `*(added)*` in `BACKLOG.md` with the date of the pass; they are never renumbered.

## 6. Verifying library facts (do this, never guess)

Library class names in these specs are the **expected** ones. Before using one for the first time in a task:

1. Add the dependency, sync, and open the class (IDE) or run `unzip -l <aar/jar>` / `javap -cp <jar> <class>` on the artifact from `~/.gradle/caches`.
2. If name, package or signature differs from the spec, STOP and report the exact difference (hard stop). Do not pick a similarly named class.
3. Record non-trivial findings in `docs/VERIFICATION_LOG.md` (new `V-xx` row).

## 7. Definition of Done (applies to every item)

- All steps ticked, every **Done when** line true.
- `./gradlew check` green (from P1-07 onwards). Before then, whatever Gradle tasks exist for the touched module.
- No new warning. No suppression. No `TODO` left in production code (except the allowed `TODO("P<id>")` stubs of P5-01, which later items remove).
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

**Pass 1, milestone M1 (steps vertical slice):** P0-* → P1-* (order in P1.md) → P2-02, P2-01, P2-03, P2-04, P2-05, P2-06 (sets the domain coverage gate to 90) → P3-01..P3-06, P3-09, P3-08 → P4-01..P4-09 (steps only; DTOs for other types are declared but unused) → P5-01..P5-04, P5-11, P5-12 (sets the engine coverage gate to 90), P5-13 → P6-01..P6-05, P6-07, P6-08 → P7-00, P7-00b, P7-01..P7-07 → P8-02, P8-01, P8-03..P8-06, P8-07 (steps card), P8-09 (compose the dashboard; one card at this point).
M1 exit: steps sync end to end on the Pixel, cache first then update.

**Pass 2, milestone M2 (all six types):** per type in this order: **calories, weight, exercise, sleep, heart rate**, following the recipe of P5-13: P2-07 (that type's card use case; P2-08 before the first dedup type, weight) → P3-07 (that type's tables) → DTO mapper + data source tests (P4-03/P4-06 pattern) → P5-05..P5-09 (that type's syncer; P5-10 with weight) → P8-08 (that type's card module) → P8-09 (add the card to the composition; the test count grows by one). P6-06 (heart rate retention) after heart rate.
M2 exit: the 14 scenarios pass for all six types.

**Then (M3):** P9-*, P10-*, then P11-* (M4). Post-MVP: X-*.

Within a pass, never start an item before its **Depends on** items are `[x]`.

---

## 10. Definition of Ready (check before setting `[~]`)

A task is ready only when all of these are true. If one is false, STOP and report which one; do not start.

1. **Dependencies:** every item under **Depends on** is `[x]` in `BACKLOG.md`.
2. **Inputs:** every fact the task needs (id, key, URL, version, name, design value, user decision) is in the repo or in the task text. "The agent chooses" is not an input.
3. **Contracts:** any type, function or file the task creates or changes is named with its exact package, signature and file path, or the task points to the section that defines it.
4. **Files:** the task lists every file it creates or edits (or a rule that generates them, e.g. "one file per type").
5. **Tests:** the task lists the test names and the behaviour each one asserts, either under **Tests** or, for test-first items, inside **Steps**; a test that only checks compilation is labeled as such. A step that says "write tests" without naming them is a spec bug.
6. **Verification:** every **Verify** command has an expected observable result (exit status, text, count, file), and it can run in seconds. Device steps name the exact adb command and what to see.
7. **Scope:** the task does not require a new dependency, module boundary, schema change, outward-facing action, or decision that another task owns.
8. **User actions:** any step that needs a human (install, grant, publish, approve) is labeled **User action required** and the task says what to do while waiting.

## 11. Report template (last step of every item)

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
