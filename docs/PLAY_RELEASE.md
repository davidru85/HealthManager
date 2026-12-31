# Google Play release checklist

**Ordering:** this release is phase 20 and follows phase 11 (the list and detail screens) since 2026-12-19, so the build submitted to contacts carries them. Phase 17 is the quiet-refresh work. See `BACKLOG.md` and SC-75/SC-77/SC-82/SC-83 in `docs/tasks/README.md`.

Distribution plan (ADR-001): portfolio plus contacts via Play testing tracks; production later, not a priority. The developer account is personal and predates November 2023, so the "12 testers for 14 days" rule does not apply. A closed test already requires the Health apps declaration.

## Before the first closed test

- [~] Health apps declaration in Play Console, consistent with the manifest permissions.
  **Drafted and verified locally; console submission is yours.** `tools/check-health-permissions.rb`
  parses the merged release manifest and compares it to the ten-row table below.

  ```text
  $ ./gradlew :app:processReleaseManifest && ruby tools/check-health-permissions.rb
  health permissions: 10
  table differences: none
  ```

  The script exits **2** when the merged manifest is missing — proven by moving the file aside — because
  an absent manifest is not an empty permission set, and treating it as one would let a broken build
  look like a clean declaration.

### Health apps declaration: the ten permissions

Observed in `app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml`
on 2026-12-19.

The `READ_RESTING_HEART_RATE` row used to say the value is added to the heart-rate card while the build stored
nothing (FIX-009). P5-14 is now implemented (ADR-027): the reading is stored, the day's value is the mean of its
readings, and the heart-rate card and list show it. The row describes what the build does.

| Permission | Capability | Purpose (≤500 chars, measured) |
| --- | --- | --- |
| `READ_STEPS` | steps | daily step total on the Dashboard; on-device only (110) |
| `READ_EXERCISE` | exercise | today's sessions and the latest one; on-device only (115) |
| `READ_SLEEP` | sleep | last night's sleep and stages; on-device only (101) |
| `READ_WEIGHT` | weight | latest weight and trend; on-device only (108) |
| `READ_HEART_RATE` | heart rate | today's average, min and max; on-device only (112) |
| `READ_RESTING_HEART_RATE` | resting HR (optional) | day's mean resting value on the heart-rate card; on-device only (125) |
| `READ_TOTAL_CALORIES_BURNED` | total calories | today's energy total and local aggregates (104) |
| `READ_ACTIVE_CALORIES_BURNED` | active calories (optional) | secondary line beside the total (124) |
| `READ_HEALTH_DATA_IN_BACKGROUND` | background reads (optional) | periodic local refresh (140) |
| `READ_HEALTH_DATA_HISTORY` | history reads (optional) | import older than 30 days, up to one year (124) |

### Non-health permissions, accounted for separately

The spec expects `POST_NOTIFICATIONS` to be the only non-health entry. The merged manifest has five:

| Permission | Source | Why it is there |
| --- | --- | --- |
| `POST_NOTIFICATIONS` | our manifest | optional 25-day reminder (P6-05) |
| `FOREGROUND_SERVICE` | `androidx.work:work-runtime:2.12.0` | WorkManager's foreground execution |
| `WAKE_LOCK` | `androidx.work:work-runtime:2.12.0` | WorkManager keeps the device awake during a job |
| `RECEIVE_BOOT_COMPLETED` | `androidx.work:work-runtime:2.12.0` | WorkManager reschedules after reboot |
| `ACCESS_NETWORK_STATE` | `androidx.work:work-runtime:2.12.0` | WorkManager's own constraint checks |

**Superseded from P19-09 on:** `:core:ai` declares `INTERNET` and the ML Kit library adds `com.google.android.apps.aicore.service.BIND_SERVICE`; the answers below describe the earlier artifact and are redone in P19-18. At the time, `INTERNET` was **absent** (`grep -c` returned 0), and there is no network client in the source: no
`HttpURLConnection`, OkHttp, Retrofit or `URL(`, verified by search across `app`, `core` and `feature`.
`ACCESS_NETWORK_STATE` is a read-only connectivity query, not a socket, and it arrives from the
WorkManager dependency rather than from this app's manifest.

