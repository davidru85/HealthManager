# Verification log

Open questions the documentation does not answer. Verify on a real device (Pixel 9 Pro, Health Connect Toolbox) and record the outcome here. If the result changes the design, add or update an ADR.

| ID | What to verify | Why it matters | Phase | Status | Result / date |
| --- | --- | --- | --- | --- | --- |
| V-01 | Does auto-delete scheduled in Health Connect emit `DeletionChange` entries? | App would mirror those deletions and lose history it should keep; indistinguishable from manual deletion (id only) | 4 | Open | |
| V-02 | Does the changelog deliver changes to records older than the readable window (no history permission)? | Decides whether those changes are stored or ignored | 4 | Open | |
| V-03 | Is the 30-day window counted from the first permission granted to the old app (permission history survives update)? | May give more history without the history permission | 4 | Open | |
| V-04 | Exact exception types: quota exhausted; background read without permission | `SyncFailure` mapping depends on it | 4 | Open | |
| V-05 | Are Room 3 migration testing utilities available? | Phase 10 migration tests depend on it | 1 | Closed | **Yes, and they run on the JVM under Robolectric.** `androidx.room3:room3-testing:3.0.3` ships `androidx.room3.testing.MigrationTestHelper` (a JUnit 4 `TestWatcher`) with `createDatabase(version)` / `runMigrationsAndValidate(version, migrations)`, backed by `SQLiteDriverMigrationTestHelper`; the constructor is `(Instrumentation, File databaseFile, SQLiteDriver, KClass<out RoomDatabase>, () -> RoomDatabase, List<AutoMigrationSpec>)`. Requirements found: the exported schemas must be test assets (add `projectDir/schemas` to the `test` source set), and the `File` argument is the **database file**, not the schema directory. Probe test: `core/database/.../MigrationHelperProbeTest.kt` creates version 1 from `schemas/.../ProbeDatabase/1.json`. 2026-12-13 |
| V-06 | What does `FakeHealthConnectClient` support: changes paging/`hasMore`, token expiry, paging with `pageToken`, `aggregateGroupByPeriod`, permission errors, `features.getFeatureStatus`? | Decides which test decorators P4-06 must write (SC-11) | 4 | Closed | **Probed in P4-03/P4-06 with `connect-testing 1.0.0-alpha03`.** Supported: insert/update/delete, `getChangesToken`/`getChanges` with `hasMore` and page size (`pageSizeGetChanges`), `expireToken(token)` → `changesTokenExpired`, `readRecords` with `pageToken`, `FakePermissionController.grant/revoke/replace` (the fake grants **every** permission by default, so partial grants need a decorator). **Not supported / not trustworthy:** `aggregateGroupByPeriod` is not a faithful aggregator and the fake assigns its own record ids (`testHCidN`) ignoring the metadata id from `MetadataTestHelper`. Consequences: `AggregatingHealthConnectClient` and a record-id-preserving decorator are required in test fixtures; tests must assert counts, not fabricated ids. 2026-12-14 |
| V-07 | Which SQLCipher artifact and Room 3 `SQLiteDriver` work on Android with `androidx.room3`, and with which key format (passphrase bytes vs raw key)? | Blocks P3-05/P9-06 (D-08) | 9 | Open | |
| V-08 | Does `./gradlew :app:installDebug` work on the v2 skeleton, or must the install use the adb route? | AGENTS.md device commands | 1 | Open | |
| V-09 | Does `./gradlew :app:connectedDebugAndroidTest` work, or must instrumentation run through `adb shell am instrument`? | AGENTS.md device commands | 1 | Open | |
| V-10 | Does `spotlessCheck` cover main Kotlin sources (not only `.kts`) under the approved AGP? | Decides whether ktlint is enforced by Spotless or detekt is the only gate | 1 | Open | |

## How to record a result

1. Describe the experiment (device, Android build, Health Connect version, steps).
2. State the observed behaviour verbatim (exception class names, counts).
3. State the decision taken and link the ADR if the design changed.
4. Set Status to `Closed` and fill the date.
