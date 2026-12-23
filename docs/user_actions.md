# What you have to do yourself

Everything else in this repository is done by the coding agent. This page lists what is not: decisions only
you can take, commands that touch your own phone, and actions inside Google Play that no tool of ours is
allowed to perform.

It is written for a reader who does not work on the code day to day. Each item says **what** to do, **why it
cannot be automated**, **exactly which commands to run**, **what a good answer looks like**, and **what it
unblocks**. Items are ordered by when they block the project: the first ones are stopping real work right now.

> **How to read the command blocks.** Lines starting with `$` are commands to type in a terminal on this
> Mac, in the project folder (`~/Projects/HealthManager`). Text in `<angle brackets>` is something you
> replace, for example `<serial>` becomes the identifier of your phone. Nothing here prints health data,
> passwords or signing keys; if a step seems to want that, it is wrong and you should stop and say so.

---

## Quick reference

| # | Item | Type | Blocks | Effort |
| --- | --- | --- | --- | --- |
| 1 | ~~P9-06 — approve the SQLCipher library~~ **done 2026-12-22** | Decision + device check | Delivered: P9-06, P10-03, P10-07 closed | — |
| 2 | ~~P12-06 — settle `ACCESS_NETWORK_STATE`~~ **decided 2026-12-22: option B** | Decision | Now: submit the form (row 10) | — |
| 3 | P10-01 — approve the `:baselineprofile` module and signing | Decision + secrets | P10-01, P10-05 | 20 min |
| 4 | P4-07, P7-07, P10-05, P10-02 — device runs | Device | Phase 4/7/10 closure | hours |
| 5 | P10-08 — TalkBack accessibility pass | Device | P10-04, P10-08 | 1 h |
| 6 | P4-08 — the three open device experiments | Device | V-01, V-03, V-04a | 1–2 days (waiting) |
| 7 | P12 — Play Console submissions | External | Release | hours |
| 8 | POT-004 — confirm the `versionCode` on your phone | Device check | Nothing (see note) | 2 min |
| 9 | ~~Publish the corrected privacy policy~~ **done 2026-12-22, verified live** | External edit | Unblocks P12-05, P12-06 | — |
| 10 | P12-06 — submit the Data safety form | Play Console | P12-05, P12-03, P12-04 | 15 min |

---

## 1. P9-06 — SQLCipher: approved and delivered (2026-12-22)

Kept for the record, because it was the largest blocker in this list and it is now closed.

**You approved the library.** The artifact is `net.zetetic:sqlcipher-android` **4.22.0**, checked with
`javap` against the real AAR (V-07): `net.zetetic.database.sqlcipher.driver.SQLCipherDriver` implements
`androidx.sqlite.SQLiteDriver`, which is what Room 3 plugs into, and it takes the key as **raw bytes**.

**It is running.** The database is encrypted with a random 32-byte key that the Android Keystore holds and
that does not require the device to be unlocked. Two behaviours had to be measured rather than assumed, and
they shaped the code: SQLCipher does not load its own native library (it needs an explicit
`System.loadLibrary("sqlcipher")`), and Room opens the file on the **first query**, not when the builder runs.

**The evidence, on `Pixel_9_Pro` (Android 17 / API 37).** After one write, the first sixteen bytes of the
database were `9483d18d…` — no `SQLite format 3` header. The test marker appeared in neither the database nor
its `-wal`/`-shm` siblings, and a plaintext control with the same marker **did** contain it, so the encrypted
check cannot pass by accident. A wrong key fails and leaves the file byte-identical. Eight instrumentation
tests green.

**What it unblocked, now closed:** P9-06, P10-03, P10-07. **What is left for you here:** nothing on this item.

---

## 2. P12-06 — `ACCESS_NETWORK_STATE`: decided (option B), and the form to submit

**Status: closed 2026-12-22. You chose option B, the policy was published, and it is verified live.**

The long version, for the record: the app has no `INTERNET` permission and cannot open a connection, but
WorkManager (which runs the background sync) declares `ACCESS_NETWORK_STATE`, a read-only "is there a
network right now?" query. Play's Data safety questionnaire asks about network permissions, so a policy
silent about it would leave a reviewer with a permission they cannot account for.

