# ADR-009: History depth

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: 30 days, or history permission with configurable range.

## Decision

Optional history permission, 1 year by default.

## Rationale

Without `READ_HEALTH_DATA_HISTORY` only 30 days before the first grant are readable, and a reinstall resets the window.

## Consequences

Initial load capped at 30 days if not granted. Verify window behaviour on update (V-03) and out-of-window changes (V-02).
