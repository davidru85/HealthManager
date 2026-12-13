# ADR-019: Background sync (cross-cutting)

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Foreground only, or periodic background sync.

## Decision

Periodic, frequent, no need to open the app; reads Health Connect and writes Room. Permission requested as a mandatory onboarding step.

## Rationale

Keeps the changes token alive (30-day expiry) and the cache fresh. Frequency: ADR-6. Denial behaviour: ADR-7.

## Consequences

Check both permission and feature availability before scheduling.
