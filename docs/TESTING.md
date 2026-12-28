# Testing strategy

TDD is mandatory: red, green, refactor, inside out (domain → engine → Room → ViewModels → UI). Targets: domain and sync engine >= 90 % line coverage (Kover).

## Pyramid

| Layer | What | Tools | Env |
| --- | --- | --- | --- |
| Domain | Use cases, day assignment (sleep, time zones, DST), freshness | JUnit 4 + `kotlin.test`, AssertK, `:core:testing` fakes, `FakeClock` | JVM |
| HC data source | `Record` → DTO mapping, units, availability, permissions | `connect-testing` (`FakeHealthConnectClient`, `FakePermissionController`), `MetadataTestHelper` | JVM |
| Sync engine | Initial, incremental, backfill, deletion, expiry, interruption, idempotency, errors | `FakeHealthConnectClient` + in-memory Room | JVM + Robolectric |
| Room | DAOs, cascades, transactions, ranges, migrations | In-memory Room, `MigrationTestHelper` | Robolectric / instrumented |
| ViewModels | Cache first then update, error states, freshness | coroutines-test, Turbine, `MainDispatcherRule` | JVM |
| UI | State rendering, accessibility, empty vs zero copy | Compose UI Test; Roborazzi (optional) | Robolectric |
| Workers | Scheduling, constraints, retries | `work-testing` | JVM / instrumented |
| End to end | Real permission and data flow | Pixel + Health Connect Toolbox | Manual |

## Practices

- Inject `Clock`, `ZoneId`, dispatchers; use `StandardTestDispatcher`.
- Builders in `:core:testing` so tests read as specs: `aStepsRecord(day = 13, count = 1200)`.
- Engine tests assert on Room's **final state**, not internal calls.
- Every Room migration has its own test; schema exported to git.
- CI (GitHub Actions): unit tests, lint, detekt, Kover on every PR.

## Engine acceptance scenarios (write first, all must fail first)

| # | Scenario | Expected |
| --- | --- | --- |
| 1 | First sync, 30 days of steps in fake | 30 rows in `daily_steps`, token stored |
| 2 | Backfilled record (last sync day 15, record from day 13) | Day 13 changes; no other day recomputed |
| 3 | Deletion in fake | Record gone from Room; its day recomputed |
| 4 | Record moved day 12 → 13 | Both days recomputed |
| 5 | Expired token | New token, window re-read, orphan local records deleted |
| 6 | One type's permission revoked | Other types sync; revoked type's data still visible |
| 7 | Exception on page 3 of 5 | On resume: no duplicates, no gaps |
| 8 | Same change page applied twice | DB identical |
| 9 | Upsert with older `last_modified` | Ignored |
| 10 | Record with +09:00 offset | Assigned to correct local day |
| 11 | Sleep 23:30 → 07:15 | Assigned to wake-up day |
| 12 | Two simultaneous triggers | Single run |
| 13 | Overlapping sleep from two origins | Only higher-priority shown; priority change recomputes without HC reads |
| 14 | Two night sessions 40 min apart (same origin); nap 15:30-16:10 | One night; nap stored separately and not added to night |

Each scenario is run for all six types where applicable (phase 5 exit criterion).

## Performance validation

Baseline Profile + Macrobenchmark on Pixel 9 Pro release build: first frame with cached data < 500 ms.

## Scenario activation rule (P5-01)

The 14 engine scenarios are an inventory, not stubs. A scenario is added as a test only by the item
that implements the behaviour it proves:

| Scenario | Owner | Where it lives (verified 2026-12-23) |
| --- | --- | --- |
| 1 first sync, 2 backfill, 3 deletion, 4 moved record, 6 permission revoked, 7 interruption, 8 idempotency, 9 stale version, 10 time zone | P5-03 | `:core:database` `StepsChangeApplierTest` (applier, upsert, idempotency, moved day, deletion, midnight span, rollback) and `:core:data` `StepsSyncerTest`, `StepsDayWriterTest`, `ReadAllTest`, `ImportResumeAndMissingTokenTest`, per-type `*PageMappingTest` |
| 5 expired token (both tests) | P5-04 | `TokenExpiredAllTypesTest`, `TokenExpiredSyncerRecoveryTest`, `SyncGuardTest` |
| 11 sleep crossing midnight, 14 split night and nap | P5-08 | `:core:domain` `SleepAssemblerTest` (wake date, 40-minute merge, the exact two-hour boundary, nap apart from the night) |
| 12 concurrency | P6-01 | `SyncEngineTest` (`given two concurrent triggers then the runs do not interleave`), `GuardedRunTest`, `SyncCoordinatorTest` |
| 13 cross-source duplicate | P5-10 | `SleepDuplicateResolverTest`, `WeightDuplicateResolverTest`, `ExerciseDuplicateResolverTest`, `HeartRateRecomputeWindowTest`, `CondensedDayPriorityRecomputeTest`, `SourcePriorityStoreTest` |

**On the file names this document used to name.** Five planned names were never written: the three
scenario files for 5, 12 and 13, plus SleepCrossCheckLogger and LocalRecompute. The behaviour in every one
of them is implemented and tested under the names in the right-hand column above; only the planned
filenames were wrong, which is why the column exists now. The scenarios are an inventory of behaviour, not
of filenames, and every test named in the table is checked against the tree on each build.

`EngineTestRig` (in `:core:data` tests) provides the real Room, the neutral data-source fake, the
gate, the counters and the snapshot helper; it contains no scenario assertion. A scenario test must
assert on Room's final state, never on internal calls.

## Source sets that a build never compiles (QA-012)

A `com.android.test` module (`:baselineprofile`) compiles from `src/main`. Kotlin placed in its
`src/androidTest` is never compiled and never run, and — unlike a library's or an application's
`androidTest`, which CI compiles for `:app` and `:core:database` — nothing reports the omission, because
the variant has no `compileDebugAndroidTestKotlin`. `verifyProjectRules` now fails such a module and the
`test (app)` job compiles `:baselineprofile:compileBenchmarkReleaseKotlin` on every pull request.
