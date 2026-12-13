# ADR-014: Primary calories figure

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Total, active, or both.

## Decision

Both read; total is primary, active is secondary when available.

## Rationale

Total includes basal metabolism; active excludes it. Both are requested in one per-day aggregation. If a day has only active calories, total shows as "no data".

## Consequences

Requires `READ_TOTAL_CALORIES_BURNED` and `READ_ACTIVE_CALORIES_BURNED`; write the justification for the Play declaration.
