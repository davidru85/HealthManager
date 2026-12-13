# Verification log

Open questions the documentation does not answer. Verify on a real device (Pixel 9 Pro, Health Connect Toolbox) and record the outcome here. If the result changes the design, add or update an ADR.

| ID | What to verify | Why it matters | Phase | Status | Result / date |
| --- | --- | --- | --- | --- | --- |
| V-01 | Does auto-delete scheduled in Health Connect emit `DeletionChange` entries? | App would mirror those deletions and lose history it should keep; indistinguishable from manual deletion (id only) | 4 | Open | |
| V-02 | Does the changelog deliver changes to records older than the readable window (no history permission)? | Decides whether those changes are stored or ignored | 4 | Open | |
| V-03 | Is the 30-day window counted from the first permission granted to the old app (permission history survives update)? | May give more history without the history permission | 4 | Open | |
| V-04 | Exact exception types: quota exhausted; background read without permission | `SyncFailure` mapping depends on it | 4 | Open | |
| V-05 | Are Room 3 migration testing utilities available? | Phase 10 migration tests depend on it | 1 | Open | |

## How to record a result

1. Describe the experiment (device, Android build, Health Connect version, steps).
2. State the observed behaviour verbatim (exception class names, counts).
3. State the decision taken and link the ADR if the design changed.
4. Set Status to `Closed` and fill the date.
