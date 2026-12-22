# ADR-028: `versionCode` is bumped only when a build is deployed

- **Status:** Accepted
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

1. **`versionCode` stays `1` until a build is actually deployed through Google Play or Firebase App
   Distribution.** The bump happens at deploy time, in the same change as the deployment, not speculatively
   in advance.
2. The current value remains `versionCode = 1` / `versionName = 1.0.0`. This ADR changes no Gradle value:
   it records why the value stays and when it moves.
3. The first deployment sets a `versionCode` strictly greater than everything already deployed or installed
   on a device that must be updated. Since nothing has been published, that floor is `1`; a phone carrying
   the local v1 build (`2`) is an installation, not a deployment, and is handled by point 4.
4. **The upgrade-over-v1 test (P10-05) is still required.** It runs on a build whose `versionCode` beats the
   v1 build actually installed on the test device. If that device carries v1 `2`, the test build is `3`; if
   it carries no v1 build, `1` is enough. The test records which case it ran.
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
| Raise to 3 now (both findings' decision rule) | Assumes the worst installed v1 and spends a number on a build nobody deploys; the rule existed to unblock a measurement, and the owner replaced the measurement with a policy |
| Raise on every merge to `main` | Produces a number per commit that no device ever sees, and every upload must still be re-checked against Play |

## Consequences

- A v2 debug or local release APK with `versionCode = 1` **cannot** be installed over a phone still holding
  the v1 build `2`; `adb install -r` fails and the app must be uninstalled first, which loses the v1 database
  and preferences (the v2 plan deletes them anyway on first launch). This is the one real cost, and it is
  why P10-05 must state which device it ran on.
- `docs/PLAY_RELEASE.md`'s release checklist keeps the "strictly greater than the highest uploaded one" rule;
  it now also points here for the pre-deployment value.
- POT-001 and POT-004 are closed as **superseded by policy**, not as confirmed: their measurements were never
  taken, and the decision no longer depends on them.

## Verification

- `app/build.gradle.kts` still declares `versionCode = 1`: this ADR is documentation plus the checklist
  entry, and no test can assert a release-time policy.
- `docs/PLAY_RELEASE.md` and `docs/REPLACING_V1.md` state the rule and the deployment-time bump.
- `BACKLOG.md` records POT-001 and POT-004 closed with this ADR and the reason they were never confirmed.
