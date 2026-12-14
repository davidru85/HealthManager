# ADR-023: compileSdk 37

- **Status:** Accepted
- **Date:** 2026-12-14

## Context

The definition and every task fixed `compileSdk = 36` when `connect-client 1.1.0` was the newest stable SDK. Since then the AndroidX releases the project needs (`compose-ui`/`foundation` 1.12+, Material 3 1.5+, `lifecycle` 2.11+, `navigation` 2.10+, `core-ktx` 1.19+, `androidx.hilt` 1.4+, `androidx.sqlite` 2.7+) declare `minCompileSdk = 37` in their AAR metadata. AGP fails the build with `checkDebugAarMetadata` when a dependency needs a higher `compileSdk` than the module. Pinning every AndroidX artifact to its last 36-compatible release works but freezes the whole UI stack one or more years behind, including security fixes.

`compileSdk` only chooses which API level the code compiles against; it does not change runtime behaviour. `targetSdk` and `minSdk` stay as decided (36 and 34).

## Decision

Raise `compileSdk` to **37** and keep `targetSdk = 36` and `minSdk = 34`. The SDK levels stay in one place (`HmSdk`). The approved version table in `docs/VERSIONS.md` records the libraries that can now move to their current releases, with one exception: **`connect-testing` stays at `1.0.0-alpha04`'s predecessor (`1.0.0-alpha03`)** because `1.0.0-alpha04` transitively forces `connect-client 1.2.0-alpha05`, and ADR-005 keeps the client on 1.1.0 until 1.2.0 reaches beta or stable.

## Rationale

- `compileSdk` is a toolchain choice, not a product promise; the only product-visible levels are `minSdk` (34, ADR-003) and `targetSdk` (36, Play requirement at the time of writing).
- Without the bump, every later task would have to re-verify AAR metadata and hold back patches for reasons unrelated to its own change.
- The alternative (stay on 36 and pin) was measured: Compose BOM `2026.05.00`, `lifecycle 2.10.0`, `navigation 2.9.6`, `core-ktx 1.17.0`, `androidx.hilt 1.3.0`, `sqlite 2.6.2`, and `connect-testing 1.0.0-alpha03` anyway. It is strictly worse once `compileSdk` is free.

## Consequences

- `HmSdk.COMPILE = 37`; the `verifyProjectRules` and convention plugins need no change beyond that constant.
- Developer machines and CI need Android SDK Platform 37 installed.
- ADR-005 is unchanged: `connect-client` remains 1.1.0.
- The definition's "Library versions" and development-plan lines that quote `compileSdk = 36` are corrected in the same change, and `docs/VERSIONS.md` records the new table.
- Bumping `targetSdk` to 37 is a separate decision that follows Play's requirement, not this ADR.
