# HealthManager v2 — Defect and Improvement Specification

Audience: an LLM (or human) implementing the fixes. Every item gives: **Where** (exact file), **Problem**, **Evidence**, **Fix** (step by step), **Test** (red first, per AGENTS.md TDD rule).

Generated: 2026-12-15, branch `task/subphase-8-3-polish` (HEAD `ad049f0`), read-only analysis.

## 0. Ground rules for whoever applies this document

Read `AGENTS.md` first. Non-negotiable rules that affect every fix below:

1. `git checkout -b task/<name>` BEFORE the first edit. Never edit on `main`.
2. One branch + one PR per sub-phase; one commit per task. Group the fixes below by the **Suggested PR grouping** in section 12.
3. TDD: write the failing test first and see it fail for the right reason.
4. No `Co-Authored-By` trailer in commits (AGENTS.md overrides any default).
5. Update docs in the same commit (`docs/SYNC_ENGINE.md`, `BACKLOG.md`, `docs/VERIFICATION_LOG.md`, READMEs if behaviour changes). Keep `README.md` and `README.es.md` in sync.
6. Run `./gradlew check` and `tools/ci-local.sh` before committing. Never pipe Gradle through `tail`/`head` when judging the exit code.
7. Never `@Suppress` detekt/lint to get green.
8. Chat replies to the user: Peninsular Spanish. Code, comments, commits, docs: English.
9. Never log health values. Counts and exception class names only.
10. Do not add dependencies or change module boundaries without asking.

## 1. Baseline observed (what was actually run)

| Check | Result |
| --- | --- |
| `./gradlew check --continue` | BUILD SUCCESSFUL (detekt, spotless, lint, tests, kover, verifyProjectRules all pass) |
| `./gradlew :app:assembleRelease` | BUILD SUCCESSFUL (R8 on, `proguard-rules.pro` empty) |
| Gradle deprecation | `ReportingExtension.file(String)` deprecated, removed in Gradle 10 (comes from a plugin or build-logic; see item 11.1) |
| Emulator `Pixel_9_Pro` (API 37) | Debug APK installs and launches, no crash. Observed: title overlaps the status bar (item 5.1); "Allow access" button does nothing (item 4.2); relaunch goes back to onboarding (item 4.1). Emulator was stopped afterwards |

Conclusion: the build is green but the **runtime wiring is incomplete or wrong in many places**. Green CI does not mean the app works: most defects below are invisible to the existing tests because they live in `:app` DI wiring and in code paths no test composes.

Severity legend: **S1** crash or permanent data loss/corruption. **S2** feature does not work. **S3** wrong in edge cases. **S4** quality/maintainability.

---

## 2. S1 — Crashes and permanent failure modes

### 2.1 Uncaught exception in the foreground sync crashes the process

- **Where:** `app/src/main/kotlin/com/ruizurraca/healthmanager/sync/ForegroundSyncRegistration.kt` (`scope.launch { observer.onForeground() }`), `app/.../di/CoroutinesModule.kt` (`applicationScope`), `HealthManagerApplication.kt` (`scope.launch { legacyCleanup.runOnce(); backgroundSync.start() }`).
- **Problem:** `ApplicationScope` is `CoroutineScope(SupervisorJob() + Dispatchers.Default)` with **no `CoroutineExceptionHandler`**. An exception escaping `launch` goes to the thread's uncaught handler and kills the app. `SyncEngine.syncAll` lets syncer exceptions propagate (`SecurityException`, `IOException`, `RemoteException`, `IllegalArgumentException` from an expired token, `HealthConnectUnavailableException`, any Room exception). `SyncCoordinator` only catches `SyncRunFailure`, which nothing throws (see 2.2). Every foreground entry after a failure can therefore crash the app.
- **Same hole in `HealthManagerApplication.onCreate`:** the comment says "If it throws, the flag stays unset and the next launch retries", but a throw in `legacyCleanup.runOnce()` is uncaught and crashes at startup; because the flag stays unset it crashes on **every** launch (crash loop).
- **Fix:**
  1. In `CoroutinesModule.applicationScope`, add `CoroutineExceptionHandler` that logs only the exception class name via `SyncLogger` (inject it or pass a lambda) and does not rethrow. Do not log `message` (it may contain data).
  2. In `ForegroundSyncRegistration`, wrap the body: `runCatching`-style `try { observer.onForeground() } catch (e: CancellationException) { throw e } catch (e: Exception) { /* already classified and published by coordinator; swallow */ }`.
  3. In `HealthManagerApplication.onCreate`, wrap `legacyCleanup.runOnce()` in `try/catch (e: Exception)` (rethrow `CancellationException`), and call `backgroundSync.start()` **regardless** of whether cleanup failed only if the design allows it; otherwise skip start but do not crash. Document the choice in `docs/ARCHITECTURE.md`.
- **Test:** `:app` unit test (Robolectric not needed): build `ForegroundSyncRegistration` logic through a testable function taking a `suspend () -> Unit`; assert that a thrown `IOException` does not propagate. For the scope handler: launch a failing coroutine in the provided scope and assert the test process survives and the handler recorded the class name.

### 2.2 `SyncCoordinator`: joiners hang forever, `Failed` status never published

