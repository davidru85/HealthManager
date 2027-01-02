# Google Play release checklist

**Ordering:** this release is phase 21 and follows phase 20's AI report improvements, and phase 11's list and detail screens, so the build submitted to contacts carries the current reports and screens. Phase 17 is the quiet-refresh work. See `BACKLOG.md` and SC-75/SC-77/SC-82/SC-83/SC-88 in `docs/tasks/README.md`.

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

The full justification texts, updated for the AI report (P19-18), are in `tools/check-health-permissions.rb`; the
table summarises each one and gives its measured length.

Observed in `app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml`
on 2026-12-19.

The `READ_RESTING_HEART_RATE` row used to say the value is added to the heart-rate card while the build stored
nothing (FIX-009). P5-14 is now implemented (ADR-027): the reading is stored, the day's value is the mean of its
readings, and the heart-rate card and list show it. The row describes what the build does.

| Permission | Capability | Purpose (≤500 chars, measured) |
| --- | --- | --- |
| `READ_STEPS` | steps | daily step total on the Dashboard; stays on device unless you ask an AI report (167) |
| `READ_EXERCISE` | exercise | today's sessions and the latest one; stays on device unless you ask an AI report (172) |
| `READ_SLEEP` | sleep | last night's sleep and stages; stays on device unless you ask an AI report (158) |
| `READ_WEIGHT` | weight | latest weight and trend; stays on device unless you ask an AI report (165) |
| `READ_HEART_RATE` | heart rate | today's average, min and max; stays on device unless you ask an AI report (169) |
| `READ_RESTING_HEART_RATE` | resting HR (optional) | day's mean resting value on the heart-rate card; stays on device unless you ask an AI report (196) |
| `READ_TOTAL_CALORIES_BURNED` | total calories | today's energy total and local aggregates (197) |
| `READ_ACTIVE_CALORIES_BURNED` | active calories (optional) | secondary line beside the total (223) |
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

From P19-09 the merged manifest also has `INTERNET` (`:core:ai`, for the consented AI report) and
`com.google.android.apps.aicore.service.BIND_SERVICE` (ML Kit, for the on-device model).

- [ ] Health apps declaration: replace the ten purposes above in the console (**owner**, `docs/user_actions.md` item 17).
- [ ] Data safety answers resubmitted (**owner**). The answers submitted on 2026-12-23 (`No` collection) described a
  build without `INTERNET` and are wrong for this one. No build with AI analysis is uploaded before this.
- [x] Justification text for each sensitive permission, including total/active calories, `READ_HEALTH_DATA_IN_BACKGROUND` and `READ_HEALTH_DATA_IN_HISTORY`.
  Written and measured in the ten-row table above (limit 500).

- [ ] Before submitting, check how Data safety treats a report the user exports through the share sheet (ADR-043):
  Play's guidance exempts some user-initiated transfers from "sharing". Not verified.

### Data safety: answers for the build with AI analysis (P19-18)