**Settled 2026-12-22 (option B).** The published policy states the permission rather than the app
dropping it, and Play's own guidance settles what the form does with it: "Collect" means transmitting data
off the device, and a permission that collects nothing is not declared. So the policy names
`ACCESS_NETWORK_STATE` and the Data safety form answers `No` to collection; the two tell the same story
from different sides.

- [x] Data safety answers submitted (P20-06) **2026-12-23**, recorded by the owner as submitted; Google review pending. The answers and their evidence are in "Data safety: question, answer, evidence" below. The console's own status text has not been read back by the agent, so this records the submission, not an approval.
  The full table is in "Data safety: question, answer, evidence" below.

  **The collection answer is `No`, and Play's own guidance settles why.** The definition (Play Console
  Help, *Provide information for Google Play's Data safety section*, "Data collection") is: *"'Collect'
  means transmitting data from your app off a user's device"*, and the "Not in scope" list adds that
  *"user data accessed by your app that is only processed locally on the user's device and not sent off
  device does not need to be disclosed"*. Health records never leave the device, so there is nothing to
  declare. The same page answers the `ACCESS_NETWORK_STATE` doubt directly: *"You do not need to declare
  collection or sharing unless data is actually collected and/or shared"* (FAQ, "Do I need to declare
  data if my app includes a permission but does not actually collect or share the data?"). The
  permission is declared in the policy anyway, because a reviewer comparing the two would notice a
  permission the policy never mentioned; declaring it in the form would be the inaccurate direction.
- [x] Justification text for each sensitive permission, including total/active calories, `READ_HEALTH_DATA_IN_BACKGROUND` and `READ_HEALTH_DATA_IN_HISTORY`.
  Written and measured in the ten-row table above (101–140 chars each, limit 500). No longer pending.

### Data safety: question, answer, evidence

Answer table for the console form as documented in *Provide information for Google Play's Data safety
section* (`support.google.com/googleplay/android-developer/answer/10787469`, read 2026-12-22). The console
is the authority for the question set; if a question appears that is not listed here, stop and report it
rather than extrapolating. Every answer below is a fact about this build, verified by the command named.

| # | Section | Question | Answer | Evidence |
| --- | --- | --- | --- | --- |
| 1 | Data collection and security | Does your app collect or share any of the required user data types? | **No** | Play defines "collect" as transmitting data off the device; nothing does. `grep -c INTERNET` on the merged release manifest returns `0`; no `HttpURLConnection`, OkHttp, Retrofit, `java.net.URL`, `Socket` or `WebView` in `app`, `core` or `feature` (0 hits) |
| 2 | Data collection and security | Is all user data collected by your app encrypted in transit? | **Not applicable** — the console only asks this after a `Yes` to #1 | Same evidence as #1; there is no transport to encrypt |
| 3 | Data collection and security | Do you provide a way for users to request that their data is deleted? | **Not applicable** — asked only after a `Yes` to #1. If the console still shows the badge prompt, it can be claimed on the strength of in-app deletion | Settings → *Delete all local data* runs `DataWiper`: `clearAllTables()` under the coordinator's lock, settings reset to defaults, and the three WorkManager families cancelled (P9-03). It deliberately does **not** delete the database file or rotate its key, so access survives a wipe; that is storage, not data. Revoking a permission offers keep-or-delete; uninstalling removes everything |
| 4 | Data types | Select every type collected or shared | **None** | Follows from #1 |
| 5 | Data usage and handling | Per-type purpose, ephemeral processing, required-vs-optional | **None to answer** | Follows from #4 |
| 6 | Store listing preview | Review what users will see | **"No data collected or shared"** | Expected text for a `No`; if the preview shows anything else, the answers above were mis-set |
| 7 | Security practices | Independent security review (MASA) | **No** | No review has been commissioned; this optional badge is paid and out of scope for v1 |
| 8 | Security practices | Committed to the Play Families policy | **No** | The app is not directed at children under 16; the policy says so in section 9 |

