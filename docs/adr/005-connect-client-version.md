# ADR-005: connect-client version

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: 1.1.0 stable or 1.2.0 alpha.

## Decision

Start on 1.1.0; move to 1.2.0 once it reaches beta or stable.

## Rationale

1.2.0-alpha06 adds `getChanges` with a page size but is alpha. The SDK is isolated in `HealthConnectDataSource`, so the upgrade touches one module.

## Consequences

If change pages prove too large in phase 4, evaluate moving to the alpha early for page-size control (BACKLOG P4-09). Requires `compileSdk = 36` and AGP 8.9.1+.
