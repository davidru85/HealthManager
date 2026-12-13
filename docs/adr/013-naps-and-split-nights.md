# ADR-013: Naps and split nights

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Add to the night, or keep separate.

## Decision

Night and naps kept separate; split nights from the same origin merged.

## Rationale

Nap = starts 09:00-20:00 local and lasts under 3 hours. Night sessions from the same origin less than 2 hours apart form one night, assigned to the last session's wake-up day; the gap counts as awake time.

## Consequences

Dashboard shows the night as the main figure and naps separately, with a daily total available. Thresholds tunable and tested (scenario 14).