| Option | Outcome |
| --- | --- |
| A — strip it with `tools:node="remove"` | Rejected: needs device verification of WorkManager's constraint behaviour and buys nothing |
| **B — describe it in the policy** | **Chosen.** The published page now names the permission in section 3 and in "In short", states it comes from WorkManager, and states no data is sent or received |

Two things this settled that were open before:

1. **The policy is now accurate about encryption too.** It said the app adds none; it encrypts the database
   with SQLCipher since P9-06. Both fixes went live on 22 December 2026 and were verified with `curl`.
2. **Play's own guidance answers the form question.** "Collect" means *transmitting data off the device*,
   and the FAQ states that a permission without actual collection is **not** declared. So the Data safety
   answer is **No**, and the permission belongs in the policy rather than in the form. The citation and the
   full reasoning are in `docs/PLAY_RELEASE.md`.

**What you do now:** the submission moved to row 10 below, because the decision it depended on is resolved.

---

## 3. P10-01 — Approve a new module and provide the release signing values

**What this is.** The app must start quickly with cached data: the target is the first useful screen in under
half a second on a Pixel 9 Pro. Android gets that by shipping a "Baseline Profile", a file that tells the
system which code to pre-compile. Producing one requires a new build module (`:baselineprofile`) that runs
benchmarks on a real device, and those benchmarks must run on a build signed with your release key.

**Why you.** Four things are yours, and the project's rules require all four before the task may start:

1. **Approve the new module.** `:baselineprofile` is a new Gradle module of a kind the project does not have
   yet, and the module boundaries are yours to change. It depends only on `:app` and never ships in the APK.
2. **Approve using your local signing values** for local release and benchmark builds, or decide to run those
   builds yourself. Either is fine; the agent will not sign anything with a debug key.
3. **Supply four values**, through `local.properties` on this Mac or as environment variables — never in chat,
   never in a document, never in git:

   | Variable | What it is |
   | --- | --- |
   | `RELEASE_KEYSTORE_PATH` | Full path to your `.jks` keystore file |
   | `RELEASE_KEYSTORE_PASSWORD` | The keystore password |
   | `RELEASE_KEY_ALIAS` | The key's alias inside the keystore |
   | `RELEASE_KEY_PASSWORD` | That key's password |

   `local.properties` is already ignored by git. The build fails with a message naming only the missing
   variable, never its value.
4. **Authorise the phone** for the benchmark install and run.

**What to do.** Reply with four answers: approve the module (yes/no), approve local signing (yes/no), confirm
the four values are in `local.properties` (yes/no — do not paste them), and confirm the phone to use. Then the
agent builds and runs `./gradlew :baselineprofile:connectedBenchmarkAndroidTest` and reports the measured
startup time against the 500 ms target.

**What it unblocks.** P10-01. P10-05 also lists P10-01 among its dependencies, so this item comes before the
upgrade test in item 4; P10-05 additionally needs P9-06 from item 1.

---

## 4. Device runs — P4-07, P7-07, P10-05 and P10-02

**What this is.** Four items need a phone in your hand, not a simulator on the Mac, because they are about what
the system does to the app and what the app looks like on a real screen.

**Why you.** The project's rules forbid installing anything on a physical device the task did not name, and
every one of these needs you to grant permissions, revoke them, change settings, or watch the app.

**What to do, item by item.**

- **P4-07 — real permission grant.** On your Pixel, install the debug build the agent points you to, then
  grant the Health Connect read permissions through the app's onboarding. Expected: every card fills, and the
  Settings screen shows each type as granted. This is the "does it behave like the emulator" check.
- **P7-07 — manual UI pass on Android 14 or later.** Walk the app once: onboarding, dashboard, every list,
  every detail screen, refresh, settings. Expected: no crash, no empty screen where a value should be, and the
  system permission dialog appears where the app asks for access.
- **P10-05 — upgrade over the old app.** This is the one that decides whether v2 can replace v1 as an update.
  You supply the exact v1 APK and the exact v2 APK the agent builds; the agent checks both signatures and
  `versionCode`s with `apkanalyzer`/`apksigner` (without printing key material) and installs v1 first, then v2
  over it. **Read the note in item 8 first**: if your phone or the v1 APK carries `versionCode = 2`, the v2
  build needs a higher code, or v1 must be uninstalled, which loses the v1 data.
