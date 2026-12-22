# Replacing the previous HealthManager

The new app installs as an **update** of the old one (same `applicationId`), so the first launch must leave a clean slate. No migrations are written from the old schema.

## Checklist

1. Sign with the **same key** as the old app (or the same upload key if on Google Play). Otherwise Android refuses to install over it. (BACKLOG P0-05)
2. `versionCode` stays 1 (`versionName` `1.0.0`) until a build is deployed through Play or Firebase App Distribution (ADR-028); the bump happens in the deployment change and must be strictly greater than the highest `versionCode` already on Play. **No v1 build was ever uploaded** (D-02), so the first deployment's floor is 1. A phone still carrying the local v1 build (`versionCode = 2`) rejects a `versionCode = 1` APK: uninstall v1 first, or give the upgrade-test build a higher code (§7).
3. New database file name. On first launch delete the old database and preferences.
4. Cancel the old version's WorkManager jobs before scheduling the new ones.
5. Health Connect permissions survive the update: onboarding checks what is already granted instead of assuming a clean install.
6. Presumably the 30-day window without history permission counts from the first permission granted to the old app (permission history is lost only on uninstall). Verify: V-03.
7. Upgrade test: install old version → grant permissions → upgrade → confirm clean start. (BACKLOG P10-05)

## Information to collect (P0-05)

- Old `applicationId`: `com.ruizurraca.healthmanager`; debug builds use the `.debug` suffix.
- Old signing key / upload key location: kept outside the repo; each developer points `local.properties` at it with `RELEASE_KEYSTORE_PATH` (plus the matching password/alias variables). Play App Signing status: **no build has ever been uploaded, so Play App Signing has not been enrolled yet**; the first upload can either enroll it or use the local key directly.
- Old last `versionCode`: none uploaded to Play. The last local build is `versionCode = 2`, `versionName = "1.0.1"` (v1 `app/build.gradle.kts`, commit `fcc8466`). A device carrying it will not accept a lower code; see checklist item 2 and ADR-028.
- Old DB file name(s): `health_manager_database` (v1 `DatabaseModule`, schema version 2). `deleteDatabase` also removes its `-wal` and `-shm` files.
- Old preference files: none found (no `SharedPreferences` or DataStore use in v1 `app/src/main`).
- Old WorkManager unique work names: `HealthManagerPeriodicSync` and `HealthManagerImmediateSync` (v1 `SyncScheduler`).
