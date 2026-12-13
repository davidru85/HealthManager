# ADR-016: Units

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Fixed metric or per regional settings.

## Decision

Per regional settings, metric by default.

## Rationale

Respects user locale without extra configuration.

## Consequences

Unit conversion lives in presentation/domain formatting; storage stays in SI (kg, kcal, bpm).
