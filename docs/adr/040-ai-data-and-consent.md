# ADR-040: What an AI request carries, consent, and no stored reports

- **Status:** Accepted — the owner merged the Phase 19 specification (PR #206) on 2026-12-31
- **Date:** 2026-12-31
- **Deciders:** project owner
- **Context task:** P19-01

## Context

A cloud provider receives health data. Google Play forbids sharing health data with third parties without
explicit, informed consent. The previous app asked for none and sent exercise titles and notes.

## Decision

1. A request carries only the fields listed in `docs/tasks/P19.md` section 3. Never: record ids, origin
   packages, device or account identifiers, the time-zone id, exercise titles or notes.
2. Cloud use needs a separate, unbundled, revocable consent that names the providers. It is versioned: a new
   provider or a new field raises the version and asks again. The on-device path needs no consent.
3. A request starts only from a tap. Nothing runs in the background.
4. Reports are kept in memory only: no table, no file, no schema change.
5. Prompts compare the user with their own data: no diagnosis, no health score, no medical advice (ADR-017).
   This drops the fixed population targets the previous app's prompts used.
6. OpenRouter requests set `data_collection: "deny"` and `zdr: true`.

## Consequences

A report is lost when its screen is closed. Saving reports would be a new decision with a migration.
