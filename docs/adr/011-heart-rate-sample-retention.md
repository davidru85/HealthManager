# ADR-011: Heart rate sample retention

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: 7, 30, 90 days, or everything.

## Decision

Tiered: 30 days of full detail, then 5-minute buckets kept indefinitely; daily summaries always kept.

## Rationale

Series recorded during workouts produce hundreds of thousands of rows per year. Buckets (min, mean, max, count) keep long-term analysis possible.

## Consequences

Retention worker in phase 6. Buckets computed from the preferred source's samples; changing priority recomputes only the last 30 days.
