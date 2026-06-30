# Firebase / Crashlytics

The app's only Firebase product in use today is **Crashlytics** (crash + non-fatal reporting).
The integration is complete, release-gated, and verified end-to-end. `firebase-analytics` is on the
classpath but only as a Crashlytics dependency — there is **no product analytics** yet. More Firebase
services are planned for the future; this doc is the starting point when adding them.

## Status at a glance

| Piece | State |
|-------|-------|
| Gradle plugins, BoM, dependencies | ✅ done |
| `google-services.json` | ✅ present, package mapping correct |
| Init + release-only collection | ✅ done |
| `CrashReporter` abstraction + Hilt DI | ✅ done |
| Non-fatal reporting in sync + Room converters | ✅ used |
| ProGuard mapping upload (release deobfuscation) | ✅ enabled |
| End-to-end upload verified | ✅ confirmed on API 37 emulator |
| `setUserId` / `updateSystemState` / `logBreadcrumb` | ⚠️ implemented but **never called** |
| Product analytics, Performance, other Firebase services | ❌ not implemented |

## Build setup

Source of truth: [gradle/libs.versions.toml](../gradle/libs.versions.toml). At time of writing:
Firebase BoM `33.1.2`, Crashlytics Gradle plugin `3.0.2`, google-services plugin `4.4.2`
(Crashlytics SDK resolves via the BoM — runtime observed as `19.0.3`).

- Plugins declared `apply false` in [build.gradle.kts](../build.gradle.kts) (root), applied in
  [app/build.gradle.kts](../app/build.gradle.kts): `com.google.gms.google-services` and
  `com.google.firebase.crashlytics`.
- Dependencies in [app/build.gradle.kts](../app/build.gradle.kts): `platform(libs.firebase.bom)`,
  `libs.firebase.crashlytics`, `libs.firebase.analytics`.
- The Crashlytics build-type config sets `mappingFileUploadEnabled = true` for **release** and
  `false` for **debug**, so release stack traces deobfuscate via the uploaded ProGuard mapping while
  debug builds skip the upload. Follow the catalog/`libs.xxx` convention — don't inline coordinates.

## Config file

[app/google-services.json](../app/google-services.json) — Firebase project `healthmanager-davidruiz`.
It maps **both** package names: `com.ruizurraca.healthmanager` (release) and
`com.ruizurraca.healthmanager.debug` (the debug suffix). Keep both entries if you ever regenerate it,
or the debug variant won't initialize Firebase.

## Initialization & collection gate

[HealthManagerApplication.kt](../app/src/main/java/com/ruizurraca/healthmanager/HealthManagerApplication.kt)
(`onCreate`) calls `FirebaseApp.initializeApp(this)` then
`setCrashlyticsCollectionEnabled(!BuildConfig.DEBUG)`.

**Rule: collection is on only in release builds.** Debug builds initialize Crashlytics but do **not**
upload, to avoid dev noise. To test reporting on a debug build you must temporarily flip that flag to
`true` (see *Verifying* below) — and revert it.

## The abstraction (why business code never touches Firebase directly)

Business/data code depends on a domain interface, not the SDK, so it stays testable and framework-free:

- [CrashReporter](../app/src/main/java/com/ruizurraca/healthmanager/domain/repository/CrashReporter.kt)
  — domain interface: `setUserId`, `updateSystemState`, `logBreadcrumb`, `logNonFatal`.
- [CrashLogger](../app/src/main/java/com/ruizurraca/healthmanager/data/logging/CrashLogger.kt)
  — `@Singleton` implementation wrapping `FirebaseCrashlytics.getInstance()`. `updateSystemState`
  sets custom keys for crash context: `health_connect_available`, `has_history_permission`,
  `local_cache_count`, `active_ai_provider`, `device_language`.

**Rule:** inject `CrashReporter` and call it; do **not** call `FirebaseCrashlytics` directly from
business/data code. (Mock it in tests — see [testing.md](testing.md).)

## Dependency injection

- [di/AppModule.kt](../app/src/main/java/com/ruizurraca/healthmanager/di/AppModule.kt) binds
  `CrashLogger` → `CrashReporter` (singleton).
- Room type converters can't be Hilt-constructed by default, so
  [Converters.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/Converters.kt) is a
  `@ProvidedTypeConverter` with an `@Inject` constructor taking `CrashReporter`, and
  [di/DatabaseModule.kt](../app/src/main/java/com/ruizurraca/healthmanager/di/DatabaseModule.kt)
  injects the `Converters` instance and registers it via `.addTypeConverter(converters)`. This keeps
  the converters' deserialization-failure reporting on the same injected abstraction as everything
  else. See [dependency-injection.md](dependency-injection.md) and [persistence.md](persistence.md).

## Current usage (what actually reports today)

Only `logNonFatal` is wired in:

- [SyncWorker](../app/src/main/java/com/ruizurraca/healthmanager/data/sync/SyncWorker.kt) — background
  task failures.
- [SyncHealthDataUseCase](../app/src/main/java/com/ruizurraca/healthmanager/domain/usecase/SyncHealthDataUseCase.kt)
  — initial/incremental/recovery sync failures, with context messages.
- [Converters.kt](../app/src/main/java/com/ruizurraca/healthmanager/data/database/Converters.kt) —
  JSON deserialization failures for the `HeartRateSample` / `SleepStage` columns (returns
  `emptyList()` instead of crashing — part of the Room-cache crash-prevention strategy).

## Known gaps / deferred (intentional, for future work)

These are implemented on the abstraction but **not called anywhere yet** — wiring them up is the main
remaining value:

- `updateSystemState(...)` — the custom-key context above is never set, so crash reports currently
  lack Health Connect / permission / cache / AI-provider / language diagnostics. Natural call sites:
  after permission checks and on dashboard/sync entry points.
- `logBreadcrumb(...)` — no breadcrumbs emitted; natural call sites are navigation and key milestones.
- `setUserId(...)` — never called. The app has no account/stable user identity today; only wire this
  up against a stable (hashed) identifier if/when one exists. Don't invent one.
- **Product analytics** — `firebase-analytics` is present (Crashlytics uses it under the hood) but no
  `logEvent`/screen tracking exists. Adding event analytics is a separate, not-yet-started effort.

## Verifying crash upload

Reports upload on the **next app launch after a crash**, not at crash time. To smoke-test on a debug
build (since collection is off in debug):

1. Temporarily set the collection flag to `true` in `HealthManagerApplication` (revert after).
2. Trigger an uncaught exception, let the app die, then relaunch it.
3. Confirm in logcat (`adb logcat -s FirebaseCrashlytics`): look for
   `Crashlytics report successfully enqueued to DataTransport: <id>`.
4. Check the [Firebase console](https://console.firebase.google.com/project/healthmanager-davidruiz/crashlytics)
   (a few minutes' delay is normal).

Note: the project's `minSdk` is 33, so test on an emulator/device running API 33+. See
[build-and-tooling.md](build-and-tooling.md) for the Gradle/JDK toolchain.

## Rules that matter when changing this

1. **Collection stays release-only** (`!BuildConfig.DEBUG`) unless you're deliberately smoke-testing.
2. **Go through `CrashReporter`**, never `FirebaseCrashlytics` directly, from business/data code.
3. **Never report PII.** User identifiers must be hashed; don't put raw health data or keys into
   custom keys, breadcrumbs, or log messages.
4. **Keep both package mappings** in `google-services.json` (release + `.debug`).
5. **Adding a new Firebase service** — declare versions via the BoM in the catalog, prefer a domain
   abstraction over calling the SDK from business code, and update this doc + the index map.
