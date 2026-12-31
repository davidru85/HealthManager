## What this changes

<!-- One paragraph. Link the backlog item(s) this covers: P6-03, P7-02… -->

## Checks

<!-- Paste the real result of `tools/ci-local.sh`. Do not claim a run you did not perform. -->

```
tools/ci-local.sh → __/12 PASS
```

- [ ] The branch was created **before** the first edit, and `main` is untouched.
- [ ] One commit per backlog item, each compiling on its own.
- [ ] No AI credit anywhere: no `Co-Authored-By`/`Signed-off-by` trailer, no "Generated with" line, no agent or tool named in the commits, the code or the docs.
- [ ] `README.md` **and** `README.es.md` updated if user-visible behaviour changed.
- [ ] The affected documents under `docs/` are updated in the same commits.

## Verification

<!--
What did you actually run? List the tests, and for a device claim, the device and what you observed.
"Tests pass" is not enough: name the test classes.
-->

## Limits

<!--
What is NOT covered by this change? A behaviour you could not verify, a device you did not have,
a specification requirement you deliberately left out. Declaring it is part of the review, not an
admission of failure.
-->

## Health data

- [ ] This PR contains no health value, date, changes token or personal identifier — not in code,
      tests, logs, screenshots or commit messages.
