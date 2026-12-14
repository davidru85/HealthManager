# Google Play release checklist

Distribution plan (ADR-001): portfolio plus contacts via Play testing tracks; production later, not a priority. The developer account is personal and predates November 2023, so the "12 testers for 14 days" rule does not apply. A closed test already requires the Health apps declaration.

## Before the first closed test

- [ ] Health apps declaration in Play Console, consistent with the manifest permissions.
- [ ] Justification text for each sensitive permission, including total/active calories, `READ_HEALTH_DATA_IN_BACKGROUND` and `READ_HEALTH_DATA_HISTORY`.
- [ ] Data safety form completed (no data leaves the device in v1).
- [ ] Privacy policy published at a public URL and reachable from the app; explains retention and deletion behaviour after permission revocation (ADR-015).
- [ ] Permissions rationale activity + Android 14+ `activity-alias` in manifest, showing the privacy policy.
- [ ] SQLCipher enabled (phase 9 exit criterion) and DB excluded from backups.
- [ ] Release signed with the old app's key. Nothing was ever uploaded to Play (D-02), so v2 starts at `versionCode = 1` / `versionName = 1.0.0`; every later upload must be strictly greater than the highest uploaded one.
- [ ] Upgrade-over-old-app test passed (`docs/REPLACING_V1.md`).

## Before any LLM feature ships (post-MVP)

- [ ] Explicit in-app consent if any provider processes data off-device.
- [ ] Data safety section updated.
- [ ] Health Connect policy on sharing data with third parties reviewed.
