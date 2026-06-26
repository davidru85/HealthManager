# Build & Tooling

Single-module Gradle (Kotlin DSL) project, dependencies centralized in a version catalog. Use the
**wrapper** (`./gradlew`) for everything.

## Key versions (source of truth: [gradle/libs.versions.toml](../gradle/libs.versions.toml))

Read the catalog before assuming a version — do not hardcode versions in `build.gradle.kts`. At time
of writing: Kotlin 2.2.10, AGP 9.2.1, KSP, Java 11. Compose BOM 2026.02.01, Room 2.8.4, Hilt 2.59.2,
WorkManager 2.10.0, Health Connect 1.1.0-alpha11, Ktor 2.3.12, AICore 0.0.1-exp01, MockK 1.13.12,
Detekt 1.23.8, ktlint plugin 12.1.1.

SDK levels (in [app/build.gradle.kts](../app/build.gradle.kts)): `minSdk 33`, `targetSdk 36`,
`compileSdk 36`. Namespace/appId `com.ruizurraca.healthmanager`; debug build appends `.debug`
(installable side-by-side, distinct launcher background — see [AGENTS.md](../AGENTS.md)).

Adding a dependency: add the version + library alias to `libs.versions.toml`, then reference
`libs.xxx` in `app/build.gradle.kts`. Don't inline coordinates.

## Common commands

```bash
./gradlew assembleDebug         # build debug APK
./gradlew build                 # full build (compile + tests + lint)
./gradlew test                  # JVM unit tests
./gradlew connectedAndroidTest  # instrumented tests (device/emulator required)
./gradlew detekt ktlintCheck    # static analysis — run before declaring work done
./gradlew installDebug          # install debug build on a connected device
```

An `android` CLI skill is available for SDK/emulator/deploy orchestration.

## Secrets / API keys

[app/build.gradle.kts](../app/build.gradle.kts) reads `GEMINI_API_KEY` / `CHATGPT_API_KEY` / `OPENROUTER_API_KEY` from
`local.properties` first, then the same-named env var (CI), and exposes them as `BuildConfig` String
fields (empty when unset). `buildConfig = true` is enabled. Empty key ⇒ that AI provider is skipped.
**Never commit keys or print their values.** See [ai-analysis.md](ai-analysis.md).

`local.properties` example (gitignored):

```properties
GEMINI_API_KEY=your_key_here
CHATGPT_API_KEY=your_key_here
OPENROUTER_API_KEY=your_key_here
```

## Plugins applied

`com.android.application`, Kotlin Compose, kotlinx-serialization, KSP (Room + Hilt + Hilt-work
compilers), Hilt, Detekt, ktlint. KSP — not kapt — does annotation processing.

## Static analysis

- **Detekt** config: [config/detekt/detekt.yml](../config/detekt/detekt.yml), `buildUponDefaultConfig
  = true`. It also helps guard architectural boundaries (e.g. framework types leaking into `domain`).
- **ktlint** enforces Kotlin style; match the surrounding code. Many issues are auto-fixable with
  `./gradlew ktlintFormat`.

Both must pass before work is considered done.

## Build-type / icon notes

Adaptive launcher icons live in [app/src/main/res/](../app/src/main/res/); the **debug** build
overrides only the icon background (amber/orange) via
[app/src/debug/res/](../app/src/debug/res/) so the debug app is visually distinct. Full details in
[AGENTS.md](../AGENTS.md#launcher-icons).

## CI-relevant gotchas

- `connectedAndroidTest` needs a device/emulator; it won't run in a plain JVM CI step.
- Room `exportSchema = false` + `fallbackToDestructiveMigration` — see the migration warning in
  [persistence.md](persistence.md). Room schema exporting is disabled; there is no `app/schemas` directory checked in.
