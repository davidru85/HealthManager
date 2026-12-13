# ADR-018: Duplicates across sources (cross-cutting)

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Sum locally, or never sum or show repeated data.

## Decision

Never sum or show repeated data. Steps and calories always use the Health Connect aggregate; the other types use ADR-8.

## Rationale

Watch, phone, scale and other apps write the same data; local summing inflates figures.

## Consequences

Never sum `steps_record` or `calories_record` rows; they exist only to know which days to recompute.
