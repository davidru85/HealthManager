# ADR-039: Twelve AI entry points, on the dashboard, the lists and the details

- **Status:** Accepted — the owner merged the Phase 19 specification (PR #206) on 2026-12-31
- **Date:** 2026-12-31
- **Deciders:** project owner
- **Context task:** P19-01

## Context

Design answer Q8=B drew a disabled pill on the six lists and forbade it on details. The mockups place the
button on the dashboard, lists and details.

## Decision

1. The pill appears on twelve screens: dashboard; steps, sleep, weight, calories, exercise and heart-rate
   lists; steps, sleep, exercise, heart-rate and weight details. Calories has no detail. Onboarding, the
   report screen and Settings have none.
2. Label: "AI analysis" on the dashboard and lists, "Ask the AI" on details.
3. It stays disabled until the report screen works (P19-17).
4. Supersedes Q8=B in `docs/tasks/mockup-screens-decisions.md`.

## Consequences

The tests that assert the pill is absent from a detail are inverted in P19-04.
