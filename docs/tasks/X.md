# Post-MVP (X items): planning stubs

**Not for execution now.** These items are out of scope for v1 (AGENTS.md "Out of scope"). Do not start any of them without the user's explicit instruction; when asked, first write the detailed task file for the item in this style and get it reviewed.

| Item | Prerequisites | What the detailed spec must settle first |
| --- | --- | --- |
| X-01 Per-type detail screens (`:feature:metrics` or per-type modules per ADR-020; 7/30/90-day chart + list) | M2, P8-02 ADR (chart library), refined DESIGN.md §6.3 | Navigation from cards (cards become clickable), chart accessibility, query use cases for ranges, whether detail lives in each type's module or in `:feature:metrics` |
| X-02 Product questions via personal baseline (no scores, no medical advice) | X-01 | Exact question list, baseline definition (window, min days), copy review for non-medical wording |
| X-03 `:core:ai` + `:feature:insights` (LLM provider interface, domain use cases only) | X-02, user consent flow design, Play data-safety update, Health Connect third-party sharing policy review | Provider keys via `local.properties` (no-op when missing), consent storage, what data may leave the device, offline behaviour; **new modules → ask first** |
| X-04 Play production release | P11-03 approved, closed-test feedback | Staged rollout plan, crash reporting decision (privacy) |
| X-05 `connect-client` 1.2.0 | 1.2.0 beta/stable, API diff | Re-run V-01..V-06 probes and the 14 scenarios on the new version; ADR if behaviour changes |
