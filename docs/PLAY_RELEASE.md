# Google Play release checklist

**Ordering:** this release is phase 12 and follows phase 11 (the list and detail screens) since 2026-12-19, so the build submitted to contacts carries them. See `BACKLOG.md` and SC-75/SC-77 in `docs/tasks/README.md`.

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

The `READ_RESTING_HEART_RATE` row used to say the value is added to the heart-rate card. It is not:
`HeartRateDayResolver` writes `restingBpm = null` and nothing stores a resting reading (BACKLOG P5-14), so the
declaration would have described a capability the build does not have. The row now says so, and the owner has to
settle P5-14 — implement it, or drop the permission — before submitting (FIX-009).

| Permission | Capability | Purpose (≤500 chars, measured) |
| --- | --- | --- |
| `READ_STEPS` | steps | daily step total on the Dashboard; on-device only (110) |
| `READ_EXERCISE` | exercise | today's sessions and the latest one; on-device only (115) |
| `READ_SLEEP` | sleep | last night's sleep and stages; on-device only (101) |
| `READ_WEIGHT` | weight | latest weight and trend; on-device only (108) |
| `READ_HEART_RATE` | heart rate | today's average, min and max; on-device only (112) |
| `READ_RESTING_HEART_RATE` | resting HR (optional) | not displayed yet (BACKLOG P5-14): resolve or remove the permission before submitting |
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

`INTERNET` is **absent** (`grep -c` returns 0), and there is no network client in the source: no
`HttpURLConnection`, OkHttp, Retrofit or `URL(`, verified by search across `app`, `core` and `feature`.
`ACCESS_NETWORK_STATE` is a read-only connectivity query, not a socket, and it arrives from the
WorkManager dependency rather than from this app's manifest.

**This must be stated in the declaration rather than glossed over.** Play's Data safety questionnaire
asks about network permissions; answering "no network permission" without the qualifier would be
inaccurate. Flagged for the owner's review, not decided here.

- [ ] Data safety answers submitted (P12-02). **Draft:** health records are read and stored on the
  device; no developer or third-party transmission; no `INTERNET` permission. Under that architecture
  the proposed answer to "does your app collect or share required user data types?" is **No** — which
  is a compliance interpretation for the owner to confirm, not one this document decides.
- [x] Justification text for each sensitive permission, including total/active calories, `READ_HEALTH_DATA_IN_BACKGROUND` and `READ_HEALTH_DATA_IN_HISTORY`.
  Written and measured in the ten-row table above (101–140 chars each, limit 500). No longer pending.

### Discrepancy to resolve before submitting: the policy and `ACCESS_NETWORK_STATE`

The published page says *"The app has no internet permission"*. That is **true** — `INTERNET` is absent
from the merged manifest. It is also **incomplete**: the merged manifest declares
`ACCESS_NETWORK_STATE`, inherited from `androidx.work:work-runtime`.

| Document | Says |
| --- | --- |
| `docs/PRIVACY_POLICY.md` (mirror of the live page) | "no internet permission" — accurate, silent on `ACCESS_NETWORK_STATE` |
| this file | names `ACCESS_NETWORK_STATE` explicitly |

The app makes no network request; `ACCESS_NETWORK_STATE` is a read-only connectivity query. But Play's
Data safety questionnaire asks about network permissions, and a reviewer comparing the form to the
policy would find a permission the policy does not mention. Two honest options, both the owner's:

1. **Add one sentence to the published policy** naming `ACCESS_NETWORK_STATE` as a WorkManager
   connectivity check with no data transmitted, then update the mirror.
2. **Remove the permission** with a `tools:node="remove"` manifest merge rule, if WorkManager works
   without it — needs device verification first, because WorkManager uses it for constraints.

Not decided here: option 1 touches a published legal document and option 2 changes a dependency's
behaviour. Flagged so the submission does not happen over an unmentioned permission.

- [ ] Data safety form completed (no data leaves the device in v1).
- [x] Privacy policy published at a public URL and reachable from the app; explains retention and deletion behaviour after permission revocation (ADR-015).
  - **URL:** <https://davidru85.github.io/privacy/healthmanager/> (`PrivacyPolicyLinkImpl`, single source in `:app`).
  - **Contact published:** `david@ruizurraca.com`.
  - **Verified 2026-12-17:** anonymous `curl -L` returns **HTTP 200** and the page is titled
    "HealthManager Privacy Policy"; the body names the contact above and states that the database is
    **not** currently encrypted by the app, matching v1 behaviour.
  - **Repository copy:** `docs/PRIVACY_POLICY.md`, mirrored from the published page rather than
    written separately, so a change is a reviewable diff.
  - **Release guard:** `verifyProjectRules -Phm.release=true` fails on a placeholder or non-HTTPS URL;
    proven by seeding a fake placeholder domain and reverting it.
- [ ] Permissions rationale activity + Android 14+ `activity-alias` in manifest, showing the privacy policy.
- [ ] SQLCipher enabled (phase 9 exit criterion) and DB excluded from backups.
- [ ] Release signed with the old app's key. Nothing was ever uploaded to Play (D-02), so v2 starts at `versionCode = 1` / `versionName = 1.0.0`; every later upload must be strictly greater than the highest uploaded one.
- [ ] Upgrade-over-old-app test passed (`docs/REPLACING_V1.md`).

## Before any LLM feature ships (post-MVP)

- [ ] Explicit in-app consent if any provider processes data off-device.
- [ ] Data safety section updated.
- [ ] Health Connect policy on sharing data with third parties reviewed.