- **Where:** `core/data/src/main/kotlin/com/ruizurraca/healthmanager/core/data/sync/SyncCoordinator.kt`.
- **Problem A (hang):** `sync()` creates `claim = CompletableDeferred()`. It is completed only on success or `SyncRunFailure`. Any other `Throwable` (including `CancellationException` when WorkManager stops the worker, `IOException`, `IllegalArgumentException`) leaves `claim` incomplete. `finally` clears `inFlight`, but callers that already joined are suspended in `joined.await()` **forever** (leaked coroutines; a periodic worker joining a hung run never finishes).
- **Problem B (dead error path):** `SyncRunFailure` is never constructed anywhere in production code (grep: only `catch`/`is` uses). So `SyncStatus.Failed` is never emitted and `classify()` is never used by the engine. The dashboard error banner can never appear.
- **Fix:**
  1. Replace the `try/catch` in `sync()` with:
     ```kotlin
     try {
         val report = execute(trigger, onStatus)
         claim.complete(report)
         return report
     } catch (e: CancellationException) {
         claim.cancel(e)            // joiners get cancelled instead of hanging
         throw e
     } catch (e: Throwable) {
         claim.completeExceptionally(e)
         throw e
     } finally { mutex.withLock { if (inFlight === claim) inFlight = null } }
     ```
  2. In `execute()`, catch `Exception` (not `CancellationException`) from `runner.run`, call `classify(error)`, publish `SyncStatus.Failed(lastRun, failure)`, then throw `SyncRunFailure(failure, error)`. Keep `SecurityException` semantics decided in 3.4.
  3. Make `SyncRunFailure` the only exception type callers (`SyncWorker`, foreground observer) must handle; update `SyncWorker` accordingly (2.4).
  4. Joiners must not run `finally` mutation; only the owner clears `inFlight` (already true).
- **Test:** coordinator tests: (a) owner throws `IOException`, a joiner started during the run receives the same exception (use `CompletableDeferred` gate in a fake `SyncRunner`); (b) owner cancelled, joiner is cancelled not hung (`withTimeout` guard); (c) failure publishes `SyncStatus.Failed` with the classified reason.

### 2.3 Expired changes token makes sync fail forever (no resync is wired)

- **Where:** `core/data/.../sync/StepsPageMapping.kt:52` (`require(!page.tokenExpired)`), same pattern in `calories/CaloriesPageMapping.kt:42`, `weight/WeightPageMapping.kt:43`, `sleep/SleepPageMapping.kt:44`; all `*Syncer.incremental()`; unused `ResyncPlan.kt`, `OrphanReconciliation.kt`.
- **Problem:** Health Connect tokens expire after ~30 days. When expired, the mapper throws `IllegalArgumentException`. No syncer catches it (they catch only `IOException`, `RemoteException`, `SQLiteFullException`, `SecurityException`), `sync_state` is not updated, the stored token stays the expired one, and **every subsequent run throws again**. BACKLOG marks P5-04 (expired token resync) as done, but `ResyncPlan` and `OrphanReconciliation` are not referenced by any production code (grep confirms). `docs/SYNC_ENGINE.md` §4 describes behaviour that does not exist.
- **Fix:**
  1. Introduce `class ChangesTokenExpiredException : Exception()` in `:core:data` (sync package). Replace each `require(!page.tokenExpired)` with `if (page.tokenExpired) throw ChangesTokenExpiredException()`.
  2. In each syncer's `incremental()`, catch it and call a new `resync()` that: computes `ResyncPlan.window(lastSuccessAt, now, historyGranted, capDays)`; requests a **new token first**; re-reads the window page by page (see 3.1); applies pages with `reconciliationWindow` set so `OrphanReconciliation` deletes local ids in the window that the SDK did not return **for the same record class**; marks every day of `ResyncPlan.dirtyDays(zone)` dirty; drains; stores the new token; marks success. The applier already supports `reconciliationWindow`/`seenIds` (`StepsChangeApplier.deletionIds`).
  3. Implement once as a shared helper to avoid five copies (see 10.1).
  4. Add `SyncFailure` mapping so an unexpected `IllegalArgumentException` is not swallowed (see 3.4).
- **Test:** the acceptance scenario for expired token in `docs/TESTING.md` (scenario list). Engine test asserts Room final state: records outside the SDK result inside the window are deleted, records outside the window are untouched, new token stored, dirty days drained.

### 2.4 `SyncWorker` does not handle all failures

- **Where:** `core/data/.../work/SyncWorker.kt`.
- **Problem:** catches `SecurityException`, `IOException`, `IllegalArgumentException` only. `HealthConnectUnavailableException` (an `IllegalStateException`), Room/SQLite exceptions and `RemoteException` propagate; WorkManager marks the run failed (and logs a stack trace that may include messages). `CancellationException` handling is implicit.
- **Fix:** after item 2.2 the only domain exception is `SyncRunFailure`. Map in the worker: `Transient`/`StorageError`? → `Result.retry()` only for `Transient`; `PermissionMissing`, `Unavailable`, `Unexpected` → `Result.success()` (log class name). Always rethrow `CancellationException`.
- **Test:** `work-testing` `TestListenableWorkerBuilder` with a fake coordinator throwing each `SyncRunFailure` variant; assert `Result`.

### 2.5 Hilt/Application: potential `lateinit` order issue

- `HealthManagerApplication.onCreate` calls `foregroundSync.register()` synchronously and starts a coroutine for the rest. Acceptable, but `ProcessLifecycleOwner` `onStart` can fire before `BackgroundSyncController.start()` completes. No bug today; add a comment. Low priority (S4).

