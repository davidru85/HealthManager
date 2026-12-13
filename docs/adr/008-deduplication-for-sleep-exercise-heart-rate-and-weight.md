# ADR-008: Deduplication for sleep, exercise, heart rate and weight

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Source priority, automatic rule, or both.

## Decision

Configurable source priority per type plus overlap detection.

## Rationale

Health Connect only dedups Activity and Sleep by app priority in aggregates; other types sum all sources. Thresholds: 50 % overlap (sleep, exercise), 10 minutes (weight), per-minute (heart rate).

## Consequences

`source_priority` table; duplicates stored and flagged `duplicate_of`, never deleted; priority changes recompute locally and enqueue days. Thresholds are tested domain constants. See `docs/SYNC_ENGINE.md` section 9.
