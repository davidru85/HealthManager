# ADR-012: Sleep day

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Start day or wake-up day.

## Decision

Wake-up day: local date of the session end, using the record's own offset.

## Rationale

Today's sleep is the night just slept.

## Consequences

Covered by `DayAssigner` tests (scenario 11).
