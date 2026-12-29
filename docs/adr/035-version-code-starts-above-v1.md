# ADR-035: `versionCode` starts at 3, above the last v1 build

- **Status:** Accepted
- **Date:** 2026-12-29
- **Deciders:** implementation follow-up of POT-001 (analysis run `20261229T125121Z`); supersedes the
  *starting value* of ADR-028, not its policy
- **Context task:** POT-001

## Context

ADR-028 (2026-12-21) decided that `versionCode` moves only when a build is deployed, and that the pre-deployment
value stays `1`. Its own consequences section recorded the cost: a v2 APK with code `1` cannot be installed
over a phone still holding the local v1 build, which carried `versionCode = 2`.

That cost now has a measured basis instead of an unverified risk. The authoritative record of the previous
app's version is its own source history, in this repository before the rebuild:

| Evidence | Value |
| --- | --- |
| v1 `app/build.gradle.kts` at `fcc8466` (`git show fcc8466:app/build.gradle.kts`) | `versionCode = 2`, `versionName = "1.0.1"` |
| The commit that raised it, `99c874ba` ("chore(release): bump version to 1.0.1 (versionCode 2)") | `1` → `2` |
| Every earlier v1 commit (`8d3b4bbb` … `25d2f0be`) | `versionCode = 1`, `versionName = "1.0"` |
| Highest value ever declared by v1 | **2** |
| v1 builds uploaded to Play (D-02) | **none** |
| v1 APK/AAB artefacts in this repository or under `$HOME` | none found (`mdfind`, bounded `find`) |

So the ceiling a device can be carrying is `2`, and `git` is the authoritative source for it: v1 was built from
this tree, its Gradle file is committed, and no higher value exists anywhere in its history. No Play upload
lowers the requirement, and no artefact exists that could contradict the history.

ADR-028's decision rule for a confirmed finding was "raise to 3 if the installed code is 2 or more". The
repository evidence establishes that ceiling without needing the owner's phone, which is exactly the
confirmation step the task file allows (`old APK` or Play record; the v1 source of truth is stronger than
either for a build that was never uploaded).

## Decision

1. `app/build.gradle.kts` declares **`versionCode = 3`** with `versionName = "1.0.0"`. Three is the first
   code strictly greater than the highest value v1 ever declared (`2`), and nothing is skipped that a
   device could hold.
2. ADR-028 keeps its policy and stays Accepted: **later bumps still happen at deployment**, and the first
   upload must be strictly greater than everything deployed *and* greater than `3`. This ADR changes the
   starting value only.
3. `PackagedVersionCodeTest` (`:app`) pins the invariant, not the literal number: the packaged
   `versionCode` must be strictly greater than the last v1 build (`2`). A future deployment raising the
   code again keeps the test green, and lowering it below the v1 ceiling turns it red. The value is read
   from the merged manifest through `PackageManager`, so editing the test alone cannot satisfy it.
4. `docs/REPLACING_V1.md`, `docs/PLAY_RELEASE.md`, `docs/tasks/README.md` (D-02), `docs/tasks/P10.md`
   (P10-05), `docs/tasks/P17.md` (P17-03), `docs/user_actions.md` and `tools/inspect-release-aab.rb` state
   `3`; the inspector fails a release artifact that does not carry it.

## Rationale

The "installs as an update" promise is the whole replacement plan (`docs/REPLACING_V1.md`), and Android
enforces it on the installed `versionCode`, not on a policy. A starting value of `1` guaranteed a failed
install over any device that had ever run the v1 build, with data loss as the workaround. Raising to `3`
costs nothing now (nothing has been deployed, so there is no published sequence to keep gapless) and removes
the one failure mode the upgrade test exists to catch.

ADR-028's reason for staying at `1` was that a number must not move while nothing ships. That reason still
holds for *subsequent* bumps; it does not hold for the starting value, because `1` was never a number
anything shipped with — it was a placeholder that could not install over the product it replaces. Correcting
a value that cannot work is not speculative movement.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Keep `1` and rely on uninstalling v1 (ADR-028's recorded cost) | Deletes the v1 database and preferences on every upgrade; the task exists precisely to avoid that |
| Ask the owner to read the installed code first (the original confirmation step) | The v1 source history is authoritative and already in the repository; a phone reading adds nothing and blocks the fix on a device action |
| Raise to a large number (e.g. `100`) for headroom | Spends codes nobody deploys and breaks the monotone sequence ADR-028 wants to keep explainable; `3` is the minimum that clears the ceiling |
| Bump `versionName` too | Nothing was deployed and no user-facing behaviour changed; `1.0.1` already belonged to the v1 build, and reusing it would mislabel a different product |

## Consequences

- A v2 APK with `versionCode = 3` installs over any device carrying v1 (`1` or `2`) without an uninstall,
  preserving the data the v1 cleanup reads before deleting it.
- The debug artifact also carries `3`; nothing keys off the value except the inspector and the new test.
- `docs/PLAY_RELEASE.md`'s closed-test artifact table records `3`, and the release checklist's
  "strictly greater than the highest uploaded one" rule stays, now with the floor `3`.
- P10-05 records the codes it observed; if a device somehow carries more than `3`, that is a new finding,
  not something this ADR can pre-empt.

## Verification

- `PackagedVersionCodeTest` fails before the change with
  `versionCode 1 does not beat the last v1 build (2)` and passes after it.
- `ruby tools/inspect-release-aab.rb --self-test` stays green; the script's expected code is `3`, so a
  release artifact carrying anything else fails inspection.
- `./gradlew check` and `tools/ci-local.sh` (twelve jobs) are the gates; `verifyProjectRules` keeps the
  documentation links and spec coverage honest.
