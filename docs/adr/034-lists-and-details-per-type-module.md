# ADR-034: Lists and details live in their type module, shared UI in `:core:ui`

- **Status:** Accepted — on merge of P16 sub-phase 16.1 by the owner
- **Date:** 2026-12-29
- **Deciders:** project owner (P16-02, decision D15)
- **Context task:** P16-02

## Context

ADR-025 put every list and detail screen in `:feature:metrics`, one package per type, with the
shared chrome in `ui/`. That was the only module able to give the sleep and exercise details the
heart-rate card without a feature-to-feature dependency, because features may not depend on each
other (ADR-020, enforced by `verifyProjectRules`).

Two things changed since. The number of screens grew to eleven, and each of them is tightly coupled
to the data type whose card already lives in that type's module: the steps list reads the same card
use case the steps card reads, and the weight detail reads the weight chart. `:feature:metrics`
became the second-largest UI module and a single review unit for six unrelated features. The owner
answered decision D15 on 2026-12-29: lists and details move to one module per type, and shared code
goes to a new `:core:ui` module.

The constraint that decided ADR-025 is still real: the sleep and exercise details both draw a
heart-rate chart, and no feature may import another.

## Decision

1. Each list and detail screen lives in its type's module (`:feature:steps`, `:feature:sleep`,
   `:feature:exercise`, `:feature:weight`, `:feature:heartrate`, `:feature:calories`).
   `:feature:metrics` is removed.
2. Shared list and detail components live in the new Android module `:core:ui`, which depends on
   `:core:model`, `:core:domain` and `:core:designsystem`. Every feature module may depend on it.
3. Each type module owns its dashboard card ViewModel. `:app` keeps routes and composition.
4. Supersedes ADR-025; confirms ADR-020. `:core:designsystem` still depends on no other module.

## Rationale

- A screen belongs with the data it shows. Co-locating the list, the detail and the card removes the
  cross-module hop that every change to one type used to need.
- `:core:ui` is the honest home for what two features genuinely share. It is a library, not a
  feature: it owns no route, no ViewModel and no use case of its own, and it can depend on
  `:core:domain` because it renders domain models.
- The heart-rate chart used by two details is the one component that forced a shared module before;
  with `:core:ui` it lives there once, and neither detail imports the other's module.

## Alternatives considered

| Alternative | Why not |
| --- | --- |
| Keep ADR-025 | One module still holds six unrelated features; the owner decided otherwise |
| Put the shared components in `:core:designsystem` | `:core:designsystem` may depend on no other module (SC-43); the chart needs `:core:domain` models |
| Put the shared components in `:feature:dashboard` | The dashboard is a slot layout by ADR-020, and a feature that every other feature imports is a core module under a feature name |
| One module per type for cards and another for screens | Two modules per data type, twelve instead of six, for no behavioural gain |

## Consequences

- `:feature:metrics` disappears: its line in `settings.gradle.kts`, its allow-list entry, its CI
  entries and its `implementation(project(...))` lines go with it.
- `verifyProjectRules` must know `:core:ui` and must add it to every `:feature:*` allow-list, or every
  feature build fails at the boundary check.
- The cross-type tests that lived in `:feature:metrics` move to `:app`, the only module that sees all
  six types.
- `:core:ui` must stay free of routes: a component that navigated would make it a feature.

## Verification

- `./gradlew check` and `tools/ci-local.sh` (twelve jobs) pass with the new module in the allow-list.
- Counting `@Test` functions before and after each move proves no test was lost.
- `verifyProjectRules` fails if any feature imports another feature, and if a module declares a
  dependency outside its allow-list.
- `AGENTS.md`, `docs/ARCHITECTURE.md` and the definition's module table describe the final layout.