---

## 3. S1/S2 — Sync engine correctness

### 3.1 Paged reads read only the first page (data silently dropped)

- **Where:** every syncer `initialImport()` / `incremental()`: `StepsSyncer.kt` (`dataSource.read(type, TimeWindow(...), null, CLASSES)`), `CaloriesSyncer.kt`, `WeightSyncer.kt`, `ExerciseSyncer.kt`, `SleepSyncer.kt`, `HeartRateSyncer.kt`. Data source: `core/healthconnect/.../HealthConnectDataSourceImpl.kt` (`READ_PAGE_SIZE = 1000`, returns `HcRecordsPage.nextPageToken`).
- **Problem:** `read()` returns at most 1000 records and a `nextPageToken` (also used to advance across record classes). **No code anywhere consumes `nextPageToken`** (grep: only defined in `HcPages.kt` and produced in the data source). Each 7-day block therefore keeps only the first 1000 records. Steps totals stay right (aggregate API), but stored records, exercise sessions, sleep sessions, weight and heart-rate samples are incomplete. Heart-rate series and wearable step records exceed 1000 per week easily.
- **Fix:** add to `:core:data` a helper:
  ```kotlin
  internal suspend fun HealthConnectDataSource.readAll(
      type: HealthDataType, window: TimeWindow, classes: Set<HcRecordClass>,
      onPage: suspend (HcRecordsPage) -> Unit,
  ) {
      var token: String? = null
      do {
          val page = read(type, window, token, classes)
          onPage(page)
          token = page.nextPageToken
      } while (token != null)
  }
  ```
  Apply each page via the existing applier (each page its own transaction; the import cursor must only advance after the **last** page of the block, so pass `CursorUpdate` only with the final page; intermediate pages pass `cursor = null`). Replace all single `read(...)` calls.
- **Test:** `FakeHealthConnectClient`/fake data source returning 3 pages for one block; assert all records exist in Room and `import_completed_blocks` advanced once.

### 3.2 `Clock.systemUTC()` makes every "device zone" fallback UTC

- **Where:** `app/.../di/TimeModule.kt` (`clock() = Clock.systemUTC()`), used as `zone = { clock.zone }` in `SyncModule.kt` and `SyncRunnersModule.kt`; `StepsPageMapping.localDate` falls back to `zone` when the record has no offset.
- **Problem:** `Clock.systemUTC().zone` is `UTC`. Records without an offset get a `local_date` computed in UTC instead of the device zone (e.g. Spain UTC+1/+2: evening steps land on the wrong day). The `deviceZone: () -> ZoneId` provider exists in `TimeModule` but is not used by the syncers. Also `StepsSyncer.zone` default `{ clock.zone }` hides the bug in tests (`FakeClock` zone).
- **Fix:**
  1. Inject `() -> ZoneId` (the existing provider, dynamic, so travel/DST changes are seen) into every syncer provider: replace `zone = { clock.zone }` with `zone = deviceZone`. Add a Hilt qualifier or a typealias to avoid ambiguity of the function type.
  2. Remove the default `zone = { clock.zone }` parameter defaults in syncers so the compiler forces the choice.
  3. Keep `Clock.systemUTC()` only for instants.
- **Test:** syncer wiring test with a `Clock` in UTC and a zone provider returning `Europe/Madrid`: a record without offset at 23:30 local stored with the correct `local_date`.

### 3.3 Interrupted initial import discards the stored token (lost changes)

- **Where:** `StepsSyncer.initialImport()` (same in Calories, Weight, Exercise, Sleep): `val token = dataSource.changesToken(type, CLASSES)` is requested at the start of **every** run, including a resume.
- **Problem:** On resume, the new token replaces the one stored by the first block. Changes made between the two token requests to records in blocks already imported are never seen (the old token range is dropped).
- **Fix:** at the top of `initialImport()`: `val token = store.get(type)?.changesToken ?: dataSource.changesToken(type, CLASSES)` when `importWindowStartEpochMs != null` (a resume), else request a new one. The persisted window logic already exists.
- **Test:** simulate interruption after block 1; second run must call `changesToken` zero times and keep the original token.

### 3.4 Exception classification gaps in syncers

- **Where:** the identical `try/catch` in the six `*Syncer.sync()` functions.
- **Problem:** only `SecurityException`, `IOException`, `RemoteException`, `SQLiteFullException` update `sync_state`. Any other exception (`IllegalStateException`, `IllegalArgumentException`, other `SQLiteException`) leaves `last_error` stale, so the UI shows a healthy state while sync fails. `SecurityException` path sets `markPermissionMissing` but also rethrows, which (with 2.1) crashes.
- **Fix:** centralise in one function `suspend fun <T> TypeSyncer.guarded(type, store, mapper, block)` that catches `Exception` (rethrow `CancellationException`), maps through `SyncExceptionMapper`, calls `store.markFailure`, rethrows as `SyncRunFailure`. Add `ChangesTokenExpiredException` handling before it (2.3). Delete the six duplicated catch blocks.
- **Test:** one parameterised test per exception class asserting `sync_state.last_error`.

### 3.5 One failing type aborts all remaining types