**What the form must not say.** The app is not "no data collected" because it is empty: it reads six
health types and keeps them in an encrypted local database. It answers `No` on collection because
collection means transmission, and the Data safety section describes transmission, not local storage.
The distinction is on the same help page ("Not in scope for data collection → On-device
access/processing"), and the privacy policy carries it in prose so the store listing and the policy do not
contradict each other. Note what the wipe does and does not do: it empties every table and resets settings,
but keeps the database file and its key, because "delete my data" is not "lose access to Health Connect".

**The `ACCESS_NETWORK_STATE` question, closed.** The permission arrives from
`androidx.work:work-runtime:2.12.0`, not from this app's manifest, and it only reports whether a
connection exists. The owner chose to **describe it in the policy** rather than strip it (option B in
`docs/user_actions.md`), because removing it needs device verification of WorkManager's constraint
behaviour and buys nothing: Play's own FAQ says a permission without collection is not declared in the
form. The published policy now names it, so the policy and the form tell the same story from different
sides — the policy lists the permission, the form lists no collected data.

| Document | Says about the network permission |
| --- | --- |
| Published policy, "In short" | "It asks Android for one network-related permission, which only reports whether a connection exists (see section 3)" |
| Published policy, section 3 | Names `ACCESS_NETWORK_STATE`, states it comes from WorkManager, states no data is sent or received |
| `docs/PRIVACY_POLICY.md` | Identical to the published page (verified line by line against the live HTML) |
| This form | No collected data type; the permission is not a collection question |

**Verified 2026-12-22 against the live page:**

```text
$ curl -sL -o /tmp/p.html -w '%{http_code}\n' https://davidru85.github.io/privacy/healthmanager/
200
$ grep -c 'encrypts that database with SQLCipher'    /tmp/p.html   → 1
$ grep -c 'ACCESS_NETWORK_STATE'                     /tmp/p.html   → 1
$ grep -c 'does not currently add its own encryption' /tmp/p.html  → 0
$ grep -c 'no internet permission'                   /tmp/p.html   → 2   (In short + section 3)
$ grep -c 'noindex, nofollow'                        /tmp/p.html   → 1
$ grep -c 'style.css\|script.js'                     /tmp/p.html   → 0
$ grep -o 'Last updated: [^<]*'                      /tmp/p.html   → Last updated: 22 December 2026
```

**No third-party SDK that could collect anything.** The release runtime classpath contains only AndroidX
(`activity`, `compose`, `core`, `datastore`, `hilt`, `lifecycle`, `navigation`, `room3`, `work`),
`com.google.dagger:hilt-android`, `org.jetbrains.kotlin:kotlin-stdlib` and the SQLCipher driver. No
Firebase, no Crashlytics, no analytics, no ads, no `play-services-*`. That matters because Play's
definition of collection covers data transmitted by *libraries and SDKs* as well as your own code.

**Release inputs the form depends on, all confirmed:**

| Input | Value | Check |
| --- | --- | --- |
| Policy URL | `https://davidru85.github.io/privacy/healthmanager/` | `PrivacyPolicyLinkImpl`, single source in `:app`; `PrivacyPolicyLinkTest` green |
| Public reachability | HTTP 200, anonymous `curl -L`, 2026-12-22 | The command block above |
| Contact in policy | `david@ruizurraca.com` | Section 11 of the live page |
| Health permissions | 10, matching the table above | `ruby tools/check-health-permissions.rb` → `health permissions: 10; table differences: none` |
| `INTERNET` | absent | `grep -c` → `0` on the merged release manifest |

**Still the owner's, and nothing here substitutes for it:** open Play Console → App content → Data
safety, answer per the table, read the store-listing preview, submit. Then record the console's own status
text and submission date in this section; an empty console status means the item is `[~]`, never `[x]`.

### Closed testing artifact (P20-03): local checklist

Prepared 2026-12-28. Every row is either observed locally or waiting for you; no row is ticked from a
console state the agent has not read.

| Check | Command / source | Result (2026-12-28) |
| --- | --- | --- |
| Signing values resolve and a keystore exists | `./gradlew :app:bundleRelease -Phm.release=true -Phm.migrations=true` | **Blocked.** `Release signing is not configured. Missing keys: RELEASE_KEYSTORE_PATH, RELEASE_KEYSTORE_PASSWORD, RELEASE_KEY_ALIAS, RELEASE_KEY_PASSWORD.` All four slots in `local.properties` are blank and no `healthmanager-upload.jks` exists. |
| `versionCode` `3`, `versionName` `1.0.0`, `applicationId` `com.ruizurraca.healthmanager` | `app/build.gradle.kts:20-22` and the artifact inspection below | The packaged debug artifact carries `3`, `1.0.0`, `com.ruizurraca.healthmanager.debug`, pinned by `PackagedVersionCodeTest` and by the inspector. The release values are the same minus the `.debug` suffix. `3` is the first code above v1's last build (`2`); ADR-035. |
| Release gate on the artifact path | `./gradlew clean check :app:bundleRelease -Phm.release=true -Phm.migrations=true` | **Not runnable** until the keystore exists: `bundleRelease` stops in `doFirst` before any artifact is produced. |
| Artifact inspection script | `ruby tools/inspect-release-aab.rb` | Written and proven on a real artifact; see below. It has **not** inspected a signed release AAB, because none can be built. |
| AAB SHA-256 and filename recorded | `sha256sum app/build/outputs/bundle/release/app-release.aab` | Waiting for the signed build. |
| Backup exclusions in both sections read from the AAB | `tools/inspect-release-aab.rb` reads `android:dataExtractionRules` from the artifact's manifest | Attribute observed (`@ref/0x7f110000` in the debug artifact). The three exclusions inside the rules file still need `bundletool`/`aapt2` extraction over the signed AAB; `bundletool` is **not installed** here and `apkanalyzer` cannot read a compiled XML resource out of an AAB. |
| Baseline profile packaged | `find app/src/main/baselineProfiles -name '*.prof'` and the AAB inspection | Waiting for the signed build; the file is committed by P10-01. |
| Schema baseline is `1.json`, nothing later | `ls core/database/schemas/…` | Observed: only `1.json`. **Not frozen**: SC-18 freezes the schema on the actual upload date, and nothing has been uploaded. |
| English release notes | this document, below | Drafted from delivered behaviour, no medical or AI claims. |
| Upload, tester contacts, track status | Play Console | **Your action.** Not performed and not inferred. |

### The artifact inspection script

`tools/inspect-release-aab.rb` reads the artifact's own manifest through `apkanalyzer` (positional
arguments, XML output; the interface was verified against cmdline-tools 37.0.0, and `apkanalyzer` is not
on `PATH` here, so the script looks in the SDK first and honours `APKANALYZER`). It fails on a missing
artifact, a wrong `applicationId`, `versionCode` or `versionName`, a missing `INTERNET` (from P19-09), any `health.WRITE_*`,
a health-permission count other than ten, a set difference in either direction, `allowBackup` not
`"true"`, a `fullBackupContent`, or a missing `dataExtractionRules`.

