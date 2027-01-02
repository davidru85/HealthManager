# Verification log

Open questions the documentation does not answer. Verify on a real device (Pixel 9 Pro, Health Connect Toolbox) and record the outcome here. If the result changes the design, add or update an ADR.

| ID | What to verify | Why it matters | Phase | Status | Result / date |
| --- | --- | --- | --- | --- | --- |
| V-01 | Does an auto-delete in Health Connect surface as a `DeletionChange` for that id? | P5-14; ADR needed if it is indistinguishable from a manual delete | 1 | Open - needs the app auto-delete period set and Health Connect to run its own schedule (up to a day) | Set the shortest period that removes a 4-month-old record; re-run `Changes (last token)` the next day. The bench is installed and working on the AVD, so this is one day of waiting, not blocked work. |
| V-02 | Do changes to records **outside** the readable window appear in `Changes` when the history permission is not granted? | Decides whether a backfill older than 30 days is invisible (onboarding note) or storable | 1 | Closed | **They appear.** Bench on the AVD (`availability: AVAILABLE`, `granted: 9 of 10`): `Token steps` returned `present=true`; `Changes (last token)` returned `upserts=0 deletions=0 expired=false`; one Steps record was inserted with the Toolbox; the same token then returned **`upserts=1 deletions=0`**. Decision rule applies: appeared, so store them; nothing to change. |
| V-03 | Is the readable window counted from the old app first grant or from now? | P4-04 window maths | 1 | Open - needs the v1 app installed with Health Connect permissions | Install the v1 APK on the AVD, then `Read steps last 30 days` and `Read steps last 60 days`; compare the earliest record with the Toolbox. The emulator has no v1 install and no history older than today. |
| V-04 | Exception classes for background read without permission (V-04a) and for exhausted quota (V-04b) | P5-11 `SecurityException` mapping; `SYNC_ENGINE.md` section 8 | 1 | Closed | **V-04a: no exception.** Background read permission withheld (`granted: 9 of 10`), `Read in 15 s` then Home, wait, reopen: `read in 15s: no exception`. The emulator grants background reads implicitly, so this device cannot produce the `SecurityException` path; a physical Pixel with the permission explicitly denied is the only way to observe it. **V-04b: no exception in the bound.** `quota loop: 5000 calls, no exception`, so no quota class was observed and none is guessed. Consequence for P5-11: map `SecurityException` to `PermissionMissing` and quota to `QuotaExceeded` by type, with no substring heuristics, and record that the quota class is unobserved on this device. |
| V-05 | Are Room 3 migration testing utilities available? | Phase 10 migration tests depend on it | 1 | Closed | **Yes, and they run on the JVM under Robolectric.** `androidx.room3:room3-testing:3.0.3` ships `androidx.room3.testing.MigrationTestHelper` (a JUnit 4 `TestWatcher`) with `createDatabase(version)` / `runMigrationsAndValidate(version, migrations)`, backed by `SQLiteDriverMigrationTestHelper`; the constructor is `(Instrumentation, File databaseFile, SQLiteDriver, KClass<out RoomDatabase>, () -> RoomDatabase, List<AutoMigrationSpec>)`. Requirements found: the exported schemas must be test assets (add `projectDir/schemas` to the `test` source set), and the `File` argument is the **database file**, not the schema directory. Probe test: `core/database/.../MigrationHelperProbeTest.kt` creates version 1 from `schemas/.../ProbeDatabase/1.json`. 2026-12-13 |
| V-06 | What does `FakeHealthConnectClient` support: changes paging/`hasMore`, token expiry, paging with `pageToken`, `aggregateGroupByPeriod`, permission errors, `features.getFeatureStatus`? | Decides which test decorators P4-06 must write (SC-11) | 4 | Closed | **Probed in P4-03/P4-06 with `connect-testing 1.0.0-alpha03`.** Supported: insert/update/delete, `getChangesToken`/`getChanges` with `hasMore` and page size (`pageSizeGetChanges`), `expireToken(token)` → `changesTokenExpired`, `readRecords` with `pageToken`, `FakePermissionController.grant/revoke/replace` (the fake grants **every** permission by default, so partial grants need a decorator). **Not supported / not trustworthy:** `aggregateGroupByPeriod` is not a faithful aggregator and the fake assigns its own record ids (`testHCidN`) ignoring the metadata id from `MetadataTestHelper`. Consequences: `AggregatingHealthConnectClient` and a record-id-preserving decorator are required in test fixtures; tests must assert counts, not fabricated ids. 2026-12-14 |
| V-07 | Which SQLCipher artifact and Room 3 `SQLiteDriver` work on Android with `androidx.room3`, and with which key format (passphrase bytes vs raw key)? | Blocks P3-05/P9-06 (D-08) | 9 | Closed | **`net.zetetic:sqlcipher-android` 4.22.0, `net.zetetic.database.sqlcipher.driver.SQLCipherDriver`, raw key bytes.** Verified with `javap` on the cached AAR: the driver implements `androidx.sqlite.SQLiteDriver` and its constructor is `(byte[], SQLiteDatabaseHook, DatabaseErrorHandler)`, so a `ByteArray` is the raw key and a `String` would run through SQLCipher's own derivation. Two behaviours came from measurement, not assumption: **the native core must be loaded explicitly** (`System.loadLibrary("sqlcipher")`; without it the first open dies with `UnsatisfiedLinkError: nativeOpen`, reproduced on the emulator and under Robolectric) and **Room defers the open to the first query** (the file does not exist after `databaseBuilder(...).build()` and does after the first DAO call). On `Pixel_9_Pro` AVD (Android 17 / API 37), after one write: `xxd -l 16` reads `9483d18db9a535b55fb090f7884d1c7b`, no `SQLite format 3` header, and the marker `HM_ENCRYPTION_TEST_MARKER` appears in neither the database nor its `-wal`/`-shm` siblings while a plaintext control finds it. 2026-12-22. |
| V-08 | Does `./gradlew :app:installDebug` work on the v2 skeleton, or must the install use the adb route? | AGENTS.md device commands | 1 | Closed | **Works.** `ANDROID_SERIAL=emulator-5554 ./gradlew :app:installDebug` → `BUILD SUCCESSFUL`; the package `com.ruizurraca.healthmanager.debug` is installed and `MainActivity` becomes the resumed activity. AGP 9 no longer renames the APK the way v1 did. 2026-12-14, Pixel_9_Pro AVD (Android 17 / API 37). |
| V-09 | Does `./gradlew :app:connectedDebugAndroidTest` work, or must instrumentation run through `adb shell am instrument`? | AGENTS.md device commands | 1 | Closed | **Works.** `ANDROID_SERIAL=emulator-5554 ./gradlew :app:connectedDebugAndroidTest` runs `PackageNameSmokeTest` on `Pixel_9_Pro(AVD) - 17` → `BUILD SUCCESSFUL`. The adb route stays documented as a fallback. 2026-12-14. |
| V-10 | Does `spotlessCheck` cover main Kotlin sources (not only `.kts`) under the approved AGP? | Decides whether ktlint is enforced by Spotless or detekt is the only gate | 1 | Closed | **Yes.** Seeding `fun   badlyFormatted( ) {}` into `core/model/src/main/.../DailySteps.kt` makes `:core:model:spotlessKotlinCheck` fail with `format violations`; removing it passes. Spotless is the Kotlin formatter gate alongside detekt. 2026-12-14. |
| V-11 | Do the CI jobs download the dependency graph without hitting Maven Central's HTTP 429? | A flaky `lint` job that is actually a network failure | 1 | Closed | **Fixed by warming once.** Twelve cold jobs downloading from one runner IP produced `429 Too Many Requests` for Robolectric; a serial `warm caches` job now resolves everything, saves `~/.gradle/caches/modules-2`, and every check restores it. Run [49238754043](https://github.com/davidru85/HealthManager/actions/runs/49238754043) finished **12/12 green**, `lint` included. 2026-12-14. |
| V-12 | Is the runtime wiring actually exercised by the green build? | Green CI hid unwired DI (a heart-rate persistence lambda returning an empty set, a permission launcher never launched) | 1 | Closed | **No.** A defect audit on 2026-12-15 found the build green while the app could not grant permissions, repeated onboarding on every launch, and discarded every heart-rate sample. The audit items that survived re-checking against the later code are recorded in `BACKLOG.md`; the rest were already fixed by 8.3-P5-11. Guard added: the six syncers now classify through one `guardSync` instead of six ladders, so an unlisted exception can no longer leave a stale `last_error`. |
| V-13 | Do hourly buckets survive a DST change: does a 23-hour or 25-hour day produce a collision on (`local_date`, `hour`), and which value wins if it does? | ADR-024/P11-04..P11-08: a collision decides whether an hour is overwritten or must be summed, and summing is forbidden | 11 | **Closed 2026-12-20** - collision found on the JVM, decided by the owner (D-02), ADR-024 amended; device confirmation remains a verification step, not a blocker | **Resolution 2026-12-20 (D-02):** the key is no longer the wall-clock hour. `bucket_start_epoch_ms` is the primary key, `local_date`/`hour`/`utc_offset_seconds` are derived, schema 3 ships `Migration(2, 3)`, and the writer stores 25 rows on 2026-10-25 and 23 on 2026-03-29 (`HourlyDayWriterDstTest`). Rows migrated from version 2 carry offset 0 until the next sync rewrites them, so any range with a transition must be re-synced. **Remaining verification (owner, Pixel, not a blocker):** read 2026-10-25 with the history permission and confirm 25 buckets, two with hour 2. **Original JVM finding:** the platform slices `Duration` buckets on real time (V-14), so a 25-hour day has 25 buckets and **two of them carry wall-clock hour 2**. With the schema's `PRIMARY KEY (local_date, hour)`, the second bucket overwrites the first: `HourlyDayWriterDstTest` on `Europe/Madrid` 2026-10-25 stores 24 rows for 25 buckets, i.e. one of the two 02:00 hours is lost and the other wins. That is exactly the collision this row was opened for, so P11-08 stops as the spec requires, and the row stays Open until the owner decides. Options, for the owner (an ADR-024 amendment is needed either way): (A) keep one row per clock hour and make the losing bucket explicit (which one: the first or the second?) so the screen can say the hour is partial; (B) add a disambiguating column to the key (for example the UTC offset or an ordinal) so both hours survive; (C) sum the two buckets, which principle 6 and ADR-024 forbid. The 23-hour day is clean: 23 buckets, no invented 02:00. Steps and calories behave identically. **Device half, still `User action required`:** the count-only `sqlite3` query in `docs/tasks/P11.md` (P11-08 step 3) on an authorized Pixel in `Europe/Madrid`, recording date, zone and hour keys only. |
| V-14 | Does `connect-client` 1.1.0 support `AggregateGroupByDurationRequest` with a `Duration` slicer, and how does it place the bucket boundaries (inclusive start, exclusive end, local midnight)? | ADR-024/P11-05: the hourly table keys depend on the boundary rule, and a wrong assumption silently shifts every bar by one hour | 11 | Closed | **Yes, verified with `javap` on the cached artifact** `~/.gradle/caches/modules-2/files-2.1/androidx.health.connect/connect-client/1.1.0/c7b48065a60520a572021f326326249cffc842ea/connect-client-1.1.0.aar` (`classes.jar`). `HealthConnectClient.aggregateGroupByDuration(AggregateGroupByDurationRequest): List<AggregationResultGroupedByDuration>`; the request constructor is `(Set<AggregateMetric<?>> metrics, TimeRangeFilter timeRangeFilter, java.time.Duration timeRangeSlicer, Set<DataOrigin> dataOriginFilter)`; the slicer is `java.time.Duration` and the request rejects a slicer that is not a whole number of minutes when the filter is local-time based. Each `AggregationResultGroupedByDuration` carries `startTime: Instant`, `endTime: Instant` and `zoneOffset: ZoneOffset`. **Boundary rule, from the library sources:** buckets are anchored at the range start and advance by the slicer on **real time** (`getBucketStartTime = start + slicer * floor((time - start) / slicer)`), and cover `[start, start + slicer)`, so `09:00–10:00` is hour 9 and a record at exactly `10:00` belongs to hour 10. Because the slice is real time, a 23- or 25-hour local day does not produce 24 buckets; the local hour comes from `bucket.startTime.atOffset(bucket.zoneOffset)`, never from the device zone. **Covered by `HourlyAggregationTest`** (one call per range, bucket count and order, metric mapping with and without active calories, unmapped type, no bucket for an empty day, boundary at 10:00, and the 25-hour day keeping both 02:00 buckets uncollapsed). |
| V-15 | Does the two-tier import behave as ADR-030 says on a real device: how long the first 30 days take, do rows fill block by block, does the count survive leaving the list, and is every list newest first? | Phase 14 (B1-B6); the emulator half is recorded in "Two-tier history smoke, 2026-12-26" | 15 | **Open: the device pass is P14-10 and is the owner's.** The emulator run verified flagging, newest-first and crash-freedom only; a Health Connect store too small to import left B2, B4 and the caption unobserved | Emulator half closed 2026-12-26 at `43dfcee3`; the phone run fills this cell with its timings and dates. |
| V-16 | Does the phase 15 behaviour hold on a real device: 30 days per list, no import on open, the "Load more" button and its spinner, the loaded depth surviving a restart, a denied history grant hiding the button, no "History range" in Settings, and today's data present after eight hours without opening the app? | P15-10, script in `docs/tasks/P15.md` | 15 | **Open: the device pass is P15-10 and is the owner's.** | The owner's ten observations go here once reported. |
| V-17 | Can a signed release AAB be built and inspected locally (P21-03)? | `./gradlew :app:bundleRelease -Phm.release=true -Phm.migrations=true`; `ruby tools/inspect-release-aab.rb` | 16 | **Blocked 2026-12-28:** signing is unconfigured (four blank `RELEASE_*` slots, no keystore), so no AAB exists. The inspection script is proven on the debug APK instead. | The four signing values, then the script output over the built AAB. |
| V-18 | Do the APIs phase 18 names exist, without an experimental opt-in, in the artifacts the app resolves? | P18-01, ADR-036 | 18 | Closed | **Yes, checked with `javap -v` on 2026-12-30** on `material3` 1.5.0, `animation` 1.13.1 and `navigation-compose` 2.10.2 (from `./gradlew :app:dependencies`). No opt-in marker on: `MaterialExpressiveTheme(colorScheme, motionScheme, shapes, typography, content)`; `MotionScheme.expressive()` (returns a singleton) and its six `*Spec()` functions; `Shapes.largeIncreased`, `extraLargeIncreased`, `extraExtraLarge`; the 15 `Typography.*Emphasized` styles; `Button`, `FilledTonalButton`, `OutlinedButton`, `TextButton` with `shapes`; `ButtonDefaults.shapes`; `SharedTransitionLayout`, `sharedBounds`, `rememberSharedContentState`, `OverlayClip`, `ResizeMode.scaleToBounds`; the `NavHost` overload with `enterTransition`, `exitTransition`, `popEnterTransition`, `popExitTransition`, `predictivePopEnterTransition`, `predictivePopExitTransition`. Positive control for the method: `LoadingIndicator` **does** report `ExperimentalMaterial3ExpressiveApi`. Source finding: `NavHost` uses the two `predictivePop*` parameters, not `popEnter`/`popExit`, while the back gesture runs, and their defaults are a fade and `scaleOut(0.7f)`. Expressive spring values read from `ExpressiveMotionTokens`. **Not read:** the official m3.material.io transition pages (title only). | Nothing. |

