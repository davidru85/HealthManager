---
description: Bump versionName (major/minor/patch), increment versionCode, commit, and build PROD APK + AAB
allowed-tools: Read, Edit, Bash, AskUserQuestion
---

Release a new build version of HealthManager. Follow these steps exactly, in order. Stop and report if any step fails.

## 0. Pre-flight: verify the release signing config (do this FIRST)

Before touching any version number, confirm the release signing config is present. The signing config in `app/build.gradle.kts` is driven by these four values, read from `local.properties` first, then environment variables:

- `RELEASE_KEYSTORE_PATH`
- `RELEASE_KEYSTORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

The config is considered **present** only if all four are set AND the keystore file at `RELEASE_KEYSTORE_PATH` (resolved relative to the repo root) exists on disk — this mirrors the `storeFile?.exists()` gate in `build.gradle.kts`.

Check `local.properties` (and env vars as fallback) for the four keys, then check the keystore file exists.

**If the signing config is NOT present, STOP immediately: inform the user exactly what is missing (which keys are unset and/or that the keystore file is missing) and do nothing else — do not change any version, do not commit, do not build.**

Only if the signing config is fully present, continue to step 1.

## 1. Read the current version

Read `app/build.gradle.kts` and find the `versionCode` and `versionName` lines inside `defaultConfig` (around lines 62-63). Note their current values.

## 2. Ask which part to bump

Use the `AskUserQuestion` tool to ask the user which part of the semantic version to increment, offering exactly these three options:

- **major** — increment the major number, reset minor and patch to 0 (e.g. `1.4.2` → `2.0.0`)
- **minor** — increment the minor number, reset patch to 0 (e.g. `1.4.2` → `1.5.0`)
- **patch** — increment the patch number only (e.g. `1.4.2` → `1.4.3`)

## 3. Compute the new versionName

Parse the current `versionName` as `major.minor.patch`. If it has fewer than three components (e.g. `1.0`), treat the missing trailing components as `0` (so `1.0` → `1.0.0`). Apply the increment the user chose. Always write the new `versionName` as a full three-part `major.minor.patch` string.

## 4. Increment versionCode

Increment `versionCode` by exactly 1.

## 5. Apply the edits

Edit `app/build.gradle.kts` to set the new `versionCode` and `versionName` in `defaultConfig`. Only change those two lines.

## 6. Commit

Stage and commit the change:

```bash
git add app/build.gradle.kts
git commit -m "chore(release): bump version to <newVersionName> (versionCode <newVersionCode>)"
```

Use the actual new values in the commit message. End the commit message with the standard Co-Authored-By trailer.

## 7. Build the PROD APK and AAB

Build the release artifacts. To avoid the known Gradle JDK daemon issue on this machine, stop any stale daemon first and export the Temurin JDK:

```bash
cd /Users/davidruizurraca/Projects/HealthManager
export JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-25.jdk/Contents/Home
./gradlew --stop
./gradlew assembleRelease bundleRelease
```

Do not pipe gradle output to `tail`/`head` — it masks the real exit code. Check the log body for `BUILD SUCCESSFUL`.

## 8. Report

Report the old → new `versionName` and `versionCode`, the commit hash, and the paths of the generated artifacts:

- `app/build/outputs/apk/release/health-manager-<versionName>-<versionCode>.apk`
- `app/build/outputs/bundle/release/health-manager-<versionName>-<versionCode>.aab`
