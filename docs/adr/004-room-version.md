# ADR-004: Room version

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Room 2.8.x or Room 3.0.x.

## Decision

Room 3.0.x (`androidx.room3`) with KSP and a `SQLiteDriver`.

## Rationale

Room 2.x is in maintenance mode; Room 3 is coroutines-first and leaves the project ready for KMP. SQLCipher supports Room 3 through its own driver.

## Consequences

Phase 1 must verify migration testing utilities exist (V-05). Database driver is injected with Hilt (ADR-10).