- **P10-02 — the manual matrix.** Watch plus phone sources, travelling across time zones, a daylight-saving
  change, airplane mode, permission revoked mid-sync, and the upgrade above. Each row is a short observation,
  not a test suite.

**What it unblocks.** Phase 4, phase 7 and phase 10 can close, and the release checklist stops carrying
"upgrade over old app: untested".

---

## 5. P10-08 — Accessibility pass with TalkBack

**What this is.** The automated tests prove that every button has a label and that text survives large font
sizes. They cannot hear TalkBack read the screen, cannot see a label cut in half, and cannot know whether the
swipe order makes sense.

**Why you.** TalkBack is a screen reader on your phone; it has to be switched on and listened to.

**What to do.** On the Pixel, enable TalkBack, then swipe through: the dashboard top bar, the freshness line,
any banner, the cards in order, then Settings (sync frequency, history range, units), the source reordering
list, the wipe and unlink dialogs, and the privacy link. Repeat at font scale 1.3 and 2.0, at the largest
display size, in light and dark, and with animations turned off. Record what each screen announced; the agent
turns the observations into fixes.

**What it unblocks.** P10-04 and P10-08.

---

## 6. P4-08 — The three open device experiments

**What this is.** The verification log has questions that only real Health Connect behaviour can answer. V-07
closed on 2026-12-22 with the SQLCipher integration (item 1). These remain:

| ID | The question | What you do |
| --- | --- | --- |
| V-01 | When Health Connect auto-deletes an old record, does the app see it as a deletion? | Set the shortest auto-delete period, wait for Health Connect's own schedule (up to a day), then re-run the changes query. |
| V-03 | Is the 30-day readable window counted from when v1 first got permission, or from now? | Install the v1 app on the device with Health Connect permissions, then compare the earliest readable record with the 30- and 60-day reads. |
| V-04a | What exception does a background read throw when the permission is denied? | Only a physical phone with the background permission explicitly denied can produce it; the emulator grants it implicitly. |

**Why you.** Each is a device observation with permission changes and, in V-01, a day of waiting.

**What it unblocks.** V-01 and V-03 close P4-08; V-04a closes the last gap in the sync error mapping, which is
currently written from documentation rather than observation.

---

## 7. Play Console — submissions that no tool of ours may perform

**What this is.** Phase 12 publishes the app to a closed testing track and fills in the two Google forms that
every health app must submit: the **Health apps declaration** and **Data safety**. The documents are already
drafted and verified against the actual build; only the console steps remain.

**Why you.** The agent is forbidden from logging into your Google account, uploading, submitting, adding
testers or changing a track's status. It prepares the text and the commands; you press the buttons.

**What to do, in order.**

*(Item 2, `ACCESS_NETWORK_STATE`, is already resolved: you chose option B, the policy is published and
verified. Nothing blocks the sequence below any more.)*

1. **Health apps declaration (P12-05).** Paste the ten justifications from `docs/PLAY_RELEASE.md` into the
   console, submit, and tell the agent the date and the status text it shows.
2. **Data safety (P12-06).** Answer the questionnaire with the drafted answers; every answer must match the
   published policy. Submit, and record the date and status.
3. **Closed testing track (P12-03).** Create the track, upload the signed AAB, add your testers' email
   addresses, write the release notes, and submit for review. Your developer account predates November 2023,
   so the "12 testers for 14 days" rule does not apply.
4. **Final checklist (P12-04).** With the build live on the track, walk the release checklist end to end and
   report anything that differs.

**What a good result looks like.** The console shows each item as submitted or live, with a date. Google's
approval is not implied by a submission; only the console status is evidence.

**What it unblocks.** The closed test itself, and later the production release (X-04, which is post-MVP and not
a priority).

---

## 8. POT-004 — Confirm the `versionCode` on your phone

**What this is.** `versionCode` is the number Android uses to decide whether one build can replace another.
The project's policy (ADR-028, decided by you on 21 December 2026) is that **the number stays at 1 until a
build is actually deployed** through Google Play or Firebase App Distribution, and that the deployment changes
it. So there is nothing to raise today; this item is the check that confirms the policy is being applied.

**Why you.** Only your phone knows which build it is carrying, and the previous v1 build was `versionCode = 2`.

**What to do.**

```bash
adb devices                       # find your phone's serial
adb -s <serial> shell dumpsys package com.ruizurraca.healthmanager | grep versionCode
```

