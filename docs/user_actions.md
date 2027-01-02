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
| 2 | ~~P21-06 — settle `ACCESS_NETWORK_STATE`~~ **decided 2026-12-22: option B** | Decision | Now: submit the form (row 10) | — |
| 3 | P10-01 — approve the `:baselineprofile` module and signing | Decision + secrets | P10-01, P10-05 | 20 min |
| 4 | P4-07, P7-07, P10-05, P10-02 — device runs | Device | Phase 4/7/10 closure | hours |
| 5 | P10-08 — TalkBack accessibility pass | Device | P10-04, P10-08 | 1 h |
| 6 | P4-08 — the three open device experiments | Device | V-01, V-03, V-04a | 1–2 days (waiting) |
| 7 | P21 — Play Console submissions | External | Release | hours |
| 8 | POT-004 — confirm the `versionCode` on your phone | Device check | Nothing (see note) | 2 min |
| 9 | ~~Publish the corrected privacy policy~~ **done 2026-12-22, verified live** | External edit | Unblocks P21-05, P21-06 | — |
| 10 | ~~P21-06 — submit the Data safety form~~ **submitted 2026-12-23** | Play Console | Now: P21-05 (row 7) | — |
| 17 | P19-18 — publish the new privacy policy and redo the two Play forms | External edit + Play Console | Distributing any build with AI analysis | 45 min |
| 18 | P19-19 — check the AI feature on your phone | Device | Closing phase 19 | 1 h |
| 19 | P20-05 — review brief and detailed reports | Provider + device | Closing phase 20 | 1–2 h |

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

## 2. P21-06 — `ACCESS_NETWORK_STATE`: decided (option B), and the form to submit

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
agent builds and runs `./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest` and reports the
measured startup time against the 500 ms target. (That task is the one the module actually has; the older
`connectedBenchmarkAndroidTest` in this file never existed, which QA-012 hid, because the module's sources
were in a source set `com.android.test` never compiles.) To regenerate the profile itself, run
`./gradlew :baselineprofile:collectNonMinifiedReleaseBaselineProfile`.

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
  over it. The v2 build ships `versionCode = 3`, already above the last v1 build (`2`, ADR-035), so no
  uninstall is needed; the check now confirms the in-place upgrade happens, and records which codes it ran.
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
any banner, the cards in order, then Settings (sync frequency, units), the source reordering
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

**What this is.** Phase 21 publishes the app to a closed testing track and fills in the two Google forms that
every health app must submit: the **Health apps declaration** and **Data safety**. The documents are already
drafted and verified against the actual build; only the console steps remain.

**Why you.** The agent is forbidden from logging into your Google account, uploading, submitting, adding
testers or changing a track's status. It prepares the text and the commands; you press the buttons.

**What to do, in order.**

*(Item 2, `ACCESS_NETWORK_STATE`, is already resolved: you chose option B, the policy is published and
verified. Nothing blocks the sequence below any more.)*

1. **Health apps declaration (P21-05).** Paste the ten justifications from `docs/PLAY_RELEASE.md` into the
   console, submit, and tell the agent the date and the status text it shows.
2. **Data safety (P21-06).** Answer the questionnaire with the drafted answers; every answer must match the
   published policy. Submit, and record the date and status.
3. **Closed testing track (P21-03).** Create the track, upload the signed AAB, add your testers' email
   addresses, write the release notes, and submit for review. Your developer account predates November 2023,
   so the "12 testers for 14 days" rule does not apply.
4. **Final checklist (P21-04).** With the build live on the track, walk the release checklist end to end and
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

- If it prints **`versionCode=1`** or **`versionCode=2`**, your phone carries the v1 app and everything is
  consistent: v2 ships `versionCode = 3` (ADR-035), so it installs over it in place, keeping the v1 data
  until v2's first launch deliberately clears it.
- If it prints **nothing at all** (the app is not installed), there is nothing to upgrade over and nothing to
  change.
- If it prints **`versionCode=3` or more**, stop and report the number: something was installed that the
  repository does not know about, and the deployment rule needs re-checking before the first upload.

The same check applies to the v1 APK file you supply for P10-05: `apkanalyzer manifest version-code <path>`.

**Note on the original wording of this item.** The earlier task file (POT-004) said to raise the code to 3 if
the phone showed 1 or 2. ADR-028 briefly replaced that with a policy; ADR-035 then made the value `3` again
after the v1 source history proved the last v1 build was `2`. The phone reading now **confirms** the upgrade
path rather than triggering a change, and the check still tells P10-05 which code it started from.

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

