# AGENTS.md: HealthManager (v2, rebuilt from scratch)

Instructions for AI coding agents (and humans) working in this repository. Read this file first, then the document that covers your task.

## What this project is

Android app that reads six data types from Health Connect (steps, exercise, sleep, weight, heart rate, calories burned), persists them in **Room** (single source of truth for the UI) and keeps them current through the **Health Connect Changes API**. v1 is **read-only**. AI/LLM analysis comes after the MVP.

The sync engine is the critical piece (the previous app failed here). It is validated first through the **steps vertical slice**.

Source of truth for the design: `docs/HealthManager_definition.md`. If code and definition disagree, stop and raise it; do not silently diverge. Decisions live as ADRs in `docs/adr/`. See "Documentation and code stay in sync" below.

## Document map

| File | Use it for |
| --- | --- |
| `docs/HealthManager_definition.md` | Full definition, constraints, data model, engine, plan |
| `BACKLOG.md` | Work items by phase, with status and "done when" criteria |
| `docs/adr/` | One ADR per closed decision (index in `docs/adr/README.md`) |
| `docs/ARCHITECTURE.md` | Modules, dependency rules, contracts, DI |
| `docs/SYNC_ENGINE.md` | Sync algorithm, write rules, dedup, error mapping |
| `docs/DESIGN.md` | UI/UX design (draft; to be refined by a UI/UX agent before UI implementation) |
| `docs/tasks/` | Step-by-step specs for every backlog item (read `README.md` and the item's file before starting it) |
| `docs/TESTING.md` | TDD workflow, the 14 acceptance scenarios, test tooling |
| `docs/VERIFICATION_LOG.md` | Open questions to verify on a real device, with results |
| `docs/INCIDENTS.md` | Process failures that reached `main`, what they cost, and the guard that prevents them |
| `docs/VERSIONS.md` | Approved version table per artifact, with the source checked |
| `docs/AI_DECISIONS.md` | Phase 19: choices open to review, consequences of the phase order and provider risks |
| `README.md` / `README.es.md` | Repository entry point (English / Peninsular Spanish); keep both in sync |
| `docs/REPLACING_V1.md` | Steps to replace the old HealthManager as an update |
| `docs/PLAY_RELEASE.md` | Play Console declarations and release checklist |
| `docs/user_actions.md` | Everything the owner has to do: decisions, device runs, Play submissions |

## Language of interaction

- The user may write in **any language** (typically English or Spanish).
- The agent must **always respond in Peninsular Spanish (Spanish from Spain)**, regardless of the language of the user's message, unless the user explicitly instructs otherwise.
- This applies to chat replies, explanations, questions and reports. It does not change the language of artifacts: documentation stays in English (see below), and code, identifiers, comments, commit messages and logs stay in English.

## Documentation language policy

- All documentation is written in **English** (`AGENTS.md` and `BACKLOG.md` at the root; everything else under `docs/`).
- There are no translated copies of the documentation. Do not create a `docs/es/` tree or language-suffixed filenames inside `docs/`.
- The two repository entry points are the only exception: `README.md` (English) and `README.es.md` (Spanish) stay in sync in the same change; everything they describe still lives, in English, under `docs/`.
- Filenames are case-sensitive in practice (CI and Linux): use exactly the names in the document map (e.g. `docs/TESTING.md`, never `docs/testing.md`).

## Documentation and code stay in sync

- A change to behaviour, contracts, schema, module boundaries, commands or tooling updates the affected document **in the same commit**. A code change without its doc update is incomplete.
- Precedence: the definition and ADRs win over code that contradicts them. If code and a document disagree, do not pick a side silently: stop, tell the user, and fix whichever is wrong in the same change (new/updated ADR if it is a decision).
- Detail documents (`ARCHITECTURE.md`, `SYNC_ENGINE.md`, `TESTING.md`) must never contradict the definition; if they do, the definition prevails until the user decides otherwise.
- Before declaring work done, grep the docs for names you renamed or removed.

## Non-negotiable principles

1. **Room is the UI's single source of truth.** The UI never queries Health Connect.
2. **Idempotent sync.** Applying the same change batch twice leaves the DB identical (upsert keyed by `hc_id`).
3. **Atomicity.** A change page's data, its dirty days and the new token commit in one Room transaction. Exception (ADR-033): heart rate applies a page in several transactions and saves the token after the whole page.
4. **Isolated domain.** No `androidx.health.connect` type leaves `:core:healthconnect`. `:core:domain` and `:core:model` are pure Kotlin (no Android).
5. **Stale-while-revalidate.** Show cached data with its age; never replace content with a spinner after the first emission.
6. **Never sum or show repeated data.** Steps and calories: always the Health Connect aggregate, never sum records locally.

## Tech stack (decided)

- Kotlin, Gradle Kotlin DSL, `libs.versions.toml`, `build-logic` included build with convention plugins.
- `compileSdk = 37` (ADR-023), `targetSdk = 36`, AGP **9.5.3** on Gradle 9.6.1 with built-in Kotlin (8.9.1 is the SDK floor, not the chosen version), **minSdk 34**. Every approved version lives in `docs/VERSIONS.md` and `gradle/libs.versions.toml`.
- Room **3.0.x** (`androidx.room3`) with KSP and a `SQLiteDriver`; SQLCipher via its own driver (injected by Hilt).
- `androidx.health.connect:connect-client` **1.1.0** (stable). Do not move to 1.2.0 until beta/stable. `connect-testing` 1.0.0-alpha03 for fakes.
- Hilt (+ `hilt-work`), WorkManager (default initializer disabled), Compose + Material 3, coroutines/Flow.
- Preferences DataStore (`androidx.datastore:datastore-preferences`) for settings, behind `SettingsRepository` (D-06).
- Quality: detekt + Spotless with ktlint, lint warnings as errors, Kover. CI on GitHub Actions.
- Tests: JUnit 4 + `kotlin.test` + AssertK + Turbine + Robolectric + `kotlinx-coroutines-test`; `connect-testing` for Health Connect fakes; `room-testing`, `work-testing`, Compose UI Test. JUnit 5 is not used (Robolectric and the AndroidX test tools require JUnit 4) (D-04).
- **`gradle/libs.versions.toml` is the source of truth for every version.** Read it before assuming a version; versions quoted in prose may be stale. `verifyProjectRules` compares `docs/VERSIONS.md` and the Gradle wrapper against it on every build, so the approved table cannot drift from what the build resolves without failing `./gradlew check`. The Gradle version is dictated by the AGP in use: do not upgrade one without checking the other.
- JDK: the build runs on **JDK 21** (daemon JVM pinned in `gradle/gradle-daemon-jvm.properties`, `toolchainVersion=21`). Do not export another `JAVA_HOME` by hand; if a daemon misbehaves, run `./gradlew --stop` first. Gradle 8.x does not run on Java 25; the build uses Gradle 9.6.1.

## Module layout and dependency rules

```
:app  :build-logic
:core:model  :core:domain  :core:database  :core:healthconnect  :core:data
:core:designsystem  :core:testing  :core:ui  :core:ai
:feature:insights   (the AI report, P19-15)
:feature:onboarding  :feature:dashboard  :feature:settings
:feature:steps  :feature:heartrate  :feature:sleep  :feature:weight  :feature:calories  :feature:exercise   (one per data type, ADR-020)
:baselineprofile   (com.android.test, depends on :app only; P10-01)
```

- `:core:model`, `:core:domain` and `:core:testing` are Kotlin JVM with no Android dependency.
- Features depend on `:core:model`, `:core:domain` and `:core:designsystem` only. **Never on `:core:data`**, and **never on another feature module**; Hilt binds implementations in `:app`, which also composes the dashboard by filling the slots of `:feature:dashboard` with each data type's card (ADR-020).
- `:core:data` depends on `:core:domain`, `:core:database`, `:core:healthconnect`.
- `:core:ui` holds the list and detail components that several features share (the charts, the scaffold, the
  states, the heart-rate chart card); it depends on `:core:model`, `:core:domain` and `:core:designsystem`, and
  every feature may depend on it (ADR-034).
- `Clock`, `ZoneId` and dispatchers are **always injected**, never read statically (`Clock.systemUTC()`, `ZoneId.systemDefault()`, `Dispatchers.IO` in code are bugs). The only exceptions are the Hilt providers in `:app/di` (`TimeModule.kt`, `CoroutinesModule.kt`) and `LocaleProviderImpl`, which construct the real values once; every other file must use the injected ones.
- Details: `docs/ARCHITECTURE.md`.

## TDD workflow (mandatory)

Red, green, refactor, inside out: domain, sync engine, Room, ViewModels, UI.

1. Write the failing test first and **see it fail for the right reason**.
2. Write the minimum code to pass.
3. Refactor with tests green.
4. Domain and sync engine must stay at **>= 90 % line coverage** (Kover).
5. Engine tests assert on **Room's final state**, not on internal calls.
6. Use `StandardTestDispatcher`, `FakeClock`, and builders from `:core:testing` (e.g. `aStepsRecord(day = 13, count = 1200)`).
7. The 14 engine acceptance scenarios (`docs/TESTING.md`) are written before any syncer.

Do not claim a task is done without running the relevant tests. Report failures verbatim.

## Conventions

### Naming
- Packages: the base package equals the applicationId, `com.ruizurraca.healthmanager` (D-01: release `com.ruizurraca.healthmanager`, debug `com.ruizurraca.healthmanager.debug`); module code lives in `<base>.core.<module>` and `<base>.feature.<module>` (`docs/tasks/README.md` section 4.1). The applicationId is the same as the old app so v2 replaces it as an update (`docs/REPLACING_V1.md`).
- Entities: `XxxEntity`; tables `snake_case` as in the definition (`steps_record`, `daily_steps`, `sync_state`, `dirty_day`, ...).
- Use cases: verb phrase + `UseCase` (`ObserveDashboardUseCase`). Repositories: interface in domain, `XxxRepositoryImpl` in data.
- DTOs from Health Connect: `Hc` prefix (`HcChangesPage`, `HcRecordsPage`, `HcDailyAggregate`).
- Tests: `` `given X when Y then Z` `` style or equivalent readable names.

### Code style and consistency
- Match the surrounding code's style; the formatter and detekt are the arbiter, not taste.
- Prefer **exhaustive `when`** over `else` on sealed types (record types, `SyncFailure`, UI state) so a new case becomes a compile error, not a silent default.
- Prefer small, immutable data classes and explicit types at module boundaries.
- Do not suppress detekt/lint findings to get green; fix them or raise it.

### Where new code goes
- Domain contracts (repository interfaces, use cases, models) → `:core:domain` / `:core:model`.
- Room entities, DAOs, migrations → `:core:database`. Health Connect access and `Hc*` DTOs → `:core:healthconnect`.
- Repository implementations and syncers → `:core:data`.
- **DI bindings are registered in `:app`** (Hilt modules); features never depend on `:core:data`. A new binding goes in the matching `:app` module, not in the feature.
- A new data type follows the recipe in `docs/ARCHITECTURE.md` ("Adding a data type", written in backlog item P5-13) and the steps vertical slice as the template.
- New module or changed dependency direction: ask first.

### Data model
- Times: epoch millis (`Long`) + offset seconds (`Int?`) exactly as Health Connect returns them.
- `local_date`: ISO text `yyyy-MM-dd`, computed on write from the record's offset, falling back to the device zone. Always indexed.
- Every record table has `origin_package` and `last_modified`.
- Days with no data are stored as "no data", **not zero**.
- Schema is exported and versioned in git; **every migration has its own test**.
- Bumping the schema version without a migration crashes the app on upgrade. Never change an entity casually: a schema change is an explicit item with a migration, its test and the exported schema in the same commit. Destructive fallback migration is not allowed outside debug.
- `IN (:ids)` queries chunked at 500.

### Sync rules (do not break)
- Request the changes token **before** the initial read.
- One token and one `sync_state` row **per data type**.
- Conditional upsert in Kotlin: write only if incoming `last_modified` >= stored.
- A record moving day marks **both** old and new day dirty.
- Deletions only carry the id: read the stored dates **before** deleting.
- Children (sleep stages, HR samples) replaced as a block in the same transaction.
- Aggregate per local day with `aggregateGroupByPeriod` and **`LocalDateTime`** ranges (never `Instant`).
- Do not filter origins by a hard-coded package name.
- Sync is sequential per type; one run at a time (process-wide `Mutex`); concurrent triggers join the in-flight run, except `PERMISSIONS_GRANTED`, which queues its own run because the engine read the grants before the grant arrived (POT-002, `docs/SYNC_ENGINE.md`).
- Sync is **never** launched from a ViewModel `init`; it comes from the process-level trigger.

### UI
- Collect with `collectAsStateWithLifecycle()`; `stateIn(WhileSubscribed(5_000))`.
- `Loading` exists only until Room's first emission.
- Errors are non-blocking (banner/snackbar). "No records" and "0 steps" use different copy.
- Warn visibly when data is older than 24 h.

### Privacy and security
- Read permissions only; never write to Health Connect.
- Database excluded from backups (`dataExtractionRules`) from v1.
- SQLCipher key protected by Android Keystore without requiring an unlocked device; on key loss, delete DB and resync.
- Never log health data values. Logs may contain counts, types and error classes only.
- **Secrets and API keys** (future LLM providers, signing, Play) are read from `local.properties` or environment variables, exposed to code through `BuildConfig` fields or injected config, and are **never hardcoded, committed or logged**, not even partially. A provider with no configured key is a no-op, not a crash. `local.properties`, keystores and `google-services.json`-style files stay in `.gitignore`.
- No health data leaves the device, with one exception from P19-09 on: the consented AI path of ADR-037 and
  ADR-040, the only reason the app may declare `INTERNET`, and the diagnostics the on-device library sends on its
  own, which carry no health value (ADR-041). The other exception is a report the user exports and sends through
  the system share sheet to an app they pick (ADR-043). Nothing else is sent anywhere.

## Commands

Every command below was executed on this skeleton.

```
./gradlew check                    # unit tests + lint + detekt + Spotless + Kover verification + verifyProjectRules
./gradlew verifyProjectRules       # module allow-list, imports and forbidden patterns only
./gradlew test                     # every module's unit tests
./gradlew :core:domain:test        # one module's fast JVM tests
./gradlew spotlessApply            # reformat Kotlin and Gradle files
./gradlew detekt                   # static analysis
./gradlew koverHtmlReport koverVerify   # coverage report and gates
./gradlew :app:assembleDebug       # debug APK
./gradlew :app:assembleRelease     # release APK (unsigned locally)
./gradlew --stop                   # stop stale daemons (first thing to try on JDK/daemon errors)
./gradlew clean                    # required after changing KSP/Hilt dependencies
```

Reports: `<module>/build/reports/kover/html/index.html` (coverage), `<module>/build/reports/detekt/detekt.html` (static analysis), `<module>/build/reports/lint-results-*.html` (lint).

**CI is verified locally, never discovered on GitHub.** Local machines are more powerful than the CI runners, so a failure found in the pipeline is a failure that should have been caught here. No commit, and no task completion, until `tools/ci-local.sh` reports all twelve jobs PASS; a failing job is fixed before proceeding, never pushed to be diagnosed remotely.

**Before committing a task, run `tools/ci-local.sh`.** It executes, locally and in the same order, every job the GitHub workflow runs, so a failure is found here and not in the pipeline. Report its output verbatim; a job marked FAIL blocks the commit.

**Before declaring any task done, run `./gradlew check`** as well, and report failures verbatim. Never pipe Gradle output through `tail`/`head`: it masks the exit code. Look for `BUILD SUCCESSFUL` in the log.

The full suite currently runs in under a minute; keep it that way by scoping fast feedback to the touched module and running `check` once at the end.

### Emulator and device (verified on v2, 2026-12-14)

**User action required** before any command below: a device or emulator must be attached and authorized, and every command must select it explicitly (`adb -s <serial>` or `export ANDROID_SERIAL=<serial>`). Never pick an arbitrary "latest" APK; use the exact path printed by the build. Do not install on a physical device the task did not name.

Verified on `Pixel_9_Pro` AVD (Android 17 / API 37):

- **`./gradlew :app:installDebug` works** (`ANDROID_SERIAL=emulator-5554`); v1's APK-renaming failure no longer applies (V-08).
- **`./gradlew :app:connectedDebugAndroidTest` works**; `PackageNameSmokeTest` runs on `Pixel_9_Pro(AVD) - 17` (V-09). The adb route stays as a fallback:
  ```
  find app/build/outputs/apk/androidTest/debug -name '*-androidTest.apk' -print
  adb -s <authorized device serial> install -r <that exact APK>
  adb -s <authorized device serial> shell am instrument -w -r <applicationId>.test/androidx.test.runner.AndroidJUnitRunner
  ```
- **Debug applicationId** is `com.ruizurraca.healthmanager.debug` (D-01): `adb -s <serial> shell monkey -p com.ruizurraca.healthmanager.debug 1`. The release applicationId is `com.ruizurraca.healthmanager`.
- **Pre-grant Health Connect permissions**: `adb -s <serial> shell pm grant com.ruizurraca.healthmanager.debug android.permission.health.READ_STEPS` (and the other read permissions).
- With a physical device and an emulator both attached, set `ANDROID_SERIAL` or adb commands are ambiguous.
- **Spotless covers main Kotlin sources** (`core/model/src/main/...` seeded violation fails `spotlessKotlinCheck`), so both Spotless and detekt gate the Kotlin style (V-10).
- Launching an emulator headless: `emulator -avd Pixel_9_Pro -no-snapshot-load -no-boot-anim -gpu swiftshader_indirect -no-window`; wait for `sys.boot_completed=1`, not just the device line.
- **Simulators are ephemeral.** Start as many as a task needs, but stop each one (`o2ctl services stop emulator`, or `adb -s <serial> emu kill`) as soon as it is no longer needed, and always before ending the task that started it. A simulator left running holds several GB of RAM and CPU; leaving one behind is a defect in the task, not a convenience.

## Mandatory delivery workflow

This is the binding protocol for every unit of work in this repository. It is not advisory: the branch, the
commits, the pull request and the continuation into the next sub-phase are the deliverable, and an agent that
writes correct code and stops before them has not finished the task. An agent that departs from the numbered
list below has failed the task, whatever the quality of its code.

### The protocol (1-11)

1. **One branch per sub-phase.** Created **before the first edit**, named `task/<sub-phase>-<slug>`. Never
   edit on `main`, not even one file, not even to move the changes afterwards.
2. **One commit per task.** Every backlog item of the sub-phase is its own commit, in backlog order, with its
   tests and its documentation. Never squash a sub-phase into one commit; the commit list is how a reviewer
   maps code to tasks.
3. **TDD for every task.** The failing test comes first and is seen failing **for the right reason**, then the
   minimum code to pass it, then the refactor with the tests green. Where an item allows it, mutate the code
   the test protects and confirm the test fails: a test that cannot fail is not evidence.
4. **Local CI/CD before the PR.** When the sub-phase is complete, run `./gradlew check` and
   `tools/ci-local.sh` (all twelve jobs). Any failure is the agent's to diagnose and fix before opening the
   PR: read the job log, separate a real defect from infrastructure, and never push to let GitHub find it.
5. **Open the PR only after local CI/CD is green.** One PR per sub-phase, with a body that names each commit
   and its task, what was verified, and anything deliberately not done. Never one PR per commit of a
   sub-phase, and never two sub-phases in one PR.
6. **Monitor every open PR, and keep monitoring it until it merges.** Watch it until every check is green on
   its **own head SHA** — a green run on an older SHA is not a green PR; `tools/pr-gate.py` enforces exactly
   that — and then keep a watcher on the PR state, because the merge is what ends the monitoring, not the
   last green check. The monitoring covers **every open PR at once**, never a single chosen one, and a PR
   that has merged or closed leaves the set and is never watched again.
7. **A red check on GitHub is the agent's to fix.** Diagnose it, push the fix, and monitor again. Never merge
   past a red check and never wait for the reviewer to report it.
8. **The PR is reviewed manually on GitHub by a human reviewer.** The agent never approves a PR, never merges
   one, never enables auto-merge and never dismisses or re-requests a review. A green CI is not an approval.
9. **The reviewer approves and merges into `main`.** The remote branch is deleted automatically on merge.
10. **On approval, the agent stops monitoring.** It detects the merge itself, deletes the **local** branch,
    and synchronizes `main` (`git checkout main`, `git reset --hard origin/main`, `git fetch --prune`). It
    never asks whether to continue.
11. **Then it repeats the process for the next sub-phase**, starting from the synchronized `main`, with the
    next item from `BACKLOG.md` in the order its sections appear.

Steps 1-11 are the protocol; the sections below add the detail that makes them checkable.

### Detail that makes the protocol checkable

**Who does what.** The agent creates the branch, writes the commits, opens the PR, verifies it, watches it,
detects the merge and continues. The owner reviews, approves, merges, decides design and accepts or rejects
ADRs. A PR merges because the owner approves it, **not** because CI is green.

**Verification order** (steps 3-5), without shortcuts:

1. **Red first.** The test fails for the right reason before any production code.
2. **`./gradlew check`** green, never filtered through `tail`/`head`: the filter hides the exit code. Look for
   `BUILD SUCCESSFUL` in the log.
3. **`tools/ci-local.sh`** with all twelve jobs `PASS`. The stamp it leaves (`/tmp/ci-local.result`) must be
   for the **exact HEAD**; if you commit afterwards, run it again.
4. **`tools/pr-gate.py`** at `FAILURES: 0`, **after** `ci-local.sh`. The gate checks what local CI cannot:
   check-runs exist on the exact SHA, the branch does not conflict with its base, no conflict marker is
   tracked, and the work is not on `main`.
5. **Proof the test bites.** Mutate the code the test protects and confirm the test fails.

**A red job is not automatically a code defect.** Read the job log first. A `429` from Maven Central, a Gradle
configuration-cache serialisation error or a job stalled for twenty minutes resolving dependencies is
**infrastructure**: re-run that job and say so. Fixing code that was never broken wastes a review cycle and
hides the real cause.

**PR states** (steps 6-10) and the mandatory action for each:

| Observed state | Action |
|---|---|
| Open, CI pending | Watch it. Do not report it as green. |
| Open, CI green on the head SHA | Run `pr-gate.py`, report the **SHA** that green belongs to, and **keep monitoring** the PR state until the merge |
| Open, CI red | Read the log, separate defect from infrastructure, fix and push, monitor again |
| Open, changes requested | Fix on the same branch and verify again |
| **`MERGED`** | Steps 10-11, **without being asked**; the PR leaves the watched set |
| Closed without merging | The only case where you ask: whether the work should be resumed; it leaves the watched set |

**Monitoring covers every open PR, from open to merge.** A green CI is not a reason to stop watching: between
the green run and the owner's merge the agent keeps a watcher on the PR state (`gh pr view <n> --json
state,mergedAt`, polled on a timer or through a background job, over the list from `gh pr list --state open`),
so a merge wakes it instead of being discovered a turn later. The rule has two halves and both are binding:

- **Always monitor open PRs.** Every PR the agent opened is watched until it merges; a turn never ends with
  an open PR nobody is watching, and the agent never asks the owner whether to continue.
- **Stop monitoring a PR once it is merged or closed.** A `MERGED` or `CLOSED` PR leaves the watched set the
  moment it is seen: its watcher stops, steps 10-11 run, and it is never polled again. Watching a PR that
  already merged is noise, not diligence.

**Polling cadence follows the clock.** Inside the owner's working day (**09:00-17:00 Europe/Madrid**) a
watcher polls every **30 s** while its CI run is still in flight and every **120 s** once the PR is green and
only the merge is outstanding. Outside those hours it polls on a **longer interval** (ten minutes is the
default) and it does not poll at all once the turn ends: the merge is detected at the start of the next turn
by the `gh pr list`/`gh pr view` checkpoint, not by holding a turn open overnight. The cadence never changes
**what** is watched — every open PR, until it merges — only how often it is asked.
Reporting a PR as "waiting for approval" while it is already merged is the failure this rule prevents.

**Merge detection is self-driven** (step 10). An agent that reports "PR waiting for approval" and is then
told by the owner that it already merged has **failed** the protocol. It has happened in this repository and
must not happen again.

- **At the start of every turn**, before any other work:

  ```bash
  gh pr list --state open
  gh pr view <n> --json state,mergedAt,headRefOid
  git fetch --prune && git log --oneline -3 origin/main
  ```

- **At every checkpoint** while a PR is open (after each push and before yielding the turn): `gh pr checks <n>`
  and the same `gh pr view`.
- `MERGED` means: `git checkout main`, `git reset --hard origin/main`, `git branch -d <merged-branch>`, then
  `git checkout -b task/<next>`. Never ask "may I continue?" and never idle waiting for an approval.

**While the PR is open**, the sub-phase's remaining items are **further commits on the same branch** (one
commit per item), pushed and re-verified. That is not stacking: it is the same unit of review, and step 5
forbids splitting a sub-phase across several PRs. What is forbidden is branching the **next** sub-phase off an
unmerged one, or putting two sub-phases in one PR.

**Legitimate stops.** Work stops only for a real blocker, with evidence, and the list is closed:

1. **An unanswered design question** the item declares blocking (an unanswered `[Qn]`).
2. **A hard stop in the item itself** (for example, an SDK artifact that does not match the specification).
3. **A step marked "User action required"**: a device, a Play Console submission, an ADR the owner must accept.
4. **Tools that cannot reach the information** after a genuine attempt.

Everything else is reachable work and gets done: a red CI is diagnosed, a conflict is resolved, and a gap in
the specification is reported and corrected in the same change.

**Non-negotiable invariants** (steps 8-10): no auto-merge in the repository and no `gh pr merge --auto`; the
agent never approves or merges; `main` is entered only through a PR with the twelve checks green on the merge
SHA and the conversations resolved; a merged branch is never rewritten and never reused; every merged branch
is also deleted locally after `git fetch --prune`.

## Working agreement for agents

- **Remind the owner of the AI provider check.** While development uses free or cheap models, the agent in use is
  responsible for this reminder; nothing is installed or scheduled on the owner's machine (owner, 2026-12-31).
  **At the start of every session**, read the date of the last "Recurring check" in `docs/VERIFICATION_LOG.md`; if
  two days or more have passed, tell the owner it is due, run `python3 tools/check-ai-models.py` if they agree,
  report the result and record the date there. What the check decides is in `docs/tasks/P19.md` section 2.
- **Before starting an item**, read `docs/tasks/README.md` (protocol, hard stops, canonical names, Definition of Ready) and the item's section in `docs/tasks/P<n>.md`.
- **Pick work from `BACKLOG.md`**, in the order its sections appear. Phase numbers follow that order, except that phases 2-8 are first done for **steps only** (vertical slice), then repeated for the other types. Item and phase numbers are renumbered only when the owner asks for it, and the mapping is recorded as an `SC` row in `docs/tasks/README.md`.
- Update the item's status in `BACKLOG.md` when you start and finish it.
- A new decision, or a change to a closed one, requires a new/updated ADR in `docs/adr/` and an entry in the decision log of the definition. Do not reopen closed decisions without the user.
- Resolve a "Pending verification" item by recording the result in `docs/VERIFICATION_LOG.md` and, if it changes the design, an ADR.
- Ask before: adding a dependency not in the catalog, changing a module boundary, changing the schema outside a migration, or anything outward-facing (Play Console, pushes, releases).
- Keep changes small and focused: one concern per commit, tests with the code they cover.
- Do not commit secrets, keystores or signing configs.
- **Never attribute work to an AI agent, anywhere.** No `Co-Authored-By` or `Signed-off-by` trailer and no "generated with"/"written by" line naming a model, assistant or tool — not in a commit message, not in a PR title, body or comment, not in code, comments, KDoc, test names, documentation, `BACKLOG.md` **State** notes, ADRs or reports. Commits carry only the human author. This is a mandatory, standing requirement for every artifact in this repository, not a per-task instruction; a change that adds such a credit is rejected, and `tools/pr-gate.py` fails the PR that carries one.
- **Create the branch before the first edit.** Never edit a file on `main` (or on a branch that is not the task's own): the first action of a task is `git checkout -b task/<name>`. Editing on `main` and moving the changes afterwards is forbidden even though it is recoverable, because it risks committing, rebasing or pushing the wrong thing. `tools/pr-gate.py` fails a branch that carries commits on `main`, and `git status` on `main` must be clean.
- **A `@HiltViewModel` is obtained with `hiltViewModel()`, never with `viewModel()`.** The plain Compose `viewModel()` has no Hilt factory: it reflectively looks for a no-arg constructor, and a Hilt ViewModel has none, so the process dies with `Cannot create an instance of class …` before the first frame. Inside a `NavHost` the owner is the `NavBackStackEntry`, which has no Hilt factory at all, so the correct call is `hiltViewModel()` from `androidx.hilt.lifecycle.viewmodel.compose` (artifact `androidx.hilt:hilt-lifecycle-viewmodel-compose`). Compose the **real** entry point in the regression test: composing the route alone passes even with the bug.
- **Every composable has a `@Preview`.** A screen, a component, a theme: each one gets a preview (light and dark where the theme matters) so it can be inspected without building a device image. A preview is also the cheapest way to notice a layout that clips at 200 % font scale. A composable without one is incomplete.
- **A resource lands with the screen that uses it.** Lint fails an unused drawable, and it is right: adding the 19 approved icons before the cards exist makes `UnusedResources` a real error that has to be suppressed. The icons are committed with the P8 screens that consume them; the design list stays the source of truth for which ones.
- **Keep both READMEs current in every PR.** `README.md` is the default document GitHub shows, so it stays the canonical one; `README.es.md` is its **Peninsular Spanish** translation and must be updated in the same PR whenever `README.md` changes. Both open with a language switch (`**English** · [Español (España)](README.es.md)` and its mirror), so a reader can reach the other version in one click. A translated README that lags the English one is a defect, not a nice-to-have.
- **Stage by path, never `git add -A`.** `-A` sweeps in whatever is lying around: it committed 1.1 MB of screenshots from an excluded `mockups/` directory, and a stray build artifact before that. Add the files you edited, by name; `git status --short` first, always.
- **A red check is not automatically a code defect.** Read the job log before touching code. A `429` from Maven Central, a Gradle configuration-cache serialisation error, or a job that stalls for twenty minutes in dependency resolution are infrastructure: re-run the job and say so. Fixing code that was never broken wastes a review cycle and hides the real cause.
- **Delete the local branch when its PR merges.** GitHub deletes the remote branch on merge; the local one must follow, or the repository accumulates dead branches whose upstream is `gone`. After a merge: `git fetch --prune`, then `git branch -d <branch>` (or `-D` if it was rebased). Never leave a merged task branch behind, and never delete `main` or the branch you are working on.
- **A merged PR is the instruction to continue.** Check the state of your own PRs at the start of every turn and at every checkpoint (`gh pr view <n> --json state,mergedAt,headRefOid`, plus `git fetch --prune`), and act on `MERGED` without being told: sync `main`, delete the local branch, and start the next backlog item. Reporting a PR as "waiting for approval" when it has already merged is a failure of the workflow, not a misunderstanding. While a PR is open, further tasks of **the same** sub-phase go on that branch as more commits; only a **different** sub-phase waits for the merge. See "Mandatory delivery workflow", steps 10-11 and the detail below them.
- **One branch and one PR per sub-phase; one commit per task.** A sub-phase is the unit of review: it gets its own branch and a single pull request. Inside that branch, every backlog task it covers is its own commit, in backlog order, with its tests and docs. Never split a sub-phase into several PRs, and never collapse several tasks into one commit: the commit history is the reviewable record of which task delivered what. A commit that covers task N must leave the tree compiling and its own tests green.
- **`main` is protected**: every change lands through a pull request with resolved conversations and **all twelve CI checks green** (`warm caches`, `rules`, `format`, `detekt`, `lint`, `test (jvm)`, `test (core-android)`, `test (data)`, `test (features)`, `test (app)`, `coverage`, `build`). **`test (app)` also compiles the `androidTest` sources of `:app` and `:core:database`**: instrumentation never runs in CI (no device), so a compile step is the only thing that notices a test which stops building — and the SQLCipher encryption proof is one of those files. It is folded into that job rather than added as a new one because only the twelve names above are required status checks, and a new job could fail without blocking a merge, enforced for admins too; `strict` is on, so the checks must be green on the merge commit. No direct push, force-push or branch deletion. Merge commit is the only enabled merge method. No approval count is required (the only account with write access authors the PRs and GitHub forbids self-approval), so the human review is recorded in the session rather than as a GitHub gate. **Never raise `required_approving_review_count` and never enable `require_last_push_approval`**: both are unsatisfiable when one account authors every PR (INC-003). **Auto-merge stays disabled at repository level**; merging is an explicit act after the owner approves, never a reaction to a green check. **An agent never approves, dismisses or re-requests a review**: only the owner reviews, and only the owner merges. **A PR with no CI run on its own head SHA is not reviewable**: `tools/pr-gate.py` fails it. Never merge a PR without the user's approval, and never merge a chain of PRs into one to save reviews; that skips CI for every task (see `docs/INCIDENTS.md`).

## Out of scope for v1 (do not build)

Writing to Health Connect; exercise routes; medical records, nutrition, hydration and other unlisted types; cloud sync; widgets; Wear OS; AI analysis and product questions (post-MVP). The per-type lists and detail screens are **not** out of scope: phase 11 delivers them, before the Play release.