## Test device

Recorded by P0-03 on 2026-12-14. The user authorized installing the Toolbox on this device.

| Field | Value |
| --- | --- |
| Device | `Pixel_9_Pro` AVD, `sdk_gphone16k_arm64` (`adb -l` shows `emulator-5554`, model `sdk_gphone16k_arm64`, device `emu64a16k`) |
| Android | 17 (API 37), build `CE2A.260420.051.A2 dev-keys` |
| Health Connect | `com.google.android.healthconnect.controller`, `versionName 17` / `versionCode 37` |
| Toolbox | `androidx.health.connect.client.devtool`, `ToolboxApp-2.3.5` (`versionCode 2`), installed from the official Android developer page (`https://goo.gle/health-connect-toolbox`, SHA-256 `cb105834d68c78465ffb5215072766e313ec0326135f68032d947f0430a8d93f`) |
| Install command | `ANDROID_SERIAL=emulator-5554 adb install -r HealthConnectToolbox-2_3_5.apk` → `Success` |
| Launch check | `topResumedActivity=androidx.health.connect.client.devtool/.MainActivity`; home screen lists `Request All Permissions`, `Insert Health Record`, `Read Health Record` and `Read Aggregate Data` |

The physical Pixel 9 Pro is not attached to this workstation; the recorded device is the AVD that every later device item uses until a Pixel is authorized.

