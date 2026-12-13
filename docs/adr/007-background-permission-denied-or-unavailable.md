# ADR-007: Background permission denied or unavailable

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Block the app, or degraded mode.

## Decision

Degraded mode with a persistent dashboard notice and a local reminder after 25 days without syncing.

## Rationale

Background reads need `READ_HEALTH_DATA_IN_BACKGROUND` plus feature availability. Blocking the app over an optional capability is too harsh; the cache still has value.

## Consequences

Sync on app open only in degraded mode. Reminder needs `POST_NOTIFICATIONS` on Android 13+. Expiry path: resync with reconciliation.