You are looking for one line, `versionCode=…`.

- If it prints **`versionCode=1`** or **nothing at all** (the app is not installed), everything is consistent:
  a v2 build with code 1 will install over it. Nothing to change.
- If it prints **`versionCode=2`**, your phone still holds the old local v1 build, and Android will refuse a
  code-1 v2 build over it. Nothing is broken and nothing must change in the code: either uninstall v1 first
  (which deletes its database and preferences, files v2 deletes on first launch anyway), or give the specific
  upgrade-test build a higher code. This is what P10-05 in item 4 has to account for.
- If it prints **`versionCode=3` or more**, stop and report the number: something was installed that the
  repository does not know about, and the deployment rule needs re-checking before the first upload.

The same check applies to the v1 APK file you supply for P10-05: `apkanalyzer manifest version-code <path>`.

**Note on the original wording of this item.** The earlier task file (POT-004) said to raise the code to 3 if
the phone showed 1 or 2. Your decision replaced that rule with the deployment policy, so the check now
**confirms** rather than triggers a change. The upgrade caveat above is the part that still matters.

---

## What is deliberately *not* on this list

- **Anything the agent can verify itself.** Builds, tests, lint, coverage, the merged manifest, the permission
  table, the privacy-policy URL's HTTP status: all run locally and are reported with their output.
- **The open product questions in `docs/HealthManager_summary_es.md`.** They are yours to answer when you want
  the features they gate (post-MVP AI analysis, weight trends, and so on); they block nothing today.
- **REC-010 to REC-012** from the audit. They are recommendations the agent may take up later without a
  decision from you.
- **Merging pull requests.** Every pull request waits for your review; the agent never approves or merges its
  own work, and never enables auto-merge.

---

## Where the detail lives

| Topic | Document |
| --- | --- |
| Full task specification per item | `docs/tasks/P<n>.md`, one file per phase |
| Why each decision was taken | `docs/adr/`, index in `docs/adr/README.md` |
| Open device questions and their results | `docs/VERIFICATION_LOG.md` |
| Release checklist and permission justifications | `docs/PLAY_RELEASE.md` |
| Replacing the old app, step by step | `docs/REPLACING_V1.md` |
| Status of every backlog item | `BACKLOG.md` |

---

## 10. P12-06 — Submit the Data safety form

**What this is.** Play Console → **App content** → **Data safety**. Eight visible questions, all answered
from the build in `docs/PLAY_RELEASE.md` ("Data safety: question, answer, evidence"). The submission is the
only thing left; the answers and their evidence are done.

**Why you.** The agent may not sign into the Play account, upload, submit or change a track. It prepares the
text; you press the buttons.

**Answer by this table.**

| Section | Question | Answer |
| --- | --- | --- |
| Data collection and security | Does your app collect or share any of the required user data types? | **No** |
| Data collection and security | Encrypted in transit? | Not asked after a `No` |
| Data collection and security | Deletion request mechanism? | Not asked after a `No` (the app has an in-app wipe regardless) |
| Data types | Which types are collected/shared? | **None** |
| Data usage and handling | Per-type purposes | **Nothing to answer** |
| Store listing preview | What users will see | **"No data collected or shared"** |
| Security practices | Independent security review | **No** |
| Security practices | Committed to the Families policy | **No** |

**Why `No` is the accurate answer, not a convenient one.** Play defines "collect" as *transmitting data
from your app off a user's device*, and its FAQ says a permission that does not collect anything is not
declared. HealthManager reads six health types and keeps them in an encrypted database **on the device**;
`INTERNET` is absent from the merged release manifest and there is no network client in the source. The
policy lists `ACCESS_NETWORK_STATE` because it is declared, not because it collects anything.

**Check before you submit.** The store-listing preview must read "No data collected or shared". If it shows
anything else — encryption in transit, data types, deletion — a `Yes` slipped in somewhere; go back rather
than submitting over it.

**Then record it.** Paste the console's status text and the submission date into `docs/PLAY_RELEASE.md`
(the "Data safety: question, answer, evidence" section) or tell the agent, which does it. Until that
sentence exists, P12-06 stays `[~]`: a green local check is not a submission.

**What it unblocks.** P12-05 (Health apps declaration), then P12-03 (closed testing track) and P12-04
(release checklist on the track).
