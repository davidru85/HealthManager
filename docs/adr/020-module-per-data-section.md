# ADR-020: One feature module per data section

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

The original layout had four feature modules (`onboarding`, `dashboard`, `metrics`, `settings`). The user wants a "module-per-feature" approach where each data section (each Health Connect data type) has its own module.

## Decision

Each of the six data types gets its own UI module: `:feature:steps`, `:feature:heartrate`, `:feature:sleep`, `:feature:weight`, `:feature:calories`, `:feature:exercise`. Each owns its dashboard card (composable + ViewModel). `:feature:onboarding`, `:feature:dashboard`, `:feature:settings` and `:feature:metrics` remain. `:feature:metrics` is kept as the shared home of the post-MVP detail screens.

Feature modules never depend on each other. `:feature:dashboard` defines the screen layout with composable slots (hero + grid of cards); `:app`, which depends on everything, fills the slots with the six cards.

## Rationale

Keeps the rule "features depend only on `:core:model`, `:core:domain` and `:core:designsystem`" intact while allowing independent modules per data type (parallel work, isolated build and tests).

## Consequences

18 Gradle modules instead of 12. Domain exposes one card use case per type (`ObserveStepsCardUseCase`, ...) plus `ObserveDashboardUseCase` for the screen header state. Adding a data type means adding a module (see "Adding a data type" in `docs/ARCHITECTURE.md`). If detail screens later move into the per-type modules, supersede this ADR and retire `:feature:metrics`.
