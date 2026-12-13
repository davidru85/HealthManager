# ADR-003: minSdk

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: 28 or 34.

## Decision

minSdk 34 (Android 14).

## Rationale

Health Connect ships with the system from Android 14, so install and update flows disappear. The SDK runs from API 26 but the Health Connect app needs API 28.

## Consequences

Removes the unavailable/outdated-Health-Connect risk. Excludes Android 13 and lower.
