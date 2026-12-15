# Security policy

## Supported versions

The project has **no release yet**; there is no published APK and no tagged version. Security
reports are accepted against `main`.

| Version | Supported |
| --- | --- |
| `main` (pre-release) | Yes |
| Any published APK | None published |

## Reporting a vulnerability

**Do not open a public issue.** Write to **davidru85@gmail.com** with:

- what the problem is and what an attacker could do with it;
- the affected file and, if you have one, a minimal reproduction;
- whether it exposes health data, credentials or the database.

You will get an answer within **7 days**. If the report is valid, a fix is prepared in a private
branch and disclosed after it merges; you will be credited unless you ask not to be.

Do not access data that is not yours, do not run a denial-of-service test against a device you do
not own, and give the maintainer a chance to fix the issue before publishing it.

## What the app does about security, so you know what to look at

These are the properties the code actually enforces; a break in any of them is a valid report.

| Property | Where it is enforced |
| --- | --- |
| **Read-only** access to Health Connect; the app never writes | `:core:healthconnect` exposes no write path |
| **No `INTERNET` permission**; health data cannot leave the device | `AndroidManifest.xml`, pinned by `ManifestPermissionsTest` |
| Database and settings excluded from cloud backup and device transfer | `res/xml/data_extraction_rules.xml` |
| Health values never logged; only counts, types and exception classes | `SyncLogger` implementations and the rule that forbids `Log.i` |
| Secrets never hardcoded: read from `local.properties` or the environment | `AGENTS.md`, enforced by `verifyProjectRules` |
| `main` protected: no direct push, PR-only, twelve CI checks | GitHub branch protection |

## Known limitations, stated rather than hidden

- **The database is not encrypted yet.** SQLCipher is planned (backlog P9) and not implemented; the
  Room database relies on the app sandbox alone. Treat a rooted device or an unlocked bootloader as
  a disclosed risk, not a vulnerability report.
- **No release has been through an external audit.** The sync engine is tested against Health
  Connect's own behaviour, but the app has not shipped.
- **The debug build exposes an experiments screen** that can wipe local tables and inject failures.
  It is debug-only and absent from release builds; finding it in a release APK would be a real
  bug worth reporting.

## Out of scope

- Missing hardening that is already scheduled in `BACKLOG.md` (for example database encryption).
- Anything that requires the attacker to already have root, a debugger, or physical access with the
  device unlocked and the app's private data readable.
- Reports produced only by a scanner with no demonstrated impact.
