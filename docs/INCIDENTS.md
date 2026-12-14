# Incidents

A running record of process failures that reached `main`, what they cost, and the guard that now prevents them. Written for the same reason as an ADR: so the same mistake is not repeated.

## INC-001 — A recovered chain of 26 pull requests reached `main` as one PR, without CI

- **Date:** 2026-12-14
- **Severity:** high (process); no code was lost and no incorrect code reached `main`
- **What happened:** 26 stacked PRs (#22..#48) were merged while their `base` was a branch in the stack (`task/p1-09-ci`) rather than `main`. Their merge commits therefore accumulated on that branch instead of `main`. Recovering the work required one consolidation PR (#49) whose head contained all 26 merge commits. That PR was reviewed as a single unit, and the individual reviews were lost.
- **What did *not* happen:** the 12 CI checks never ran for those 26 branches, and the merge to `main` produced **no check-runs at all** (`e377ac4`). The only pipeline that ran on the recovery branch failed in the `warm caches` job on an HTTP 429 from `plugins.gradle.org`, not on a test.
- **Proof that nothing was lost:** all 27 merge commits of #22..#48 are ancestors of `main`; the tree of the reviewed tip (`57b018e`) and `main` are byte-identical for all 390 files (only `tools/`, added afterwards, differs). See the equivalence check in the PR that introduced this file.
- **Root causes, in order of importance:**
  1. **No branch required CI.** `required_status_checks` was null, so a PR could be merged with zero checks, and admins were not blocked either.
  2. **The gate did not check CI.** `tools/pr-gate.py` verified merge conflicts, bases and markers, but never "did CI run on this SHA".
  3. **The base of a stacked PR was never validated against the task order.** A base pointing at a sibling branch passed every check.
  4. **Consolidating a stack into one PR to unblock it.** It moves 26 tasks out of the review loop in one step.
- **Guards now in place:**
  - `main` requires all twelve checks (`strict`), enforced for admins.
  - `tools/pr-gate.py` fails any PR with no check-run on its own head SHA, or with a non-successful run.
  - This file is referenced from `AGENTS.md` so the rule survives beyond one session.
## INC-002 — Conflict markers reached `main` inside `ci.yml`, silently disabling the whole pipeline

- **Date:** 2026-12-14
- **Severity:** high (CI was dead on `main`; it failed closed, so no bad code was merged)
- **What happened:** `.github/workflows/ci.yml` on `main` contained two unresolved git conflict blocks. The file was not valid YAML, so GitHub created a run with **zero jobs**. Every pipeline on `main` had been failing that way; the "0 check-runs" observed for INC-001 was partly this.
- **Root cause:** the marker scan in `tools/pr-gate.py` only looked at `*.kt`, `*.kts` and `*.md`. A `.yml` file was never inspected, and no tool parsed the workflow as YAML before merge.
- **Guards now in place:**
  - The marker scan runs over **every tracked file**, whatever its extension.
  - Both workflow files are parsed as YAML in the same PR that fixes them; `ci.yml` must expose its expected triggers and jobs.
- **Lesson:** "CI is green" and "CI exists" are different claims. A workflow that fails to parse reports as a *failed run with no jobs*, which is easy to mistake for a flaky infrastructure error.

- **Still open:** the human review for #22..#48 was reduced to #49. If a task needs re-review, its diff is still available per merge commit (`git show <merge-sha>`).