**Functional check (2026-12-14).** The Toolbox created, read and deleted real data:

1. Granted only `READ_STEPS`/`WRITE_STEPS` to the Toolbox (`pm grant`), no medical access.
2. `Insert Health Record` → `Steps` → 2026-12-14 08:14, 30 min, `count: 1234` → `SAVE`.
3. `Read Health Record` → `Steps` → the record appeared with id `2fcc9665-…`, origin `Health Connect Toolbox`, `count: 1234`.
4. Health Connect → Health Connect Toolbox → See app data → Steps: the entry `1,234 steps` was listed; delete icon → select → `Delete` → **`Data deleted from Health Connect`**.
5. Re-read in the Toolbox: **`No records from 2026-12-07 08:49 to 2026-12-14 08:49`**.

Consequences for later items: the AVD can seed and remove Health Connect data, so P4-07/P4-08/P5-12 can run on it once the user authorizes the install; the Toolbox 2.3.5 has **no delete action on the read screen**, deletion goes through the Health Connect app data page (recorded here so the device protocol does not rediscover it).

## V-12 — P5-12 steps vertical slice on device

- **Device:** `emulator-5554`, Android 16 (API 36), Health Connect Toolbox 2.3.5, debug build `com.ruizurraca.healthmanager.debug`.
- **Date:** 2026-12-15. **Status:** Closed.
- **How:** permissions granted with `pm grant`; every Health Connect change made through the Toolbox or the Health Connect app; agent built and installed the APK.

| Step | Protocol | Observed |
| --- | --- | --- |
| a | initial sync, compare the total | `remote30=1 localRecords=1 dailyRows=1`; aggregate `COUNT_TOTAL = 2011` matched the Toolbox's `777 + 1234` |
| b | second sync, zero upserts | counters unchanged after the second run: `localRecords=1 dailyRows=1` |
| c | insert a 3-day-old record, sync | `remote30 1→2`, `localRecords 1→2`, `dailyRows 1→2`: the backdated record created its own day |
| d | delete, sync | `remote30 2→1`, `localRecords 2→1`, **and `dailyRows` had to go 2→1** |
| e | revoke steps, sync | engine reported `ran=0 skipped=1`; `state: remote30=denied localRecords=1 dailyRows=1` — the cache survived |
| f | kill during a long import | process killed 350 ms into the run; the next run resumed and ended with `localRecords=1 dailyRows=1`, no duplicates |