- **Where:** `SyncEngine.syncAll` — `forEach { syncer.sync(trigger) }` with no isolation.
- **Problem:** a failure in steps prevents calories, weight, exercise, sleep, heart rate from syncing in that run. Design says "Sync is sequential per type", not "stop on first failure".
- **Fix:** wrap each `syncer.sync` in `try/catch` (rethrow `CancellationException`), collect `failures: Map<HealthDataType, SyncFailure>` into `SyncReport` (add a field), continue. After the loop, if `failures.isNotEmpty()` and `ran.isEmpty()` throw `SyncRunFailure` for the first; otherwise return the report so the UI shows per-type errors. Keep retries per 3.6.
- **Test:** steps syncer throws, others still appear in `report.ran` and their Room data exists.

### 3.6 Retry/backoff is specified but not implemented

- **Where:** `SyncFailureMapping.kt` (`RetryPolicy`, `AttemptCounter`, `isRetryable`), `TypeSyncRunner.kt`. Grep shows **zero production references** to `AttemptCounter`, `RetryPolicy.BACKOFF`, `isRetryable`, `TypeSyncRunner`.
- **Problem:** BACKLOG P5-11 says "backoff, up to 3 retries" is done. It is dead code. Also `TypeSyncRunner` (the "exact order" runner) is unused: real syncers re-implement the sequence.
- **Fix:** either wire retry into the engine's per-type loop (use `AttemptCounter`, `delay(RetryPolicy.BACKOFF.millisForAttempt(n))` injected via a `delayFn: suspend (Long) -> Unit` so tests don't sleep; retry only `isRetryable()`), or delete the dead classes and correct BACKLOG/SYNC_ENGINE. Prefer wiring. Delete `TypeSyncRunner` if unused after refactor (and its test) or make syncers use it.
- **Test:** engine test with `StandardTestDispatcher` virtual time: Transient x2 then success → 3 attempts, delays 1 s and 2 s; Quota/Storage not retried.

### 3.7 Heart rate: samples are never persisted; token discarded; incremental window wrong

- **Where:** `app/.../di/SyncRunnersModule.kt` `heartRateSyncer`: `applySamples = { emptySet() }`. `HeartRateSyncer.kt`.
- **Problem (S2, silent):** The DI stub returns an empty set, so heart-rate samples are never written to `heart_rate_series`/`heart_rate_sample`. The resolver then has nothing to summarise. The syncer reports success. Further: `dataSource.changesToken(type, classes)` result is thrown away (no token stored, no changes API used); `incremental()` re-reads only `now-24h` (anything changed earlier, and every deletion, is never seen; a series is "replaced as a block" per AGENTS.md but no applier exists for it); resting heart rate is read only on the initial import; `markSuccess` is reported regardless. `docs/BACKLOG` P5-09 says some parts are "not implemented" but not that persistence is a stub.
- **Fix:** create `HeartRateChangeApplier` in `:core:database` (mirror `WeightChangeApplier`): conditional upsert of series, replace samples as a block, `RestingHeartRateEntity` upsert, deletions by id (read stored dates first), dirty days, token in the same transaction. Provide it in `SyncRunnersModule` instead of the stub; use the changes API for incremental like the other types; handle `tokenExpired` as in 2.3. Do not ship a type syncer registered with a no-op.
- **Guard against regressions:** add a unit test in `:app` (Hilt-free) or `verifyProjectRules` check that fails if a DI provider passes `{ emptySet() }`/`{ }` as a persistence lambda.
- **Test:** syncer test asserts Room contains the samples after sync, and an updated series replaces its samples.

### 3.8 `historyGranted` uses feature availability, not the permission

- **Where:** `SyncModule.kt`/`SyncRunnersModule.kt`: `historyGranted = { dataSource.isHistoryReadAvailable() }`; `HealthConnectDataSourceImpl.isHistoryReadAvailable()` returns `getFeatureStatus(FEATURE_READ_HEALTH_DATA_HISTORY) == AVAILABLE`.
- **Problem:** the feature being available on the device does not mean the user granted `READ_HEALTH_DATA_HISTORY`. Without the grant, reading beyond 30 days before first grant throws `SecurityException`/returns nothing, and the import window is 365 days.
- **Fix:** `historyGranted = { HealthPermissions.HISTORY in dataSource.grantedPermissions() }` (the constant exists in `core.healthconnect.HealthPermissions`, already used by `HealthAccessRepositoryImpl`). Same for `ResyncPlan.window(historyGranted)`.
- **Test:** wiring test: permission absent → window capped at 30 days.

### 3.9 Hard-coded 30-day default history in syncers

- `StepsSyncer.HISTORY_WINDOW`/`HeartRateSyncer.DEFAULT_HISTORY` default to 30 days while docs say 365 default when granted. The real value comes from settings (`SettingsKeys.DEFAULT_HISTORY_RANGE_DAYS`); verify it is 365 and remove the duplicate constants so there is one source of truth.

### 3.10 `SyncEngine.recompute` bypasses the mutex

- **Where:** `SyncEngine.kt` `recompute()` calls `syncer.sync("recompute")` without `mutex.withLock`.
- **Problem:** can run concurrently with `syncAll` on the same type → double drain, interleaved dirty-day clearing.
- **Fix:** wrap in `mutex.withLock`. Also: the engine's own `Mutex` plus the coordinator's `Mutex` are two layers; document which one is process-wide (AGENTS.md says one process-wide Mutex) and make `SyncEngine` take the single shared instance via DI.
- **Test:** `recompute` started during `syncAll` waits for completion.

### 3.11 `DailyAggregator` / `aggregateDaily` limits