## 10. P21-06 — Data safety form: submitted (2026-12-23)

**Status: submitted by you on 23 December 2026. Google review is pending; nothing is pending on your side.**

What was sent, for the record: **No** to "does your app collect or share any of the required user data
types?", and therefore no data types, purposes or transit-encryption answers. That answer rests on Play's
own definition — "Collect" means transmitting data off the device — and on this build: `INTERNET` absent
from the merged release manifest, no network client anywhere in the source, and a release runtime classpath
with no analytics, crash or ads SDK. The eight-row table and its evidence stay in
`docs/PLAY_RELEASE.md` in case the review asks a follow-up.

**Two things still open from the same console area**, both yours and both small:

1. **The Health apps declaration (P21-05)**, the other form. The owner reported the Data safety form; this
   one has not been confirmed as submitted, so the backlog keeps it `[~]` instead of assuming.
2. **The console's review status**, when Google reports it. Tell the agent and it records the date and the
   status text verbatim; until then the record says "submitted", never "approved".

---

## 11. Phase 13 — warm visual language (added 2026-12-24)

1. ~~**Accept or reject ADR-029** (`docs/adr/029-warm-visual-language.md`).~~ **Done 2026-12-24:** the owner
   accepted ADR-029, and P13-01 marked it `Accepted` in the ADR, in `docs/adr/README.md`, in the decision log
   of `docs/HealthManager_definition.md` and here.
2. **Device check (P13-08).** The emulator pass is done and recorded in `docs/VERIFICATION_LOG.md`; what
   remains is the same look on your phone. Check every screen in light and dark at font scale 100 % and
   200 %, and say whether you accept the result. Note that the wallpaper colour drives buttons and
   progress bars (you chose to keep dynamic colour), and that only steps had data on the emulator, so the
   other five types' populated states are the first thing to look at.
3. **Delete the reference exports** `mockups/Stitch01.txt` and `mockups/Stitch02.txt` when you like; no
   document depends on them.

---

## 12. Phase 14 — fast first sync and full history on demand (added 2026-12-26)

1. **Accept or reject ADR-030** (`docs/adr/030-two-tier-history-sync.md`). To accept, write
   `I accept ADR-030` in the prompt of `docs/tasks/P14-prompt.md` when you start the agent. Check in
   particular: the calories list moves from 30 to 365 days, and while a year is loading "Sync now" waits
   for it.
2. **Device check (P14-10, V-15)** after the sub-phase merges: the six steps are in `docs/tasks/P14.md`.

---

## 13. Phase 15 — today first, history on demand (added 2026-12-28)

1. **Device check (P15-10, V-16)** after sub-phase 15.3 merges. The ten steps are in
   `docs/tasks/P15.md`; record the result in `docs/VERIFICATION_LOG.md`. Step 10 depends on Android's
   battery management, so note the real delay rather than assuming eight hours was enough.
2. Nothing else in phase 15 needs you: 15.1 and 15.2 are merged, and 15.3's code is only the lists'
   depth and footer.

---

## 14. Phase 21 — the closed-testing artifact (added 2026-12-28; phase renumbered 2026-12-30 and 2027-01-02)

1. **Create the upload keystore and fill the four slots.** The recipe is already commented in
   `local.properties` (`keytool -genkeypair -v -keystore ~/keystores/healthmanager-upload.jks -alias upload
   -keyalg RSA -keysize 4096 -validity 10000`), then set `RELEASE_KEYSTORE_PATH`,
   `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` and `RELEASE_KEY_PASSWORD`. Back the keystore up: losing
   it means a new signing identity, and Play will not accept an update signed with a different key.
2. **Build the signed artifact**:
   `./gradlew clean check :app:bundleRelease -Phm.release=true -Phm.migrations=true`, then
   `ruby tools/inspect-release-aab.rb`. Send me its output; the hash is what you must upload.
3. **Install `bundletool`** (`brew install bundletool`, or the jar from GitHub). It is the only way to read
   the three backup exclusions out of the AAB's compiled `data_extraction_rules.xml`, which the checklist
   requires and `apkanalyzer` cannot do.
4. **Upload that exact AAB** to the closed track, add your testers, resolve console warnings, and tell me
   the dates and the console's own status text. Nothing in `PLAY_RELEASE.md` marks an external action done
   until you report it.
5. **P21-04** then needs the same installed build on a device: the declaration status read back, the
   installed artifact's identity and permissions, the policy reachable from Settings, the P10 manual matrix
   and a migration from the distributed version. Schedule that after the track is live.

---

## 23. P20-05 — review brief and detailed AI reports