Observed on the debug APK, which is the only artifact that can be built without a keystore (so the
release-only differences to confirm later are the `.debug` applicationId suffix and nothing else the
script checks):

```text
$ ruby tools/inspect-release-aab.rb --artifact app/build/outputs/apk/debug/app-debug.apk
artifact: app/build/outputs/apk/debug/app-debug.apk
sha256: adf9070d97d3813c2f9d42f3340b02b27f1feb91e3451a2137d01215aa0e049a
bytes: 57177807
applicationId: com.ruizurraca.healthmanager.debug
versionCode: 3
versionName: 1.0.0
INTERNET absent
write health permissions: none
health permissions: 10
health permission differences: none
allowBackup: true
dataExtractionRules: @ref/0x7f110000
artifact inspection: PASS
```

```text
$ ruby tools/inspect-release-aab.rb
missing app/build/outputs/bundle/release/app-release.aab: run ./gradlew :app:bundleRelease -Phm.release=true -Phm.migrations=true
exit=1
```

`--self-test` checks the comparison logic itself on a synthetic manifest (`self-test: PASS`).

### English release notes (draft, for the closed track)

> HealthManager reads your steps, exercise, sleep, weight, heart rate and calories from Health Connect
> and keeps them on this device. The Dashboard shows today with the time it was last refreshed, each
> list shows the last 30 days without importing anything when you open it, and "Load more" extends one
> list to 90 days and then a year when you allow history access. Background sync refreshes today first.
> There is no account, no cloud and no network access. Data is stored in an encrypted local database
> and can be deleted entirely from Settings.

---

## Before any LLM feature ships (post-MVP)

- [ ] Explicit in-app consent if any provider processes data off-device.
- [ ] Data safety section updated.
- [ ] Health Connect policy on sharing data with third parties reviewed.