**Defects this protocol found, all fixed in the same PR:**

1. `SyncModule` hardcoded `permissions = { emptySet() }`, so every runner looked unauthorised: `ran=0 skipped=1` on a device with every permission granted.
2. The drain was `drainDays = { }`: dirty days were enqueued and never aggregated, so no daily total was ever written.
3. `StepsPageMapping` dropped the token's record-class signature, which the applier requires: `IllegalArgumentException: a token needs its record-class signature`.
4. **A deleted day kept its stored total.** `dailyRows` stayed at 2 after the record was deleted, showing steps that no longer existed. The aggregator now clears a day with no data.
5. **Nothing read the durable `dirty_day` queue.** Only tests queried it; the syncer drained its own in-memory result, so a day enqueued by an interrupted transaction was never recomputed.
6. **The initial import did not resume.** It recomputed the window from a new clock every run and ignored `ImportPlanner.remaining`; a kill restarted the whole import. It now persists the window and the block counter and resumes from the exact boundaries.
7. The import window was hardcoded to 30 days. The design requires the configured range (365 by default), capped at 30 only when history is not granted.
8. `Show state` crashed with `SecurityException` after a revoke, hiding exactly the cache the step must prove. It now reports `remote30=denied` and keeps the local counts.

**Note for later protocol runs:** the Toolbox read screen shows aggregates only; deleting goes through Health Connect → Data and access → Steps → the bin icon. The `SAVE` button does not close the form even when the insert succeeded — verify by syncing, not by the screen.

## P11 data safety (P21-06)

- **Date:** 2026-12-22. **Status:** drafts complete and verified locally; **console submission is the
  owner's**, so P21-06 stays `[~]` until the console's own status and date are recorded here.
- **Where:** merged release manifest, live public policy, release runtime classpath, in-app wipe code.
  No device and no Play Console access were involved; nothing below claims otherwise.

| Question | Answer | Instrument |
| --- | --- | --- |
| Does the app collect or share required user data types? | **No** | Play defines collection as transmission off the device; `INTERNET` absent from the merged release manifest (`grep -c` → `0`), no network client in `app`, `core`, `feature` (0 hits) |
| Are collected data encrypted in transit? | Not asked after a `No` | — |
| Deletion request mechanism? | Not asked after a `No`; in-app wipe exists anyway | `DataWiper`: `clearAllTables()`, settings reset, three WorkManager families cancelled |
| Any third-party SDK that collects? | **None** | `releaseRuntimeClasspath`: AndroidX, Hilt, Kotlin stdlib and the SQLCipher driver only. No Firebase, Crashlytics, analytics, ads or `play-services-*` |
| `ACCESS_NETWORK_STATE` | Declared in the policy, not in the form | The permission comes from `androidx.work:work-runtime:2.12.0`; Play's FAQ says a permission without collection is not declared |
| Policy URL reachable | **HTTP 200**, anonymous `curl -L` | See the command block in `docs/PLAY_RELEASE.md` |

**Policy and form now agree after a real mismatch.** The published page said the app adds no encryption
(it does, since P9-06) and was silent on `ACCESS_NETWORK_STATE`. Both were corrected on the live page on
2026-12-22, and `docs/PRIVACY_POLICY.md` was re-verified line by line against the live HTML: the only
differences are the repository preamble and markdown link syntax. The evidence commands and their expected
outputs are in `docs/PLAY_RELEASE.md`.

**What is still unobservable from here.** The console question set itself. The table is written against
the documented set (`answer/10787469`, read 2026-12-22); if a question appears that is not in it, the draft
is incomplete and must be extended before submitting, not answered by analogy.

---

## P10 accessibility — automated half (P10-04), manual half open (P10-08)

- **Date:** 2026-12-22. **Status:** automated half **Closed**; the TalkBack pass is **Open** and is P10-08.
- **Where:** Robolectric JVM suite. No device, no TalkBack, no screen reader involved in any result below.
- **What was asserted:** every clickable node exposes a non-empty accessible name (text or content
  description), and the essential nodes stay displayed at `fontScale` 1.3 and 2.0.

| Area | States covered | Result |
| --- | --- | --- |
| Onboarding | rationale, availability while checking, and all three `HealthAvailability` values | no unlabelled clickable |
| Dashboard | initial (`Not synced yet`) and refreshing | no unlabelled clickable; the value survives 2.0 |
| Settings | normal, sync running, and each of `SYNC_FAILED`/`WIPE_FAILED`/`UNLINK_FAILED`; wipe dialog, unlink dialog, revocation question, privacy row | no unlabelled clickable; the list survives 2.0 |
| Metric lists | the six lists in their `PermissionMissing` state, which is where a control appears | no unlabelled clickable; title and refresh survive 2.0 |
| Source priority | first and last row, up and down | each control names the source, the direction and the resulting position; the first row's up is disabled |
| Control | a deliberately unlabelled `IconButton` | the detector **reports** it, so the assertions above are not vacuous |

**Two defects this suite found, both fixed in the same change:**

1. **All ten metric refresh buttons had `contentDescription = null`.** TalkBack announced an unnamed control,
   so refreshing any list was unusable without sight. They now share a `Refresh`/`Actualizar` string.