The prompt and report contract changed: the previous P19-30 provider results do not prove that the new short
summary is readable or that the expanded report remains useful. Phase 20 cannot close on parser success alone.

1. Run `python3 tools/evaluate-ai-prompts.py --self-test`. It must report the canned valid response as passing and
   the intentionally invalid responses as failing.
2. With the configured keys, run `python3 tools/evaluate-ai-prompts.py --language "Spanish (Spain)"` and
   `python3 tools/evaluate-ai-prompts.py --language "English (United States)"`. The fixtures contain invented data;
   do not paste personal health data into a prompt or report.
3. Read the brief and detailed outputs for all 13 screens and every provider that was actually run. Record pass or
   fail for each screen/provider in `docs/VERIFICATION_LOG.md`. Check that the summary is immediately useful,
   jargon is explained, advice is tied to a finding, numbers come from the payload and no diagnosis/cause is
   invented. Mark providers without a configured key as “not run”.
4. On an authorized supported phone, inspect the report screen in both themes and in English and Spanish. Confirm
   the initial collapsed state, expansion, collapse, export from the collapsed state, and legibility at 200% font
   scale. The phase task says which device and commands are authorized; do not install on an unnamed device.
5. Send the observed results, including any wording that should change. A failure becomes a P20 follow-up item;
   do not mark it passing because the JSON parsed.

---

## 15. Phase 16 — what you can see, on a device (added 2026-12-29)

1. **Install the current build** (`./gradlew :app:installDebug`, with `ANDROID_SERIAL` set if more than one
   device is attached) and check the five observations of P16-28. Record each result in
   `docs/VERIFICATION_LOG.md`:
   - the **age line** in the dashboard and in each of the six lists (open a list and read the line under
     the header; it must name that type's own age, not another type's);
   - the **sync indicator**: trigger a refresh and watch a list's header while it runs;
   - the **degraded line**: turn the background read permission off in Health Connect and open the
     dashboard; the notice must sit under the age line with a `Turn on` button, and stay visible beside an
     error banner and a stale banner;
   - a **sleep or exercise detail recorded in another time zone**, if you have one: the chart's hours must
     match the header's hours;
   - the **navigation delay at app start** (F-031, never measured): how long between tapping the icon and
     the first frame with saved data.
2. **Publish the corrected privacy policy.** `docs/PRIVACY_POLICY.md` gained a paragraph on the
   heart-rate summary rebuild (P16-11) after the live page was verified; the live page must match the file
   again before the Play handoff.
3. Nothing else in phase 16 needs you: the three sub-phases are merged, and the owner accepts ADR-033 and
   ADR-034 by that merge.

---

## 16. Phase 18 — the new motion and predictive back, on a device (added 2026-12-30)

Phase 18.3 ships the transitions and predictive back; their feel can only be judged on a device. Install
the debug build (`./gradlew :app:installDebug`) and, with the system gesture navigation on, check:

| Check | Pass when |
| --- | --- |
| Dashboard card → its list → back | the card grows into the screen and shrinks back, no flash, no jump |
| List row → its detail → back | the same, from the row |
| Settings and back | the screens slide a short distance and cross-fade, and the slide points the same way the text does in Spanish and in Arabic |
| Swipe back slowly from each screen | the screen follows the finger and cancelling restores it |
| "Remove animations" on | screens change at once, with no slide and no fade |
| Wallpaper colours | buttons follow the wallpaper; cards and accents stay warm |
| TalkBack | focus lands on the new screen's title after a transition, not on the screen it left |

### 16.1 Font scale, cold start and the keystore (added 2026-12-30)

| Check | Pass when |
| --- | --- |
| Font scale 200 % | the dashboard is one column and nothing is clipped; the steps legend wraps to two lines |
| Cold start | `startupCompilationPartial` median `timeToFullDisplayMs` < 500 ms on the signed `benchmark` variant with a warm cache |
| Serif figures | the zero reads as a zero in the hero, the cards and the chart axes |

**Two things the agent could not do, and why.**

1. **The baseline profile** cannot be regenerated until a keystore exists. `RELEASE_KEYSTORE_PATH` is
   empty in `local.properties`, so `:app:packageRelease` refuses to build and both the benchmark and the
   profile generator stop there. Put a real keystore path in `local.properties` (or export the four
   `RELEASE_*` values) and the command is
   `./gradlew :baselineprofile:collectNonMinifiedBenchmarkBaselineProfile -Phm.release=true`.
