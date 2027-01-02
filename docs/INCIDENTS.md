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

## INC-003 — Four PRs auto-merged without a human review, because protection required zero approvals

- **Date:** 2026-12-16
- **Severity:** high (process); no incorrect code reached `main`, but four sub-phases left the review loop entirely
- **What happened:** #76 (five cards), #77 (`SyncReport` contract + dashboard composition), #78 (settings and backup exclusions) and #79 (settings values and source priority) merged within 65 minutes, each with **zero reviews**. Every one of them was green: 12/12 checks on its own head SHA.
- **Root cause, in order of importance:**
  1. **`required_approving_review_count` was `0` on `main`.** The policy in `AGENTS.md` said so deliberately, and it was right: the only account with write access (`davidru85`) authors every PR, and GitHub refuses `Can not approve your own pull request`. An approval gate is therefore *unsatisfiable* in this repository, not merely inconvenient.
  2. **The agent read "auto-merge armed" as "waits for approval".** With zero approvals required, a PR becomes `CLEAN` as soon as CI passes, and `gh pr merge --auto` fires in that same moment. The agent armed auto-merge on four PRs without reading the protection it would be waiting on.
  3. **A watcher was treated as a gate.** A supervised loop reported `PR N MERGED` after the fact. It observes merges; it cannot withhold one.
- **What did *not* happen:** no test, lint or detekt failure was merged. `main` was green at every step (`b72f17b`, then `9b29abd`). The loss was review coverage, not correctness.
- **Remedy chosen by the project owner:** revert `main` to #75 — the last state a human had approved — and resubmit the four sub-phases as new PRs, each waiting for approval. The revert went through **#80** rather than a force-push, because `main` forbids force pushes and rewriting a protected branch to hide the mistake would be worse than recording it. The discarded work is preserved on `archive/unsanctioned-76-79` (`9b29abd`).
- **A second mistake, made while fixing the first:** the agent then raised protection to `required_approving_review_count: 1` **and** `require_last_push_approval: true`. Both are unsatisfiable for a single-account repository: the first forbids self-approval, the second requires an approver who is not the last pusher — and the last pusher is always the same person. This blocked the owner's own PRs and had to be reverted within minutes.
- **Guards now in place:**
  - `required_approving_review_count: 0` **by decision, not by omission**, with the reason written down (see `AGENTS.md`, "`main` is protected"). Do not raise it: `tools/pr-gate.py` and this file are the record of why.
  - `require_last_push_approval: false`, for the same reason.
  - Auto-merge is **disabled at repository level** (`allow_auto_merge: false`). A merge is an explicit act taken after the owner's approval, never a reaction to a green check.
  - Every PR still needs all twelve checks green (`strict`), resolved conversations, no force-push and no branch deletion, enforced for admins.
  - The human review is recorded in the session and in the PR body; it is not representable as a GitHub approval, and pretending otherwise creates a gate that only blocks.
- **Lesson:** a guard that the only contributor can never satisfy is not a guard, it is an outage. Before raising a protection rule, prove that the account doing the work can satisfy it. **An agent must never approve a PR** — the owner does, in their own name.

## INC-004 — A benchmark module nobody compiled, and a green build that proved nothing

- **What happened:** `:baselineprofile` (P10-01) is a `com.android.test` module. Such a module compiles
  from `src/main`; its generator and benchmark were written into `src/androidTest`, a source set it never
  reads. `./gradlew :baselineprofile:compileBenchmarkReleaseKotlin --rerun-tasks` reported `NO-SOURCE`,
  CI never invoked the module at all, and `docs/user_actions.md` told the owner to run
  `connectedBenchmarkAndroidTest`, a task that has never existed there. The whole module was inert.
- **Why nothing caught it:** CI compiled `androidTest` for `:app` and `:core:database` only — a decision
  made when the SQLCipher proof was the file most at risk of rotting. No rule said "every module's sources
  are compiled by something", and a `com.android.test` module has no `compileDebugAndroidTestKotlin`, so
  the omission was invisible by name.
- **Cost:** P10-01's acceptance number was never produced, and the instruction the owner was given could
  not work. Nobody noticed because the module is only exercised on a device.
- **Guard now in place:** `verifyProjectRules` fails when any `com.android.test` module holds Kotlin under
  `src/androidTest` (`baselineprofile/src/androidTest holds Kotlin that com.android.test never compiles`),
  proven by moving a file back; and the `test (app)` CI job and `tools/ci-local.sh` both run
  `:baselineprofile:compileBenchmarkReleaseKotlin`, so the files compile on every pull request.
- **Lesson:** a module that no task compiles is not a module. "The build is green" says only that what was
  built works; the set of things built has to be asserted separately, by a rule that names it.

## INC-005 — The PR gate refused the second parallel pull request

- **What happened:** with two independent pull requests open against `main` (#218 and #219, each a single
  commit on `main` with its own green run), `tools/pr-gate.py` reported `FAILURES: 1`:
  `#218 …: not reachable from main (base=main)`. Its own comment said the rule was for "any open PR whose
  base is **not main** and is not reachable from main chain", but the code tested chain membership alone.
  The chain is built by following `main`'s first child, then that child's first child, so it can hold
  exactly one branch per level: every other PR based on `main` was called an orphan. A stacked PR whose
  base was another PR's head was therefore indistinguishable from a perfectly valid sibling.
- **Why nothing caught it:** the gate had only ever run with one open PR, the case where the chain and the
  set of PRs coincide. Its three branch rules were never exercised together, and no test asserted a shape
  the gate should reject.
- **Cost:** the gate blocked two correct PRs and would have blocked every future pair, pushing toward
  serializing review for the tool's convenience — the opposite of what it exists for.
- **Guard now in place:** check 2 validates each PR's base on its own (`main`, or another open PR's head)
  and no longer compares it to a neighbour; check 3 reports an orphan only when a PR is stacked on a branch
  no open PR provides. Verified against three shapes by hand: two parallel PRs on `main` pass, a two-deep
  stack passes, and a PR based on a deleted branch still fails with both `base` and `stacked on …` lines.
- **Lesson:** a gate written for one shape encodes that shape even where it means to be general. Every
  branch rule needs a case that must fail *and* a second valid shape that must pass, or the tool silently
  narrows the process to whatever it was first run on.
