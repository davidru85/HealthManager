# Replacing the previous HealthManager

The new app installs as an **update** of the old one (same `applicationId`), so the first launch must leave a clean slate. No migrations are written from the old schema.

## Checklist

1. Sign with the **same key** as the old app (or the same upload key if on Google Play). Otherwise Android refuses to install over it. (BACKLOG P0-05)
2. `versionCode` is `3` (`versionName` `1.0.0`) from the start (ADR-035): v1 ended at `versionCode = 2` / `versionName = "1.0.1"`, so `3` is the first code that installs over any device carrying v1 without an uninstall. **No v1 build was ever uploaded** (D-02), so there is no Play history to clear. ADR-028 still governs later bumps: a build is deployed through Play or Firebase App Distribution with a code strictly greater than everything already deployed, and the bump happens in the deployment change. P10-05's upgrade build is `3` (already above v1 `2`); record which code the device actually carried.
3. New database file name. On first launch delete the old database and preferences.
4. Cancel the old version's WorkManager jobs before scheduling the new ones.
5. Health Connect permissions survive the update: onboarding checks what is already granted instead of assuming a clean install.
6. Presumably the 30-day window without history permission counts from the first permission granted to the old app (permission history is lost only on uninstall). Verify: V-03.
7. Upgrade test: install old version → grant permissions → upgrade → confirm clean start. (BACKLOG P10-05)

## Information to collect (P0-05)

- Old `applicationId`: `com.ruizurraca.healthmanager`; debug builds use the `.debug` suffix.
- Old signing key / upload key location: kept outside the repo; each developer points `local.properties` at it with `RELEASE_KEYSTORE_PATH` (plus the matching password/alias variables). Play App Signing status: **no build has ever been uploaded, so Play App Signing has not been enrolled yet**; the first upload can either enroll it or use the local key directly.
- Old last `versionCode`: none uploaded to Play. The last local build is `versionCode = 2`, `versionName = "1.0.1"` (v1 `app/build.gradle.kts`, commit `fcc8466`, raised by `99c874ba`); every earlier v1 commit declared `1`. It is the highest value v1 ever declared, so v2 starts at `3` (ADR-035): a device carrying v1 is updated in place, not uninstalled.
- Old DB file name(s): `health_manager_database` (v1 `DatabaseModule`, schema version 2). `deleteDatabase` also removes its `-wal` and `-shm` files.
- Old preference files: none found (no `SharedPreferences` or DataStore use in v1 `app/src/main`).
- Old WorkManager unique work names: `HealthManagerPeriodicSync` and `HealthManagerImmediateSync` (v1 `SyncScheduler`).