2. **The source-priority arrows announced only the glyph.** A screen reader read "black up-pointing
   triangle" with no source, direction or result. They now announce `Move <source> up; it is at position N
   of M`.

**A tool that does not work here, recorded so nobody trusts it:** `enableAccessibilityChecks()` from
`ui-test-junit4-accessibility` 1.13.1 resolves and compiles, but is a **no-op under Robolectric** — it hooks
`ActivityScenario`/Espresso. Proven by feeding the validator a deliberately unlabelled button: the control
passed. A green run over a known violation is worse than no run.

**What this cannot see, and therefore still blocks P10-04/P10-08:** glyph truncation at large scale, reading
order, live-region announcements, swipe reachability, contrast of the rendered pixels, and 48 dp targets
measured on a real density. Those need an authorized device with TalkBack enabled, and no result above is
offered as evidence for them.

---

## How to record a result

1. Describe the experiment (device, Android build, Health Connect version, steps).
2. State the observed behaviour verbatim (exception class names, counts).
3. State the decision taken and link the ADR if the design changed.
4. Set Status to `Closed` and fill the date.

## Defect review, 2026-12-15

Observed on `emulator-5554` (API 37, `Pixel_9_Pro`), debug APK, read-only analysis of HEAD `ad049f0`:

| Observation | Cause | Status |
| --- | --- | --- |
| App closed immediately on first run | `viewModel()` for a `@HiltViewModel` inside `NavHost` | Fixed (PR71) |
| Title overlapped the status bar | edge-to-edge with no insets | Fixed here |
| "Allow access" did nothing | the permission launcher was an empty callback | Fixed here |
| Relaunch returned to onboarding | `StartDestinationPolicy` imported and never called | Fixed here |
| A device without Health Connect could not boot | `availability()` threw from `getSdkStatus` | Fixed here |

Emulator stopped after the run. The manual matrix in P8-04 (cold start under 500 ms, revoke and observe,
advance the clock) remains open: it needs an authorized device.

## Material 3 pass, 2026-12-24

Observed on `emulator-5554` (API 37, `Pixel_9_Pro`, 1280×2856 at 480 dpi; forced to 1920×1200 at 240 dpi
for the tablet case), debug APK from `main` `642cc730` plus the header fix below. Light and dark were
switched with `cmd uimode night no|yes`.

| Observation | Cause | Status |
| --- | --- | --- |
| Lists and details draw their icons and text in white on the dark background; before the pass they drew black | no `Scaffold`; P12-04 added it | Verified |
| Cards, the AI pill and the revocation prompt take the design's `surface`, not a purple tint | all roles assigned; P12-01 | Verified |
| `primary` follows the wallpaper (lavender on this emulator) while the six type accents stay fixed | dynamic colour replaces only the seven roles §3.7 names; P12-01 | Verified |
| Standalone rationale (Health Connect's `ACTION_SHOW_PERMISSIONS_RATIONALE`) clears the status bar with no activity-wide padding | `EdgeToEdgeContent`; P12-07 | Verified |
| From 840 dp the grid is three columns inside a 720 dp centred cap, with the last card filling the row | `DashboardGridPolicy`; P12-03 | Verified |
| At 960 dp the header, the freshness line and the banners sat at the window margin while the grid was centred 104 dp to their right | the header did not use the cap; the gutter is now `DashboardGridPolicy.contentPadding(width)` | Fixed here (P12-08, PR after #169) |
| No `FATAL EXCEPTION` in the log after opening onboarding, settings, the dashboard, three lists and the rationale | — | Verified |

Two things the pass could not prove on this emulator, and why: **pixel colours**, because a Robolectric
capture comes back transparent and the emulator captures were reviewed by eye rather than compared, and
**200 % font scale**, which the tests cover with `Density(fontScale = 2f)` but which no capture here
exercised.

Emulator stopped after the run (`o2ctl services stop emulator`, confirmed `offline` and no
`qemu-system` process).


## Warm visual language pass, 2026-12-24 (P13-08)

Observed on `emulator-5554` (API 37, `Pixel_9_Pro`, 1280×2856 at 480 dpi), debug APK of branch
`task/14.1-warm-visual-language` at `ea1416a4` plus the fixes listed below. Light and dark switched with
`cmd uimode night no|yes`; font scale with `settings put system font_scale 1.0|2.0`. Health Connect's shell
command seeded one steps record (`cmd healthconnect advertise-device` then `insert-records`), which is the
only data in this pass; the six types' empty states were therefore reviewed as well, and the other five
types' populated states were not.

| Screen | Light 100 % | Light 200 % | Dark 100 % | Dark 200 % | Notes |
| --- | --- | --- | --- | --- | --- |
| Onboarding: availability | Checked | Checked | Checked | Checked | The one filled button survives 200 %. |
| Onboarding: permissions | Checked | Checked | Checked | Checked | Each row now leads with its type badge; a granted type shows `ic_check`. |
| Onboarding: rationale | Checked | Checked | Checked | Checked | The standalone entry point clears the status bar. |
| Onboarding: background and history | Checked | Checked | Checked | Checked | The two options are neutral-border cards. |
| Dashboard (empty) | Checked | Checked | Checked | Checked | Cream canvas, white cards, serif title and figures, gold eyebrow. |
| Dashboard (one steps day) | Checked | Checked | Checked | Checked | Hero wash, 7-day strip, five grid cards with badges and arrows. |
| Steps list | Checked | Checked | Checked | Checked | Header, `Days with data: 1` as a caption, one clickable row, the AI pill. |
| Sleep list | Checked | Checked | Checked | Checked | Empty state; the seven-slot chart was not seen with data. |
| Weight list | Checked | Checked | Checked | Checked | Empty state. |
| Calories list | Checked | Checked | Checked | Checked | Empty state. |
| Exercise list | Checked | Checked | Checked | Checked | Empty state. |
| Heart-rate list | Checked | Checked | Checked | Checked | Empty state. |
| Steps day detail | Checked | Checked | Checked | Checked | Hero, hourly chart with the cumulative line, two peak cards. |
| Sleep night detail | Checked | Checked | Checked | Checked | Empty state; the stage colours were reviewed in the previews and `SleepStageColorTest`. |
| Exercise session detail | Checked | Checked | Checked | Checked | Empty state. |
| Heart-rate day detail | Checked | Checked | Checked | Checked | Empty state. |
| Weight entry detail | Checked | Checked | Checked | Checked | Empty state. |
| Settings | Checked | Checked | Checked | Checked | Round back and no eyebrow; each section one neutral card. |
| Standalone rationale | Checked | Checked | Checked | Checked | From Health Connect's intent; not re-run in this pass. |

**The serif zero.** ADR-029 asks P13-08 to check that the system serif cannot be read as the letter "o".
Captured at 200 % font scale, the hero `4,040` and the card values show a closed, lining zero distinct
from the "o" of "No records yet" beside it; a crop of the hero digits is the evidence used. No fallback to
sans is needed, so `heroValue` and `cardValue` stay serif.

Fix made from this pass, not predicted by the task list: `18:00–19:00` in a half-width peak card broke
inside the range ("18:00–19:0 / 0"). The two peak cards now stack unless the measured range fits, through
`PeakCardsPolicy` (pure, tested), and the range never wraps. The steps list also moved `Days with data: N`
out of a card, and its rows spell the unit once (`4,040 steps`), both as DESIGN §6.3 reads.

Emulator stopped after the run. **User action required:** the owner repeats the pass on their phone with
their own wallpaper, and accepts the result; the wallpaper drives buttons and progress bars because
dynamic colour stays on (ADR-029).

## Two-tier history smoke, 2026-12-26 (phase 14.1, emulator only)

Observed on `emulator-5554` (API 37, `Pixel_9_Pro`, 1280×2856 at 480 dpi), debug APK of `main` at
`43dfcee3`. This is the emulator half of the phase 14 verification. It does **not** close V-15 and does not
close P14-10: those are the owner's device check with real data, and every timing below is an emulator
timing with Health Connect's own store nearly empty.

**What was exercised.** A clean install (`adb uninstall`, then the debug APK), the ten health permissions
granted with `pm grant`, and the onboarding walked by hand to the dashboard. Opening each of the six types
was done through its dashboard card.

| Observation | Result |
| --- | --- |
| First frame after finishing onboarding | Dashboard rendered with its empty cards; no crash in `logcat -b crash`. |
| Opening a list flags that type | `full_history_types` in `settings.preferences_pb` gained exactly the type whose list was opened: `WEIGHT`, then `STEPS`, then `CALORIES`, then `HEART_RATE`, then `SLEEP`, then `EXERCISE`. Six of six, never from `init`. |
| List shows stored data at once | The steps list rendered a stored day from a previous install's Health Connect data (`4,040 steps`, `24 Dec`) with `Days with data: 1` before any new import finished. |
| Newest first | The calories list rendered `20:00–21:00`, `19:00–20:00`, `18:00–19:00` … downwards; the steps list put the most recent day first. |
| Imported-range inheritance | Reinstalling over the old AVD state, whose `sync_state` window was 365 days, left that type flagged without opening its list, which is ADR-030's rule for an existing install. |
| Crash-free | `logcat -b crash` empty at every step. |

**Not observed here, and not claimed.** The "Loading history: X of Y weeks" caption never appeared: the
emulator's Health Connect store was too small for an import to outlast the screen, so the caption's
runtime appearance is still unverified outside its Robolectric tests. The per-block fill (B2) and the
resume-after-back behaviour (B4) likewise need an import long enough to interrupt. Those three are the
core of P14-10.

`uiautomator dump` was used to read real clickable bounds instead of guessing coordinates; a hero card
opens its list while a grid card opens with its arrow, which is worth knowing for the device pass.

Emulator stopped after the run.

## Startup full-display signal, 2026-12-27 (P10-01, emulator only)

Observed on `emulator-5554` (API 37, `Pixel_9_Pro`, 1280×2856 at 480 dpi), debug APK of branch
`task/10.1-baseline-profile`. This checks the **signal**, not the budget: an emulator number is not the
acceptance number and is not reported as one.

| Observation | Result |
| --- | --- |
| `reportFullyDrawn` fires on real cached content | `logcat` shows `Displayed … MainActivity: +660ms` followed by `Fully drawn … MainActivity: +1s807ms`. The second line is the activity's own `reportFullyDrawn()`, which only this signal calls, so the false→true transition reaches the platform. |
| No crash | `logcat -b crash` empty across the install and launch. |

**Not observed here.** The startup **budget** (`startupCompilationPartial` median `timeToFullDisplayMs`
< 500 ms) is unmeasured: the benchmark needs the signed `benchmark` APK, which the strict signing refuses
to build without the four `RELEASE_*` values, and those are the owner's to add. The profile generation
also needs an authorized device; both are open until P10-01's device step runs.

Emulator stopped after the run.

## Phase 18 screens, font scale and animator scale, 2026-12-30 (P18-10, emulator only)

Observed on `emulator-5554` (`Pixel_9_Pro` AVD, API 37, 1280×2856 at 480 dpi), debug APK of
`task/18-04-verification`. The six read permissions were granted with `pm grant`; the dashboard was
reached by opening the app, because this AVD's Health Connect store has no records of its own and the
Toolbox is not installed on it.

| Observation | Result |
| --- | --- |
| Dashboard at font scale 1.0, light and dark | One 32 sp title, the steps hero, then the grid in the §5.1 order: Heart rate, Sleep, Weight, Calories, Exercise, with Exercise spanning the row. |
| Dashboard at font scale 2.0 | **One column**, the hero's value and unit on one line each, the weekday strip inside the hero, no clipping at any card. Fixed by P18-10 below. |
| Lists at 1.0 and 2.0, light and dark | Header, freshness, footer and the history-access button fit. At 2.0 the button wraps to two lines and its pill grows with it, which is the intended `HmButton` behaviour. |
| Steps detail at 1.0 | Hero `4,040 steps`, the chart, the legend on **one** line, and the two peak cards stacked with the hour range on one line. |
| Steps detail at 2.0 | **Defect found and fixed**: the legend's third entry, `Total (4,040)`, collapsed to a 13 dp column instead of wrapping to a second line. |
| Settings at 1.0 and 2.0 | Sections `Sync`, `Sync frequency`, then the frequency group; the six type rows in groups; `Sync now` outside any card; no divider anywhere. |
| Animator scales at 0 | With `animator_duration_scale`, `transition_animation_scale` and `window_animation_scale` all at `0`, a screenshot 250 ms after tapping the steps card shows the destination **fully drawn** — header, hero, day row and footer — with no intermediate frame. |
| Animator scales restored | All three back at `1`; `font_scale` back at `1.0`; night mode back to `no`. |

**Defect fixed in this item.** The legend was a plain `Row`. A `Row` gives no intrinsic minimum to its
children, so at 200 % the long third entry was measured at a fraction of its width and drew one
character per line (`13 dp` wide, measured from the semantics bounds in a Robolectric test that was then
dropped: Robolectric reports every `Text` as 14 dp, so the assertion could not tell the defect from the
fix). It is now a `FlowRow` with `softWrap` and a per-entry test tag, confirmed on the device.

**Not observed here, and not claimed.**

- **Container transforms and predictive back** are motion, and a screenshot cannot show whether the
  card grows into the screen or whether the back gesture follows the finger. They have unit and graph
  coverage (`NavPatternTest`, `NavTransitionTest`, `SharedContainerGraphTest`) and are left to the
  owner's device run (section 16 of `docs/user_actions.md`).
- **Rows and details with data** for sleep, weight, calories and exercise: this AVD has no records for
  them and the Toolbox is not installed, and v1 is read-only, so no synthetic record could be created
  without writing to Health Connect. Their empty states were captured instead; with rows they render
  through the same `HmGroup`/`HmCard` components as the steps list captured above.
- **TalkBack focus after a transition**, the wallpaper-derived colours, the serif zero and the startup
  budget: the first three need a human, and the budget needs the release-signed `benchmark` variant.

**Baseline profile: blocked, with evidence.** `./gradlew :baselineprofile:collectNonMinifiedBenchmarkBaselineProfile
-Phm.release=true` fails at `:app:packageRelease` with `Release signing is not configured. Missing keys:
RELEASE_KEYSTORE_PATH, RELEASE_KEYSTORE_PASSWORD, RELEASE_KEY_ALIAS, RELEASE_KEY_PASSWORD`. The four
names are present in `local.properties` with `RELEASE_KEYSTORE_PATH` left **empty**, so no keystore
exists to sign with. Regenerating the profile therefore waits on the owner supplying the keystore; the
existing `app/src/main/baselineProfiles` is unchanged by this task. The emulator was stopped after the
run.

Emulator stopped after the run.

## AI cloud providers, 2026-12-31 (P19-02, V-19..V-21)

One request per model with invented step counts, using the owner's keys. No key, account data or response body is
stored.

| Check | Result |
| --- | --- |
| V-19 Gemini, `gemini-3.8-flash` | **Not confirmed.** One HTTP 503 ("experiencing high demand") and then three client timeouts at 60 s. The key is valid and the model list includes it |
| V-19 Gemini, `gemini-3.5-flash-lite` | HTTP 200 in 1 s; text at `candidates[0].content.parts[*].text` |
| V-20 OpenAI, `gpt-6-luna` | HTTP 200 on `/v1/chat/completions`; text at `choices[0].message.content`. Cheapest model on the [pricing page](https://developers.openai.com/api/docs/pricing): $0.10 input and $0.50 output per million tokens |
| V-21 OpenRouter, `data_collection: deny` + `zdr: true` | **No model answered.** The two free zero-retention candidates failed (400, the model only calls tools; 429). Paid models returned 402: the account has no credit |
| V-22 on-device | **Not tested; deferred** (owner, 2026-12-31). See below |

Whether the Gemini key's project has billing enabled cannot be read from a call; the owner has not stated it.

**Recurring check, 2026-12-31** (`tools/check-ai-models.py`): no stable Flash-Lite newer than
`gemini-3.5-flash-lite`; no free OpenRouter model answers under both restrictions (2 listed, HTTP 400 and 429).
Next check due 2027-01-02.

**Recurring check, 2027-01-01, V-24** (same script): no newer stable Flash-Lite. **`z-ai/glm-5.3:free` answered**
with `data_collection: "deny"` and `zdr: true` (HTTP 200; `scaledown/toolcall:free` HTTP 400), so OpenRouter was
added. One request with an invented sentence: report quality, languages, structured output and rate limits of this
model are **not verified**. Its only listed host that day: Decart. Next check due 2027-01-03.

**V-25, OpenRouter model changed, 2027-01-01** (owner's choice, after problems with the free model). Public lists
only, nothing sent: `deepseek/deepseek-v4.1-flash-1214` has dozens of zero-retention hosts, most honouring
structured outputs; list price 0.15 / 0.60 USD per million tokens, higher in some weekday hours. Reasoning defaults
to `high`, so the app asks for `low`. **Not verified:** that a request under `data_collection: "deny"`, `zdr` and
`require_parameters` is served, report quality and duration.

**V-23, structured answers, 2027-01-01** (run at the owner's request, owner's keys, an invented night without
`stages` or heart-rate segments, language `French (France)`, the v2 sleep texts of `docs/tasks/P19-prompts.md`).

| Check | Observed |
|---|---|
| Gemini, `generationConfig.responseMimeType: application/json` + `responseJsonSchema` | HTTP 200, valid JSON of the schema, 2.0 s, 1504 in and 583 out. One `text` of 247 characters with `maxLength` 220. **French with no accents or apostrophes.** |
| OpenAI, `response_format: {type: json_schema, json_schema: {name, strict: true, schema}}` | HTTP 200 with `maxLength`, `maxItems` and null unions, 9.6 s, 1583 in and 1169 out (736 reasoning), all limits kept, correct French. A first attempt got no answer within 90 s. |
| On-device (ML Kit) | **Not run**: needs a supported phone. Its structured output is experimental and needs `genai-schema` and its KSP compiler, so it is not used: plain JSON asked in the prompt. |

**V-23b, the documented request field per provider, 2027-01-02** (P19-23: documentation read, no calls made). The
point is that the field the code sends is still the one each provider documents today, so the request shape in
`docs/tasks/P19.md` section 14 is an observed fact and not a memory.

| Provider | Field the code sends | Documented on 2027-01-02 | Verdict |
| --- | --- | --- | --- |
| Gemini, `POST /v1beta/models/{model}:generateContent` | `generationConfig.responseMimeType: application/json` + `responseJsonSchema` | Both in the `GenerationConfig` reference. `responseSchema` is still listed but marked "an internal detail, use `responseJsonSchema` rather than this field", which is what the code does. The structured-output guide now leads with the `interactions` API and `response_format`, which the app does not use. | **Unchanged and correct** |
| OpenAI, `POST /v1/chat/completions` | `response_format: {type: json_schema, json_schema: {name, strict: true, schema}}` | Still documented: "Structured Outputs via `response_format`" is supported from the `gpt-4o-2024-08-06` snapshots on. The guide's own examples moved to the Responses API with `text.format`, which the app does not use. | **Unchanged and correct** |
| OpenRouter, `POST /api/v1/chat/completions` | The same `response_format` object, `strict: true` | Documented explicitly for Chat Completions, with `json_schema` carrying `name`, `strict` and `schema`. | **Unchanged and correct** |
| On-device (ML Kit Prompt API) | No structured-output field: the JSON is asked for in the text, `base-compact.txt` | Its structured output remains experimental and needs `genai-schema` and its compiler, so the decision to ask in plain text stands. | **Unchanged and correct** |

Models the code names exist in today's public lists: `gemini-3.5-flash-lite` in Google's, `gpt-6-luna` in OpenAI's,
`deepseek/deepseek-v4.1-flash-1214` in OpenRouter's (already V-25). OpenRouter's BYOK page still states that provider
keys are "securely encrypted and used for all requests routed through the specified provider", which is the claim
ADR-046(5) rests on.

**Not verified by this entry:** that any of it works end to end on the current models. That is the per-provider call
the item reserves for the owner, and the table above observes documentation, not an answer.

One call per provider, so none of this is a rate. Gemini also advised limiting screens and said the heart rate rose
until waking, neither of which is in the data: the night screen text asks how the rate moved even without
segments (P19-29).

**Owner's assumptions, 2026-12-31 (not observations).**

- A cloud call that works from the computer is assumed to work from the app once the manifest declares
  `INTERNET` (P19-09). The owner's manual testing is what would show otherwise.
- The on-device model is built on the assumption that it works on Pixel 10, 10a, 10 Pro, 11, 11a and 11 Pro,
  including their Fold variants. Physical testing is postponed. The
  [ML Kit device list](https://developers.google.com/ml-kit/genai), read the same day, names the Pixel 10, 10 Pro,
  10 Pro Fold, 11, 11 Pro and 11 Pro Fold for the Prompt API; it **does not name the 10a or the 11a**.

## P19-30: reports from the real providers, 2027-01-01 (phone pending)

`python3 tools/evaluate-ai-prompts.py`, invented payloads, Spanish (Spain), `gemini-3.5-flash-lite` and
`gpt-6-luna`, one call per screen and provider, run by the agent at the owner's request. The check covers form,
lengths, numbers and wording, not whether a sentence is true; the agent also read the reports.

First run: 17 of 26 passed. Found and corrected: the script counted full hours and `1.0` as invented numbers; one
OpenAI sentence was cut by the schema's `maxLength`, which the script missed; Gemini advised on screens with no data
behind it; decimals came with a point; "illness" in a prompt came out as "enfermedad"; two fixtures lacked fields
the app sends.

Second run, after those changes: 23 of 26.

| Screen file | Gemini | OpenAI |
| --- | --- | --- |
| dashboard | pass | pass |
| trend-steps | pass | pass |
| trend-calories | pass | pass |
| trend-heart-rate | pass | pass |
| trend-sleep | pass | pass |
| trend-weight | pass | pass |
| trend-exercise | pass | pass |
| steps-day | **fail**: whole report without accents | pass |
| sleep-night | pass | pass |
| sleep-nap | pass | pass |
| exercise-session | pass | pass |
| heart-rate-day | pass | **fail**: a finding of 283 characters, limit 220 (shown whole) |
| weight-entry | **fail**: "90 días", which it worked out from two dates | pass |

The three are model behaviour and one run each; none is prevented by the app. **Pending, owner:** the screens on a
phone. English was not run.

**Evaluator gap found and fixed, 2027-01-02:** the accent check only knew `áéíóúñ`, so a Spanish report containing
just the diaeresis — "pingüino", "vergüenza" — would have been counted as accent-free and passed, and one with no
accent at all would have been counted the same. The check now covers every letter Spanish puts a diacritic on,
upper-case forms included, and the self-test asserts both directions: a long unaccented text fails and a text whose
only diacritic is the diaeresis passes. Verified by restoring the old pattern, which fails the self-test.

The `steps-day` fail above is worth re-reading in that light: Gemini wrote a whole report with no accents, which
means the check caught a real symptom. It says nothing about the diaeresis case, which no run had produced.

## P19-19: AI report on the owner's phone (pending)

Debug build on the phone. One row per check: date, pass or fail, and what was seen. No health values.

| Check | Date | Result |
| --- | --- | --- |
| Pill on the dashboard opens its report | | |
| Pill on the steps list | | |
| Pill on the steps day | | |
| Pill on the heart-rate list | | |
| Pill on a heart-rate day | | |
| Pill on the sleep list | | |
| Pill on a night | | |
| Pill on the weight list | | |
| Pill on a weight entry | | |
| Pill on the calories list | | |
| Pill on the exercise list | | |
| Pill on an exercise session | | |
| Consent: "Not now" sends nothing and offers only the phone | | |
| Consent: "Allow" offers the cloud providers | | |
| Consent: turning the switch off in Settings asks again | | |
| On-device report in airplane mode | | |
| Gemini report | | |
| OpenAI report | | |
| A wrong key shows the key error (build with an invalid key) | | |
| Offline, cloud provider picked: offline error | | |
| Rotation while the report is being written | | |
| Report in Spanish with the phone in Spanish | | |
| Report in English with the phone in English | | |

## P20-05. The brief and the detailed AI text (phase 20, ADR-045)

**Automated, 2027-01-02:** `python3 tools/evaluate-ai-prompts.py --self-test` reports `self-test passed`, now
including the summary checks (present, 1–200 characters, at most two sentences); `./gradlew check` is
`BUILD SUCCESSFUL`. These prove the contract, not the readability of a real answer.

**Owner-run, open:** the provider evaluation below needs the owner's authorized provider configuration, and the
screen states need an authorized supported phone. A provider without a key stays "not run", never "pass". Fill one
row per provider and screen prompt with the date and PASS or FAIL; a FAIL becomes a follow-up P20 item before the
phase closes.

| Run | Provider / model | Screens | Date | Result |
| --- | --- | --- | --- | --- |
| Prompt evaluation, Spanish | Gemini | 13 | | |
| Prompt evaluation, Spanish | OpenAI | 13 | | |
| Prompt evaluation, Spanish | OpenRouter | 13 | | |
| Prompt evaluation, English | Gemini | 13 | | |
| Prompt evaluation, English | OpenAI | 13 | | |
| Prompt evaluation, English | OpenRouter | 13 | | |
| On-device report | Gemini Nano | 13 | not run | needs a supported phone |

`python3 tools/evaluate-ai-prompts.py --language "Spanish (Spain)"` writes the raw answers outside the repository
and prints PASS or FAIL per screen; repeat with `--language "English (United States)" --native-language
"English (United States)"`.

| Screen state on the phone | Date | Result |
| --- | --- | --- |
| Collapsed report, light | | |
| Collapsed report, dark | | |
| Expanded report, light | | |
| Expanded report, dark | | |
| Both states at 200 % font scale | | |
| `Show detailed analysis` then `Show summary only`, with TalkBack: the state is announced | | |
| Rotate while expanded: the detail stays, no new request | | |
| Another report opens collapsed | | |
| The whole `Details` list is identical in both states | | |
| Export as PDF and as Markdown while collapsed: both files hold the summary and the detail | | |
| The same two files in the other app language | | |
