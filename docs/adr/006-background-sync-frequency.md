# ADR-006: Background sync frequency

- **Status:** Accepted (superseded in part by ADR-031, 2026-12-27: the default interval is 4 hours)
- **Date:** 2026-12-13

## Context

Options considered: 15 minutes, 1 hour, or 2 to 4 hours.

## Decision

1 hour by default, adjustable in Settings.

## Rationale

Matches the official sample. WorkManager's minimum for periodic work is 15 minutes. Frequent sync keeps the changes token alive and quota use modest.

## Consequences

Unique `PeriodicWorkRequest` with UPDATE policy (KEEP would ignore a frequency changed in Settings); runs only with background permission, feature available, battery not low. See ADR-19.
