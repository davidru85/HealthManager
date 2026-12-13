# ADR-001: Distribution

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Personal use, Google Play testing tracks, or Google Play production.

## Decision

Portfolio first, with distribution to contacts through Google Play testing tracks. Production later, not a priority. The app is designed Play-ready from the start: minimum permissions, rationale screen with a real privacy policy, database excluded from backups.

## Rationale

The developer account is personal and predates November 2023, so the 12 testers for 14 days rule does not apply. A closed test already requires the Health apps declaration.

## Consequences

Phase 11 (declaration, data safety form) is required before handing the app to contacts. See `docs/PLAY_RELEASE.md`.