- `HealthConnectDataSourceImpl.metricsFor` throws `IllegalArgumentException("daily aggregation is not implemented for $type yet")` for any type other than steps/calories. Fine today, but a call for the other types crashes (as the exception is uncaught, see 2.1). Return an explicit sealed failure or document in `docs/ARCHITECTURE.md` "Adding a data type".
- `aggregateDaily` converts `Long` metrics to `Double` and back to `Long` for steps (`toLong()`): precision is fine below 2^53. No action.

### 3.12 `StepsPageMapping.toChangePage` treats non-steps records as deletions

- **Where:** `StepsPageMapping.kt`: `deletions = page.records.filterNot { it is HcStepsRecord }.map(HcRecord::id)`.
- **Problem:** a record page never contains deletions. If another record class ever appears, its ids would be deleted from `steps_record`. Replace with `emptyList()` and a `require` that all records are `HcStepsRecord`.

### 3.13 `HealthConnectClientProvider` cache is not thread safe

- `cached` is a plain `var` read/written from several IO threads. Mark `@Volatile` or guard with a lock. Also `runCatching` swallows `CancellationException` (not a suspend function here, low risk).

---

## 4. S2 — App shell and onboarding do not work end to end

### 4.1 Start destination ignores `StartDestinationPolicy`

- **Where:** `MainActivity.kt` calls `HmApp()`; `Routes.kt` `HmApp(start = StartDestination.ONBOARDING)` default; `StartDestinationPolicy` is imported but never called.
- **Problem (confirmed on device):** a user who completed onboarding sees onboarding again on every launch.
- **Fix:** create `AppViewModel` (`@HiltViewModel`) in `:app` exposing the resolved `StartDestination` from `SettingsRepository.settings` + `HealthAccessRepository.permissionState()` through `StartDestinationPolicy`. Show a blank themed splash (no spinner after first emission, per principle 5) until the first value, using `installSplashScreen`-style hold or a null state. Pass the result to `HmApp`.
- **Test:** Compose UI test composing the **real** entry point (AGENTS.md rule): onboarding completed → dashboard route.

### 4.2 Permission request is a no-op

- **Where:** `Routes.kt` `OnboardingRoute(onFinished = {...}, requestPermissions = { })`; `OnboardingRoute.kt` never receives `permissionState`; the contract provider `HealthPermissionContractProvider` exists but is never used (grep shows `createRequestPermissionResultContract` only in its own file).
- **Problem (confirmed on device):** tapping "Allow access" does nothing. Users can never grant permissions, so nothing ever syncs. BACKLOG P7-07 acknowledges "needs the Activity contract", but P7-02/P7-04 are marked done.
- **Fix:**
  1. In `OnboardingRoute` use `rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract())` (obtain the contract through `HealthPermissionContractProvider`, injected from `:app`; features must not import the SDK, so pass a `() -> ActivityResultContract<Set<String>, Set<String>>` or a launcher lambda from `:app`).
  2. Launch with `healthAccess.permissionsToRequest(HealthPermissionRequest(...))`.
  3. On result call `viewModel.on(OnboardingEvent.PermissionResult(state, systemWillAskAgain))` after `refreshPermissionState()`.
  4. Pass the live `PermissionState` to the background step instead of `null` (today `permissionState` is always `null`, so `backgroundFeatureAvailable` is forced `false`).
  5. Health Connect stops showing the dialog after two denials; `systemWillAskAgain` must be computed (if no dialog appears, direct the user to Health Connect settings via `HealthConnectClient.getHealthConnectManageDataIntent`).
- **Test:** fake contract returning a granted set; assert state moves to granted. Manual: `adb shell pm grant` is not enough, test the real dialog on the emulator/Pixel (P7-07).

### 4.3 Wrong callbacks finish onboarding

- **Where:** `OnboardingRoute.kt`: `onOpenPrivacyPolicy = { onFinished() }`, `onOpenHealthConnect = { onFinished() }`, `onOpenSettings = { onFinished() }`, `onSkipBackground = { }`.
- **Problem:** "Privacy policy", "Open Health Connect" and "Open settings" buttons navigate to the dashboard without completing onboarding; "Skip background" does nothing, so the step cannot be skipped.
- **Fix:** privacy → open an `ACTION_VIEW` intent to the hosted URL (BuildConfig field, P9-05) or an in-app screen; Open Health Connect → intent to the HC package / Play listing (`HealthConnectClient.getHealthConnectManageDataIntent` / market intent with `queries` already in the manifest); Open settings → `Settings.ACTION_APPLICATION_DETAILS_SETTINGS`; skip → `BackgroundDecision.SKIPPED` then proceed. Only `onFinish` navigates to the dashboard.

### 4.4 Navigation back stack and placeholder screens

- **Where:** `Routes.kt`.
- **Problems:** (a) `navController.navigate(Routes.DASHBOARD)` without `popUpTo(Routes.ONBOARDING){ inclusive = true }`: Back returns to onboarding. (b) The dashboard route renders `DashboardUiState.initial` and empty slots; `DashboardViewModel` is not a `@HiltViewModel` and is never created, so freshness, sync status and banners never show. (c) `Routes.SETTINGS` renders the dashboard again. (d) Imports use fully-qualified names inline.
- **Fix:** add `popUpTo` + `launchSingleTop`; make `DashboardViewModel` `@HiltViewModel` with `@Inject` and provide `upstream: Flow<DashboardState>` via a Hilt binding in `:app` (use `ObserveDashboardUseCase`); obtain it with `hiltViewModel()` (never `viewModel()`); collect with `collectAsStateWithLifecycle()`; wire `onRefresh/onBannerAction`. This is backlog P8-09; do the hero (`StepsCard`) now as BACKLOG says. Settings must be a distinct placeholder (P9) or hidden until it exists.
- **Test:** compose the real route with Hilt (`HiltAndroidTest` or Robolectric) so a missing `@HiltViewModel` fails.

