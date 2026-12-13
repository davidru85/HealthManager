# ADR-015: Data after revoking permissions

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: Keep or delete.

## Decision

On detecting a revocation, stop syncing that type and ask on next open whether to delete its local data; keep by default until answered. Settings offers "Unlink from Health Connect" with the same question.

## Rationale

Balances showing data against privacy expectations. Unlink revokes every permission from inside the app, as the official test cases require.

## Consequences

The privacy policy must explain this retention and deletion behaviour.