From *Provide information for Google Play's Data safety section*
(`support.google.com/googleplay/android-developer/answer/10787469`) and the
[ML Kit disclosure](https://developers.google.com/ml-kit/android-data-disclosure), both read 2026-12-31. The
console is the authority for the question set; if a question appears that is not listed here, stop and report it.

| Question | Answer | Why |
| --- | --- | --- |
| Does your app collect or share any of the required user data types? | **Yes** | "Collect" is transmitting data off the device, SDKs included |
| Is all collected data encrypted in transit? | **Yes** | HTTPS to Gemini, OpenAI and OpenRouter; ML Kit states HTTPS |
| Can users request deletion of their data? | **No** | We hold no copy and cannot delete what a provider received |
| Independent security review | **No** | None commissioned |
| Families policy | **No** | Not directed at children |

| Data type | Collected | Shared | Ephemeral | Required | Purpose |
| --- | --- | --- | --- | --- | --- |
| Health and fitness: Health info | Yes | No | No | Optional | App functionality |
| Health and fitness: Fitness info | Yes | No | No | Optional | App functionality |
| App info and performance: Diagnostics | Yes | No | No | Required | Analytics |
| App info and performance: Other app performance data | Yes | No | No | Required | Analytics |
| Device or other IDs | Yes | No | No | Required | Analytics |

From P19-25 a request also carries summaries of the previous 30 days (ADR-042). They are the same data types, so no
answer above changes; the consent is asked again.

Judgement calls the owner should know before submitting:

- **Not "shared" (health and fitness):** Play does not count as sharing a transfer made on a user-initiated action
  after prominent disclosure and consent, which is the tap on a report after the consent dialog.
- **Not "shared" (ML Kit rows):** Google's disclosure says ML Kit does not transfer this data to third parties. The
  categories are our reading of that disclosure; it does not name Play's categories.
- **Not ephemeral:** providers keep requests (OpenAI up to 30 days of abuse logs).
- **Required (ML Kit rows):** the library offers no opt-out.

Before distributing, also: the key behind Gemini must belong to a project with active billing (Google's terms allow
only paid services for users in the EEA, Switzerland and the UK), and the target audience must be 18 and over (the
same terms forbid apps likely to be accessed by minors).

### External conditions for production (P19-21), read on 2027-01-02

Five conditions P19-21 requires answered with a source and a date. **Two are negative, and P19-21 stops on a
negative**: with a key the reader brings, the Gemini terms and the OpenAI guidance both point against this use, and
Play requires an in-app control this app does not have. The owner decides the consequence; nothing below is a
decision this repository can take alone.

| # | Condition | Answer | Source (read 2027-01-02) |
| --- | --- | --- | --- |
| 1 | May a user bring their own Gemini key, and under what billing? | **Negative as written.** "Use of Google AI Studio and Gemini API is for developers building with Google AI models for professional or business purposes, not for consumer use." The terms only permit Paid Services when API clients are made available "to users in the European Economic Area, Switzerland, or the United Kingdom". A per-reader key in a consumer app is outside both clauses, and enabling billing on the reader's project does not change the "not for consumer use" wording. | [Gemini API Additional Terms](https://aistudio.google.com/docs/terms), effective 2026-03-23, "Age Requirements" and "Use Restrictions" |
| 2 | Play's AI-generated content policy: is an in-app report control required? | **Required.** "Apps that generate content using AI must contain in-app user reporting or flagging features that allow users to report or flag offensive content to developers without needing to exit the app." **HealthManager has no such control.** The policy's limited-scope exclusions name bots hosting AI content, summarizing non-AI content, and productivity apps improving an existing feature; a health report written by a model is not among them, so the safe reading is that it applies. | [AI-Generated Content](https://support.google.com/googleplay/android-developer/answer/13985936) |
| 3 | Health apps declaration and Data safety with AI | **Answered for the current design.** The declaration lists the six read permissions only; the report sends summaries to the provider the reader chose, only after the consent dialog, and the Data safety answers in this document already carry the AI rows. No answer changes with a user-supplied key: the transfer still happens on a user-initiated action. | This document, "Data safety: answers for the build with AI analysis"; `tools/check-health-permissions.rb` |
| 4 | Minimum age 18 | **Required, and it constrains the app itself.** "You must be 18 years of age or older to use the APIs. You also will not use the Services as part of a … service … that is directed towards or is likely to be accessed by individuals under the age of 18." The clause is about the app, not about a checkbox a user ticks. | Gemini API Additional Terms, "Age Requirements" |
| 5 | OpenAI and OpenRouter terms for user-supplied keys | **OpenAI: negative.** Keys are intended for the keyholder, sharing a key is against the terms, and the Services Agreement forbids transferring keys; asking a reader to paste one into this app is the pattern its guidance warns against. **OpenRouter: positive.** BYOK is a documented, supported feature, the key is encrypted at rest, and the terms and the model provider's terms still apply. | [Best practices for API key safety](https://help.openai.com/en/articles/5112595-best-practices-for-api-key-safety), [Services Agreement](https://openai.com/policies/services-agreement/), [OpenRouter BYOK](https://openrouter.ai/docs/guides/overview/auth/byok), [OpenRouter Terms](https://openrouter.ai/terms) |

**Decided by the owner on 2027-01-02 (ADR-046):** keep the three providers as they are and do not build the
report control yet, because the owner is the only user and no build leaves his devices. The three gaps stay open
as P19-37, P19-38 and P19-39 and are **blockers for any distribution**, the closed testing track included. What
follows is the work each needs when that changes:

- **The in-app report control (2)** is the cheapest of the three to close: a control beside a
  report that records "this text is wrong or offensive" and an owner-visible place for those reports. It is not
  implemented, so the app does not meet the policy today.
- **Gemini (1, 4) does not fit a consumer app on these terms** whichever billing the reader enables. The options
  are dropping the provider, distributing only to a closed set of testers the owner controls, or obtaining written
  clarification from Google. Dropping it leaves OpenAI (see 5) and OpenRouter as the cloud paths, and the on-device
  model, which needs no key at all.
- **OpenAI with a reader's key (5) is against that provider's guidance**, so shipping it as-is would be the third
  gap. OpenRouter is the only cloud provider whose terms support BYOK outright.

The submission of 2026-12-23, and the evidence that it was right for that build, are in the git history of this
file (before P19-18). Its `ACCESS_NETWORK_STATE` reasoning still holds: a permission alone is not collection.

### Closed testing artifact (P21-03): local checklist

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
> There is no account. Data is stored in an encrypted local database and can be deleted entirely from
> Settings. An optional AI report can be written on the phone or, only if you allow it, by Google, OpenAI or OpenRouter.

---

## Before any LLM feature ships (post-MVP)

- [x] Explicit in-app consent if any provider processes data off-device (P19-14, ADR-040).
- [ ] Data safety section updated (answers above; the submission is the owner's).
- [ ] Health Connect policy on sharing data with third parties reviewed.