2. **The device checks above** need a person: a screenshot cannot show a card growing into a screen, a
   back gesture following a finger, or where TalkBack puts focus. The emulator run of 2026-12-30 covered
   the screens, both font scales, both themes and the three animator scales at 0; it is recorded in
   `docs/VERIFICATION_LOG.md`.

---

## 17. P19-18 — publish the new policy and redo the Play forms (added 2026-12-31)

**Do not give a build with AI analysis to anyone before finishing this.** The published page still says the app has
no internet permission, and the Data safety form says nothing is collected. Both are now false.

1. Read `docs/PRIVACY_POLICY.md` (updated on 2027-01-01 with the 30-day summaries, ADR-042) and publish it at `https://davidru85.github.io/privacy/healthmanager/`. It sets the
   AI reports at age 18 and over; tell me if you want something else.
2. Check that the Gemini key belongs to a Google Cloud project with **active billing**. Google's terms allow only
   paid services for users in the EEA, Switzerland and the UK.
3. In Play Console: resubmit **Data safety** with the answers in `docs/PLAY_RELEASE.md`, replace the permission
   purposes in the **Health apps declaration**, and set the target audience to 18 and over.
4. Remember that your Gemini and OpenAI keys are inside the build (ADR-038): anyone you give it to can extract and
   spend them. Set a spending limit, or wait for P19-20 before sharing.

Then tell me, with the console's status text. I check the published page and close P19-18.

Added 2027-01-01 with ADR-043: the policy text now also describes exporting a report, so publish the current
`docs/PRIVACY_POLICY.md`.

## 18. P19-19 — check the AI feature on your phone

Install the debug build and fill in the table in `docs/VERIFICATION_LOG.md` ("P19-19"). Write pass or fail and what
you saw, never a health value.

## 19. P19-30 — check the new reports

The Spanish run against the providers is recorded in `docs/VERIFICATION_LOG.md` (2027-01-01, 23 of 26). Open the
report screens on your phone, also with the phone in two languages, such as French then Spanish (the report must come
in the first), and tell me what to change. For English: `python3 tools/evaluate-ai-prompts.py --language
"English (United States)"` (26 requests with your keys, invented data only). The on-device call of P19-23 needs a
supported phone and is still open.

## 20. P19-32..P19-35 — the new assessment and the export

On your phone: open a report and read the first block (is it clear, is the advice useful?), check that the other
blocks read as one list, and export it as PDF and as Markdown to an app you use. Open both files. Then run
`python3 tools/evaluate-ai-prompts.py` again, or ask me to: the prompts changed, so the 23 of 26 no longer applies.

## 21. P19-36 — the language of on-device reports

On your phone, in Spanish: choose "Gemini Nano" and write a few reports. For each one note whether it came in
Spanish or said it could not be written in your language. If it is refused often, tell me: the next step is to add
Google's on-device translator (a new dependency and a download per language), which needs your approval.

## 22. P19-11 — try OpenRouter

Accept the new consent question (it now names OpenRouter), pick "OpenRouter" and write a few reports, in Spanish.
The model is paid (`deepseek/deepseek-v4.1-flash-1214`), so the account needs credit. No report has been written
with it: nothing is known about its quality or how long it takes.

## 24. P19-21 — decide what the AI providers' terms allow

I read the five conditions and wrote each answer with its source and date in `docs/PLAY_RELEASE.md`
("External conditions for production"). Two came out against the app as it stands, and the item stops here until
you decide; I cannot decide a provider's terms or a Play policy.

1. **Gemini is not for consumer apps on these terms.** They say the API is "for developers building with Google AI
   models for professional or business purposes, not for consumer use", and they only allow Paid Services when an
   API client is offered to users in the EEA, Switzerland or the UK. A reader pasting their own key into this app
   falls outside both, and enabling billing does not change the "not for consumer use" sentence. The terms also
   forbid using them as part of a service "likely to be accessed by individuals under the age of 18", which is
   about the app, not a checkbox. Options: drop Gemini, keep it only for a closed tester set you control, or ask
   Google in writing. That is P19-38.
2. **Play requires an in-app way to report offensive AI output**, without leaving the app. HealthManager has none,
   so it does not meet that policy today. I opened P19-37 for it; tell me whether to build it now or drop AI
   analysis.
3. **OpenAI's own guidance is against asking a reader to paste a key in**, so that provider is the third gap.
   OpenRouter, by contrast, documents BYOK as a supported feature with the key encrypted at rest. That is P19-39:
   drop OpenAI, send it through OpenRouter's BYOK, or ask OpenAI in writing.

The on-device model needs no key and no provider terms, so it is the one path that stays unaffected. Tell me your
three choices and I will turn each into an ADR and follow it through.
