# Replacing the previous HealthManager

The new app installs as an **update** of the old one (same `applicationId`), so the first launch must leave a clean slate. No migrations are written from the old schema.

## Checklist

1. Sign with the **same key** as the old app (or the same upload key if on Google Play). Otherwise Android refuses to install over it. (BACKLOG P0-05)
2. `versionCode` higher than the old app's last version.
3. New database file name. On first launch delete the old database and preferences.
4. Cancel the old version's WorkManager jobs before scheduling the new ones.
5. Health Connect permissions survive the update: onboarding checks what is already granted instead of assuming a clean install.
6. Presumably the 30-day window without history permission counts from the first permission granted to the old app (permission history is lost only on uninstall). Verify: V-03.
7. Upgrade test: install old version → grant permissions → upgrade → confirm clean start. (BACKLOG P10-05)

## Information to collect (P0-05)

- Old `applicationId`:
- Old signing key / upload key location:
- Old last `versionCode`:
- Old DB file name(s), preference files, WorkManager unique work names:
