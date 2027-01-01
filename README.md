# HealthManager

**English** · [Español (España)](README.es.md)

Android app that reads six data types from **Health Connect** (steps, exercise, sleep, weight, heart rate and calories burned), stores them in **Room** and keeps them current through the **Health Connect Changes API**.

The UI never queries Health Connect: Room is its single source of truth, so the dashboard renders cached data immediately and updates in place when a sync finishes.

> Status: **the sync engine is complete for all six data types** (phases 0–6), validated on a device through the steps slice; onboarding is finished and the dashboard now composes its six cards in `:app` (phase 8). The settings screen lists each type's sync state and has a `Sync now` (phase 9.1); frequency, units and source priority are configurable, and **Delete all local data** wipes the database, the settings and the three scheduled jobs, then returns to onboarding. Unlinking revokes the Health Connect grants and keeps your saved data, and a detected revocation asks once per type whether to keep or delete it. A transient failure is retried by WorkManager up to a fixed attempt count instead of aborting the type on the first attempt, and an expired sync token triggers a bounded re-read for **every** type instead of failing it forever. The schema baseline is tested and `verifyProjectRules -Phm.migrations=true` refuses a schema whose version has no migration. Every syncer now classifies failures through one shared guard, so an unexpected exception is recorded as a reason instead of leaving a stale success. Encryption is next. Heart-rate samples are now stored (the sync previously returned an empty result); the per-minute dedup and daily summary are covered by tests; retention condenses detail into 5-minute buckets after 30 days and the summary is rebuilt from them per bucket (P5-09, P6-06). The engine — the part the previous app failed at — is the part that exists and is tested. The six lists and five detail screens are in (phase 11), the Material 3 and warm-visual passes are done (phases 12–13), and phase 15 changed how history arrives: **every run reads today for all permitted types before any older day**, a list shows the 30 days around today without importing anything when you open it, and its **Load more** footer extends that one type to 90 days and then a year when history access is granted. The previous 30 days are re-read at most once a day per type, and the default background interval is four hours.

## Why this project exists

The previous HealthManager read from Health Connect unreliably. This one is rebuilt from scratch with the sync engine as the critical piece, and everything else (Room persistence, UI, settings) designed around it. It is read-only: it never writes to Health Connect and never sends health data off the device.

| Goal | Acceptance criterion |
| --- | --- |
| Startup with data | First frame with cached data under 500 ms (Pixel 9 Pro, release build with a Baseline Profile) |
| Backfilled data | A record inserted dated 3 days ago appears after the next sync, with that day recomputed |
| Deletions | A record deleted in Health Connect disappears from Room and its day is recomputed |
| Resilience | With Health Connect unreachable, all cached data stays visible plus the failure reason |
| No data loss | Interrupting a sync never produces duplicates or gaps on resume |
| Testability | Domain and sync engine at >= 90 % line coverage, written test-first |

## Architecture at a glance

```mermaid
flowchart LR
  hc[("Health Connect")] --> syncer[":core:healthconnect<br/>SDK wrapper, Hc* DTOs"]
  syncer --> engine[":core:data<br/>sync engine, repositories"]
  engine --> db[("Room<br/>:core:database")]
  db --> cards[":feature:steps · heartrate · sleep<br/>weight · calories · exercise"]
  cards --> dash[":feature:dashboard<br/>slots"]
  dash --> app[":app<br/>Hilt, navigation, WorkManager"]
  domain[":core:domain · :core:model<br/>pure Kotlin"] --- cards
```

- One feature module per data type (ADR-020); `:feature:dashboard` owns the layout and `:app` fills its slots.
- No `androidx.health.connect` type leaves `:core:healthconnect`; `:core:domain`, `:core:model` and `:core:testing` are pure Kotlin.
- `Clock`, `ZoneId` and dispatchers are always injected.
- A root `verifyProjectRules` task fails the build when a dependency, an import or a forbidden pattern breaks those rules.
- A failing sync never kills the app: the coordinator classifies the failure, publishes it, and the launchers are guarded. One type failing does not stop the others.
- Every trigger goes through one `SyncCoordinator`: one run at a time, and a trigger that arrives during a run joins it instead of starting a second. The periodic request is unique; a changed interval updates it instead of being ignored.
- The steps card is the first real card: five states, a seven-day strip, and an accessibility value that carries the number rather than leaving it to the bars.
- Pull to refresh and the header button share one path to the ViewModel; the dashboard does not throttle, because joining an in-flight run is the coordinator's job.
- The dashboard frame is slotted: `:feature:dashboard` owns the header, freshness, banners and the grid, and `:app` supplies the hero and card composables, so the dashboard never depends on another feature.
- The periodic sync follows the background permission: granted schedules it, revoked cancels it and enables a daily reminder instead. Heart-rate detail older than 30 days is condensed into 5-minute buckets by a local-only worker that runs regardless of that permission.
- On first launch the v1 WorkManager chain is cancelled and **awaited** before any v2 work is scheduled: two sync engines running at once is the duplicate-data problem the rewrite exists to avoid.