### 4.5 Permission state is never refreshed outside onboarding

- **Where:** `HealthAccessRepositoryImpl.observePermissionState()` = `snapshot.filterNotNull()`; only `OnboardingViewModel` calls `refreshPermissionState()`.
- **Problem:** `BackgroundSyncController` (combines `observePermissionState()`) never emits for a returning user (snapshot stays null), so the periodic worker and the expiry reminder are **never scheduled** after a cold start; revocation is never detected (`revokedTypes` stays empty).
- **Fix:** call `healthAccess.refreshPermissionState()` (a) once in `HealthManagerApplication` before `backgroundSync.start()`, (b) on every `ProcessLifecycleOwner` `onStart` before syncing, and (c) on activity `ON_RESUME` (returning from the HC permission screen). Make `observePermissionState()` seed itself by refreshing on first collection.
- **Test:** controller test: returning user (onboarding completed, background granted) → `scheduler.schedule` called without any onboarding interaction.

### 4.6 `OnboardingViewModel` loses step on process death

- `_step` is a plain `MutableStateFlow`; use `SavedStateHandle` for the step. Also `initialize()` is called from `LaunchedEffect(Unit)`, fine. S3.

---

## 5. S3 — UI / UX / accessibility

### 5.1 Edge-to-edge content draws under the system bars (confirmed on device)

