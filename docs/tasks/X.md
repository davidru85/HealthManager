# Post-MVP (X items): planning stubs

**Not for execution now.** These items are out of scope for v1 (AGENTS.md "Out of scope"). Do not start any of them without the user's explicit instruction.

**Protocol (SC-40).** This file is not executable. For an X item, the work is:

1. **X-00:** write `docs/tasks/X-<nn>.md` for that item, in the same format as `P<n>.md` (Depends on / Goal / Read first / Files / Steps / Tests / Verify / Done when / Do not / Stop and ask if / User action required). Resolve **every** row of the "must settle first" column below into an exact contract; if it cannot be resolved from the repo or the user, it is a hard stop.
2. The user reviews the file (same gate as `docs/DESIGN.md` before P7) and approves it.
3. Then, and only then, the item follows the protocol of `docs/tasks/README.md` section 1, and gets a `[ ]` line in `BACKLOG.md` under "After the MVP (P2)" with its own ID (`X-01a`, `X-02a`, ...), so status has a home. **Status for an X item lives in `BACKLOG.md` from that moment on, never in this file.**

Until step 2 is done, an X item is `[ ]` and nothing in it is implemented, even partially. The rows below are the **inputs** for step 1, not the spec themselves.

| Item | Prerequisites | What the detailed spec must settle first |
| --- | --- | --- |
| X-01 Per-type detail screens (7/30/90-day chart + list) | M2, P8-02 ADR (chart library), refined DESIGN.md §6.3 | **Module home:** `:feature:metrics` (kept empty for this) vs each `:feature:<type>`; the choice supersedes ADR-020 if it moves. **Navigation:** cards become clickable; back behaviour; deep links not needed. **Data:** one `Observe<Type>UseCase(range)` per type already exists (P2-06/P2-07), so the screens only read Room. **Chart:** library chosen in ADR-022, or keep custom Canvas; per-day bars for steps/calories, sessions list for exercise, night bars for sleep, line for weight/heart rate. **Accessibility:** each chart exposes a summary and a per-point list. **Tests:** mapper tests per range (7/30/90 days, missing days), UI tests per state (no data, partial, permission missing), and a performance test on 365 days. |
| X-02 Product questions via personal baseline (no scores, no medical advice) | X-01 | Exact question list, baseline definition (window, min days), copy review for non-medical wording |
| X-03 `:core:ai` + `:feature:insights` (LLM provider interface, domain use cases only) | X-02, user consent flow design, Play data-safety update, Health Connect third-party sharing policy review | Provider keys via `local.properties` (no-op when missing), consent storage, what data may leave the device, offline behaviour; **new modules → ask first** |
| X-04 Play production release | P11-03 approved, closed-test feedback | Staged rollout plan, crash reporting decision (privacy) |
| X-05 `connect-client` 1.2.0 | 1.2.0 beta/stable, API diff | Re-run V-01..V-06 probes and the 14 scenarios on the new version; ADR if behaviour changes |
