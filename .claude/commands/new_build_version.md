---
description: Bump versionName (major/minor/patch), increment versionCode, commit, and build the release APK + AAB
allowed-tools: Read, Edit, Bash, AskUserQuestion
---

Release a new build version of HealthManager v2. Follow these steps exactly, in order. Stop and report if any step fails.

## 0. Read the current version

Read `app/build.gradle.kts` and find `versionCode` and `versionName` inside `defaultConfig`. They are the only
two lines this command changes.

**There is no signing config in this repository.** The release build type is declared in
`build-logic/convention/src/main/kotlin/AndroidApplicationConventionPlugin.kt` with `isMinifyEnabled` and
`isShrinkResources` and **no `signingConfig`**, so `assembleRelease` produces an unsigned artifact. Do not
invent a keystore, do not look for one in `local.properties`, and do not add a signing block as part of a
version bump: signing is a separate decision that needs the owner and a place for the secrets outside git.

## 1. Ask which part to bump

Ask the user which part of the semantic version to increment, offering exactly these three options:

- **major** — increment the major number, reset minor and patch to 0 (`1.4.2` → `2.0.0`)
- **minor** — increment the minor number, reset patch to 0 (`1.4.2` → `1.5.0`)
- **patch** — increment the patch number only (`1.4.2` → `1.4.3`)

## 2. Compute the new versionName

Parse the current `versionName` as `major.minor.patch`. Missing trailing components count as `0`
(`1.0` → `1.0.0`). Apply the chosen increment and always write a full three-part string.

## 3. Increment versionCode

Increment `versionCode` by exactly 1. Play requires it to grow monotonically across every uploaded build.

## 4. Apply the edits

Edit `app/build.gradle.kts` and change only those two lines inside `defaultConfig`.

## 5. Verify before committing

Run the repository's own gate, not a build of the release artifact:

```bash
./gradlew check
```

Look for `BUILD SUCCESSFUL` in the log body. Never pipe Gradle output through `tail`/`head`: it masks the exit
code. A failing `check` blocks the commit; the release artifact is not the check.

## 6. Commit

Stage only the file you changed, by path, and commit:

```bash
git add app/build.gradle.kts
git commit -m "chore(release): bump version to <newVersionName> (versionCode <newVersionCode>)"
```

Use the actual new values in the message. **Do not add a `Co-Authored-By` trailer** (or any trailer naming an
AI agent or tool): commits carry only the human author, per `AGENTS.md`.

## 7. Build the release artifacts

The JDK is pinned by the build itself (`gradle/gradle-daemon-jvm.properties`,
`toolchainVersion=21`). **Do not export `JAVA_HOME` by hand** and do not install a different JDK; if a daemon
misbehaves, stop it and let Gradle start a fresh one:

```bash
./gradlew --stop
./gradlew :app:assembleRelease :app:bundleRelease
```

Check the log body for `BUILD SUCCESSFUL`. The APK is unsigned because the project has no signing config (step 0).

## 8. Report

Report the old → new `versionName` and `versionCode`, the commit hash, and the artifact paths as Gradle prints
them. This project does not rename outputs, so they are the default paths under `app/build/outputs/`:

- `app/build/outputs/apk/release/app-release-unsigned.apk`
- `app/build/outputs/bundle/release/app-release.aab`

Do not state a renamed artifact path: no `outputFileName` rule exists in this repository.
