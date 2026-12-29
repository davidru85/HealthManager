# ADR-028: `versionCode` is bumped only when a build is deployed

- **Status:** Accepted; starting value superseded by ADR-035 (2026-12-29), policy unchanged
- **Date:** 2026-12-21
- **Deciders:** project owner (answered in session, 2026-12-21)
- **Context task:** POT-001, POT-004
- **Amends:** D-02's starting value (still `1`), not its reasoning

## Context

`app/build.gradle.kts` declares `versionCode = 1` / `versionName = 1.0.0` (D-02: nothing was ever
uploaded to Play). Two audit findings said that value could be too low:

- **POT-001** and **POT-004**: the last local v1 build was `versionCode = 2` / `versionName = "1.0.1"`
  (`v1 app/build.gradle.kts`, commit `fcc8466`, recorded in `docs/REPLACING_V1.md`). A phone still
  carrying that build would reject a v2 APK with `versionCode = 1` with `INSTALL_FAILED_VERSION_DOWNGRADE`,
  which breaks the "installs as an update" promise the whole replacement plan rests on.

Both findings were left `NOT_CONFIRMED` because their confirmation step needed the owner's phone: read the
installed `versionCode` and, if it was 1 or 2, raise the app's to 3. The owner has now answered with a
**policy** instead of a measurement, which settles the question for every future release rather than for one
phone.

## Decision

1. **A build is what moves `versionCode`, and it moves at deploy time**, in the same change as the deployment,
   not speculatively in advance. Between deployments the value is whatever ADR-028 left plus ADR-035's floor
   (`3`).
2. The pre-deployment value stays where it is until a deployment. ADR-028 originally left it at `1`; ADR-035
   raised it to `3` for POT-001 after the v1 source history established the last v1 build at `2`. The policy
   in this ADR (a deployment is what moves the number) is unchanged.
3. The first deployment sets a `versionCode` strictly greater than everything already deployed or installed
   on a device that must be updated. Nothing has been published to Play, but a phone may carry the local v1
   build (`2`), and the app itself starts at `3` (ADR-035), so the first upload's floor is `3`, not `1`.
4. **The upgrade-over-v1 test (P10-05) is still required.** It runs on a build whose `versionCode` beats the
   v1 build actually installed on the test device. The app now ships `3` (ADR-035), which beats v1's `1` and
   `2`; the test records which code the device carried and which code v2 ran.
5. Play requires every uploaded `versionCode` to be strictly greater than the highest already uploaded. A
   later deployment therefore always compares against Play's history first, per `docs/PLAY_RELEASE.md`.

## Rationale

The owner's reason, recorded: `versionCode` is a release artefact's identity, and a number that moves while
nothing ships stops being a traceable marker of what a user actually has. Raising it speculatively also
consumes the only cheap signal Play gives (a monotone sequence with no gaps to explain), and it made an
unverified measurement the gate for a change whose real trigger is a deployment.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Raise to 3 now (both findings' decision rule) | This was rejected on 2026-12-21; ADR-035 later took it once the v1 source history established `2` as the real ceiling, so the cost is a number below the deployment floor and the benefit is an in-place upgrade |
| Raise on every merge to `main` | Produces a number per commit that no device ever sees, and every upload must still be re-checked against Play |

## Consequences

- A v2 APK with a `versionCode` at or below `2` **cannot** be installed over a phone still holding the v1
  build; `adb install -r` fails and the app must be uninstalled first, which loses the v1 database and
  preferences. ADR-035 removes this cost by starting at `3`; P10-05 still states which device and codes it ran.
- `docs/PLAY_RELEASE.md`'s release checklist keeps the "strictly greater than the highest uploaded one" rule;
  it now also points here for the deployment-time bump and at ADR-035 for the starting value.
- POT-001 and POT-004 were closed here as **superseded by policy**; ADR-035 later **confirmed and fixed** them
  from the v1 source history, and this ADR's starting value is superseded while its deployment policy stands.

## Verification

- `app/build.gradle.kts` declares `versionCode = 3` (ADR-035); `PackagedVersionCodeTest` pins the floor that
  makes an in-place upgrade possible. No test can assert a release-time policy, which is why this ADR is
  documentation plus a checklist entry.
- `docs/PLAY_RELEASE.md` and `docs/REPLACING_V1.md` state the rule and the deployment-time bump.
- `BACKLOG.md` records POT-001 and POT-004 as confirmed and fixed by ADR-035.