- **Where:** `MainActivity.enableEdgeToEdge()` with screens that apply no insets (`PermissionScreen`, `RationaleScreen`, `AvailabilityScreen`, `BackgroundStepScreen`, `DashboardScreen`). Screenshot: the title overlaps the clock/status icons; the bottom has no navigation-bar padding.
- **Fix:** wrap the NavHost content (or each screen's root) with `Modifier.safeDrawingPadding()` or use a `Scaffold` and apply its `innerPadding`; scrollable columns use `verticalScroll` or `LazyColumn` with `contentPadding(WindowInsets.safeDrawing.asPaddingValues())`. Verify at 200 % font scale (AGENTS.md); the content must scroll (no clipping).
- **Test:** `@Preview` + a Compose UI test asserting the title's top bound >= status bar inset (Robolectric with `WindowInsets` override).

### 5.2 Theme and window background

- **Where:** `AndroidManifest.xml`: `android:theme="@android:style/Theme.Material.Light.NoActionBar"`.
- **Problem:** forces a light window background and light system defaults before Compose draws: a white flash when the user is in dark mode (Compose theme itself follows the system, verified). No `windowBackground` matching `HmTheme`.
- **Fix:** define `Theme.HealthManager` in `res/values/themes.xml` and `values-night/themes.xml` (parent `Theme.Material3.DayNight.NoActionBar` or `android:Theme.DeviceDefault.DayNight` to avoid adding a dependency) with `android:windowBackground` equal to the design-system background tokens; use it in the manifest. Add `androidx.core:core-splashscreen` only after asking (dependency not in the catalog).

### 5.3 `@Suppress("FunctionNaming")` on every composable

- AGENTS.md forbids suppressing detekt findings. Fix the config instead: in `config/detekt/detekt.yml` set `naming > FunctionNaming > ignoreAnnotated: ['Composable']` (supported option). Then remove all `@Suppress("FunctionNaming")` (8 files: `Routes.kt`, `OnboardingRoute.kt`, `DashboardScreen.kt`, `StepsCard.kt`, `RationaleScreen.kt`, `BackgroundStepScreen.kt`, `AvailabilityScreen.kt`, `PermissionScreen.kt`). `LongParameterList` on `DashboardScreen` should be fixed by grouping parameters into a state/callbacks holder, not suppressed.

### 5.4 Missing accessibility affordances

- Check that every `Not granted` row and icon-only element has `contentDescription`/`semantics`; header text uses `heading()` semantics; touch targets >= 48 dp. P10-04 is open; track here so the screens get it before P10.

### 5.5 Notifications permission flow

- Manifest declares `POST_NOTIFICATIONS`, but there is no runtime request (grep for `POST_NOTIFICATIONS` outside the manifest). `ReminderNotifierImpl` must check `NotificationManagerCompat.areNotificationsEnabled()` / permission before notifying and must create the channel first. Verify and add a request at the moment the reminder is first useful (after onboarding), with rationale. Lint may otherwise flag `MissingPermission`.

---

## 6. S2/S3 — Data, schema and storage

### 6.1 Database is not encrypted yet (known, P9-06) — keep the guards honest

- `DatabaseModule` uses `AndroidSQLiteDriver()`. `app/build.gradle.kts` also depends on `androidx.sqlite:sqlite-bundled` which is **unused** (adds native libs to the APK). Remove it until the SQLCipher work needs a bundled driver, or document why it stays. Ask before touching dependencies (AGENTS.md).
- `AndroidManifest.xml` has `allowBackup="true"` with `dataExtractionRules` only; since `minSdk 34` the rules are honoured, but add `android:fullBackupContent`-free confirmation: also set `android:allowBackup="false"` unless a backup is wanted (health data app; privacy rules say DB excluded). Mark P9-04 as effectively done by the XML but verify with `adb shell bmgr`/`dumpsys backup` in the manual matrix.
- Reminder: SECURITY: `docs/PLAY_RELEASE.md` Data Safety must say data is not encrypted until P9-06 ships. Do not release before.

### 6.2 `versionCode = 1` vs replacing v1

- `app/build.gradle.kts`: `versionCode = 1`. `docs/REPLACING_V1.md` requires the update to outrank v1. Record the v1 last `versionCode` (P0-05 says recovered) and set `versionCode` strictly greater; add a `verifyProjectRules` check that `versionCode` > the documented v1 value. Without this the update installs as "downgrade" and fails.

### 6.3 Release signing and R8 rules

- `proguard-rules.pro` is empty. R8 passes today, but Hilt/WorkManager/Room3/Health Connect reflection paths are untested in release. Run the release APK on the emulator (needs a debug-signed variant or `apksigner` with a throw-away key; do **not** commit keys) and run the manual smoke test: launch, onboarding, one sync. Add rules only for real R8 failures (as the file's comment says) and record them in `docs/VERIFICATION_LOG.md`.

### 6.4 Legacy cleanup flag semantics

- `LegacyCleanup.runOnce()` sets the flag after cancelling work; `SettingsRepositoryImpl.resetToDefaults()` sets `LEGACY_CLEANUP_DONE = cleanupDone ?: true` → if the cleanup never ran, reset marks it done without running it. Use `cleanupDone ?: false`.

### 6.5 `SettingsRepositoryImpl.toSettings`: invalid stored values silently replaced by defaults — acceptable; but `setSyncInterval` `require` throws `IllegalArgumentException` from a coroutine called by UI later (P9): catch and show validation, not crash.

---

## 7. S3 — Domain / model edge cases to test

1. `ResyncPlan.window`: when `historyGranted = false`, `reach = maxOf(start, now - 30d)` — good; add a test for `lastSuccessAt = null` with `capDays > 30` and not granted.
2. `ResyncPlan.dirtyDays` uses `atZone(zone)`; pass the **device zone** (see 3.2), not `clock.zone`.
3. `DayAssigner` with null offsets must use the same zone provider as 3.2 (verify callers).
4. `SyncCoordinator.execute` throttle: `trigger != MANUAL` — `PERIODIC` runs at the hour boundary are never throttled in practice; `FOREGROUND` within 5 min of the last **success** is skipped, but if every run fails, the throttle never engages and each foreground retries (consider throttling on last **attempt** for FOREGROUND only, store `lastAttemptAt`).
5. `Freshness`: >24 h warning when `lastSuccessAt` is null must show "never synced", not "older than 24 h" (verify in `FreshnessEvaluator` tests).

---

## 8. S3 — Process and repository hygiene

1. `core/domain/bin/` and `core/testing/bin/` contain IDE-compiled output (including copies of `*.kt` under `bin/test`). They are git-ignored (`bin/`) but present on disk and confuse greps. Delete them locally (`rm -rf core/*/bin`) and add `**/bin/` to editor exclusions. Do not commit.
2. `AGENTS.md` says `connect-testing` **1.0.0-alpha04**; `gradle/libs.versions.toml` and `docs/VERSIONS.md` say **alpha03** (with the reason: alpha04 forces connect-client 1.2.0-alpha05). Fix `AGENTS.md` line 66 to alpha03.
3. `BACKLOG.md` marks P5-04, P5-11 (and P5-09 partially) done although the code is dead/stubbed (2.3, 3.6, 3.7). Re-open them, or add explicit "not wired" notes; BACKLOG must reflect reality (AGENTS.md "docs stay in sync").
4. `BACKLOG.md` P7-00 has the same sentence duplicated ("Tokens, theme, typography, contrast and the icon licence..."); delete the duplicate.
5. `.claude/commands/new_build_version.md` (P1-07c) still open: adapt or delete.
6. `StepsSyncer` has `@Inject constructor` with function-typed parameters Hilt cannot satisfy; it is built manually in `SyncModule`. Remove `@Inject` (a future accidental `@Binds` would fail at build time confusingly).
7. DI modules use fully-qualified class names inline (dozens in `SyncModule.kt`, `SyncRunnersModule.kt`, `WorkModule.kt`, `Routes.kt`, syncers). Replace with imports; ktlint does not catch it. Also `SyncExceptionMapper { }` creates the mapper with a **no-op logger** in every syncer provider, so `logFailure` never records; inject the real `SyncLogger` (provided in `WorkModule`).
8. `app/build.gradle.kts` lacks `buildFeatures`/BuildConfig for the privacy-policy URL and API-key plumbing mentioned in AGENTS.md; add when P9-05 starts.

---

## 9. S4 — Structural improvements (do after the S1/S2 fixes)

### 9.1 Deduplicate the six syncers
`StepsSyncer`, `CaloriesSyncer`, `WeightSyncer`, `ExerciseSyncer`, `SleepSyncer`, `HeartRateSyncer` repeat: initial import loop, resume window, `incremental` loop, `effectiveWindow`, the catch ladder, `drainPendingDays`. Extract an abstract `ChangesBasedSyncer<Page>` (or composition with a `TypeAdapter` interface: `mapRecords`, `mapChanges`, `apply`, `drain`). Fixes 2.3, 3.1, 3.3, 3.4 once instead of six times. Keep each public constructor stable for tests.

### 9.2 Make dead code visible
After 3.6/2.3, run the Kover report and list classes with 0 % production usage (`TypeSyncRunner`, `OrphanReconciliation`, `ResyncPlan` today). The 90 % engine gate counts them as "covered" by their own tests, which inflates the metric. Add a `verifyProjectRules` check or a detekt `UnusedPrivateMember`/custom rule is not enough; use a periodic manual grep documented in `docs/TESTING.md`.

### 9.3 Test gaps worth adding (cheap, high value)
- A Hilt graph test (`HiltAndroidTest` or at least a Dagger component validation) in `:app` that builds `SingletonComponent` and resolves `SyncCoordinator`, `SyncEngine`, `BackgroundSyncController`: catches wiring bugs like 3.7 and 3.2.
- A "composition root" test that launches `MainActivity` (Robolectric) and asserts no crash with: no HC installed, HC installed without permissions, all permissions granted.
- Engine scenario tests for 3.1 (multi-page), 2.3 (expired token), 3.5 (failure isolation).

### 9.4 Observability
`SyncLogRecorder` keeps 50 lines in memory only; nothing displays them. Either add the debug bench (debug source set) or note it as future work. Ensure logs contain no dates/values (current messages are class names).

---

## 10. Backlog consistency (docs to edit with the code)

| Doc | Required update |
| --- | --- |
| `BACKLOG.md` | Re-open P5-04, P5-11, P5-09 (or annotate); add new items for sections 2-4 under the right phases; mark P7-02/P7-04 as "UI done, contract not wired" |
| `docs/SYNC_ENGINE.md` | §4 resync, §8 retry: describe what is wired after the fix; page-follow rule; failure isolation per type |
| `docs/ARCHITECTURE.md` | Exception policy (who catches what); zone provider rule; start destination wiring |
| `docs/VERIFICATION_LOG.md` | Record emulator observations: title/status-bar overlap, no-op permission button, onboarding repeats on relaunch (this analysis, 2026-12-15) |
| `docs/INCIDENTS.md` | Optional INC-003: "green CI hid unwired DI (empty-set persistence stub, no-op permission launcher)" plus the guard from 9.3 |
| `AGENTS.md` | Fix connect-testing alpha03 (8.2) |
| `README.md` / `README.es.md` | Only if user-visible behaviour changes; keep both in sync |

## 11. Minor build observations

1. Gradle deprecation: `ReportingExtension.file(String)` (removal in Gradle 10). Find the caller with `./gradlew help --warning-mode all --stacktrace` and replace by `getBaseDirectory().file(...)`; likely in `build-logic` or a plugin (Kover/detekt). If it is a third-party plugin, record it in `docs/VERSIONS.md` and re-check when upgrading.
2. `QualityConventionPlugin` uses `ruleName!!`; replace with a non-null structure (cosmetic).
3. `lint.checkReleaseBuilds = true` but CI runs only `lintDebug`; `lintVitalRelease` ran inside `assembleRelease` and passed. Consider adding `lintRelease` to the `lint` job (cheap).
4. `ksp.incremental=false` in `gradle.properties` makes builds slower; re-test periodically with the current KSP (2.3.15) and drop it if the snapshot bug is gone.

## 12. Suggested PR grouping and order

Each bullet = one commit (one task), in this order; the PR is the sub-phase.

**PR A — "Stop crashes" (do first)**
1. 2.1 exception handler + guarded launches (+ tests)
2. 2.2 coordinator completion semantics and `SyncRunFailure` emission
3. 2.4 worker result mapping
4. 3.10 `recompute` under mutex

**PR B — "Sync correctness"**
5. 3.2 device zone provider into syncers
6. 3.8 history permission check
7. 3.1 page-following helper (all six syncers)
8. 3.3 token reuse on resume
9. 3.4 central guarded wrapper (+ 9.1 extraction if done here)
10. 2.3 expired-token resync (wires `ResyncPlan`, `OrphanReconciliation`)
11. 3.5 per-type failure isolation, 3.6 retry wiring
12. 3.7 heart-rate applier and real persistence; 3.12, 3.13, 6.4 small fixes

**PR C — "App shell works end to end"**
13. 4.5 permission refresh at start/resume
14. 4.2 permission launcher, 4.3 callbacks
15. 4.1 start destination, 4.4 back stack + dashboard ViewModel (P8-09 hero)
16. 5.1 insets, 5.2 theme/window background, 5.3 detekt config, 5.5 notifications

**PR D — "Hygiene and docs"**
17. 8.x, 6.2 versionCode, 6.3 release smoke test, 10 docs, 11 build notes

## 13. Verification checklist after each PR

- `./gradlew check` → `BUILD SUCCESSFUL`; `tools/ci-local.sh` → all twelve jobs PASS.
- Emulator smoke (select the device explicitly, stop the emulator when done): install `:app:installDebug`, pre-grant with `adb -s <serial> shell pm grant com.ruizurraca.healthmanager.debug android.permission.health.READ_STEPS`, insert records with Health Connect Toolbox, verify: no crash on foreground/background switch, relaunch lands on the dashboard (4.1), the permission dialog appears (4.2), title is below the status bar (5.1).
- `adb logcat -d | grep -E "FATAL|AndroidRuntime"` is empty.
- Never leave the emulator running: `adb -s <serial> emu kill`.
