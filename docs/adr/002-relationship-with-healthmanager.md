# ADR-002: Relationship with HealthManager

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Independent project, or foundation for the LLM analysis.

## Decision

This is HealthManager rebuilt from scratch and it replaces the previous version. v1 covers sync, Room and UI; AI analysis (several LLMs) comes after the MVP as `:core:ai` and `:feature:insights`, reading from domain use cases.

## Rationale

The previous design was unsatisfactory; its biggest problem was reading and syncing from Health Connect into Room, so the sync engine is the critical piece and is validated first. History and heart rate retention are chosen with the later analysis in mind.

## Consequences

The new app reuses the old applicationId and installs as an update. See `docs/REPLACING_V1.md` and ADR-3.