## Tech stack

Kotlin · Jetpack Compose + Material 3 · Hilt · Room 3 (`androidx.room3`, KSP, `SQLiteDriver`) · WorkManager · Preferences DataStore · Health Connect `connect-client` 1.1.0.

Toolchain: AGP 9.5.3, Gradle 9.6.1, Kotlin 2.3.21, `compileSdk 37`, `minSdk 34`, JDK 21. The approved table with a source for every version is [`docs/VERSIONS.md`](docs/VERSIONS.md).

Tests: JUnit 4 + kotlin-test + AssertK + Turbine + Robolectric. Quality: detekt, Spotless/ktlint, Android lint (warnings are errors), Kover with 90 % gates on domain and engine.

## AI provider keys

The AI analysis reads `GEMINI_API_KEY`, `CHATGPT_API_KEY` and `OPENROUTER_API_KEY` from `local.properties` or the
environment. Without them the app builds and the cloud providers are unavailable. **The keys are compiled into the
app** (ADR-038): do not share a build made with yours.

## Build and verify

```bash
./gradlew check                 # tests, lint, detekt, formatting, coverage, project rules
./gradlew test                  # unit tests only
./gradlew :app:assembleDebug    # debug APK
./gradlew spotlessApply         # reformat
./gradlew --stop                # stop stale daemons
```

`local.properties` must point at an Android SDK with `platforms;android-37.2` and `build-tools;37.0.0`.

CI runs the same work as independent jobs — `rules`, `format`, `detekt`, `lint`, five scoped `test` jobs, `coverage`, `build` — so a red check names the concern.

## Documentation

| Document | Contents |
| --- | --- |
| [`docs/HealthManager_definition.md`](docs/HealthManager_definition.md) | Full definition: goals, constraints, data model, engine, plan |
| [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) | Modules, dependency rules, contracts, DI |
| [`docs/SYNC_ENGINE.md`](docs/SYNC_ENGINE.md) | Sync algorithm, write rules, deduplication, error mapping |
| [`docs/DESIGN.md`](docs/DESIGN.md) | Approved (provisional) UI contract: tokens, measured contrast, copy in EN/ES |
| [`docs/adr/`](docs/adr/README.md) | One ADR per closed decision |
| [`BACKLOG.md`](BACKLOG.md) | Work items by phase with "done when" criteria |
| [`docs/tasks/`](docs/tasks/README.md) | Step-by-step spec for every backlog item |
| [`docs/TESTING.md`](docs/TESTING.md) | TDD workflow and the 14 engine acceptance scenarios |
| [`docs/VERIFICATION_LOG.md`](docs/VERIFICATION_LOG.md) | Device questions with their recorded results |

## Privacy

Read-only access to Health Connect. Health data leaves the device only when you allow cloud AI and ask for a report, which is then sent to Google (Gemini), OpenAI or OpenRouter; the on-device AI library sends Google diagnostics without health values ([privacy policy](docs/PRIVACY_POLICY.md)). Database and settings excluded from backups, and the database encrypted with SQLCipher under a key held by the Android Keystore (usable while the device is locked, so background sync keeps working). Health values are never logged.

## Contributing

`main` is protected: every change goes through a pull request with resolved conversations; squash and rebase merges are disabled, so history is merge commits only, and no direct push, force-push or deletion is allowed. The working agreement (TDD, docs and code in the same commit, task protocol) is in [`AGENTS.md`](AGENTS.md).

Read [`CONTRIBUTING.md`](CONTRIBUTING.md) for the branch, commit and check workflow, and [`CODE_OF_CONDUCT.md`](CODE_OF_CONDUCT.md) for how review is conducted. To report a vulnerability, use [`SECURITY.md`](SECURITY.md) — never a public issue.

## License

[MIT](LICENSE) © 2026 David Ruiz.
