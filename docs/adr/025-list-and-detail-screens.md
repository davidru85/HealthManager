# ADR-025: Lists and detail screens live in `:feature:metrics`

- **Status:** Proposed
- **Date:** 2026-12-19
- **Deciders:** project owner (P11-01)
- **Context task:** P11-01

## Context

ADR-020 gave every data type its own feature module holding its dashboard card, kept `:feature:dashboard`
as a slot layout composed by `:app`, and kept `:feature:metrics` for post-MVP detail without saying what
"detail" meant.

Phase 11 adds eleven screens: six lists (steps, sleep, weight, calories, exercise, heart rate) and five
Q4=B) and three details (steps day, sleep night, exercise session, plus heart rate day and weight entry from
Q4=B/Q5=B). Three placements are possible:

1. Each screen in its type's module (`:feature:steps` gets the steps list and detail).
2. All of them in `:feature:metrics`.
3. A new module per type.

Constraint that decides it: **feature modules never depend on each other** (ADR-020, enforced by
`verifyProjectRules`). Several screens share pieces — the heart-rate card is used by the sleep and exercise
details, and the weight detail reuses the weight chart the weight list draws.

## Decision

1. **Every list and detail screen lives in `:feature:metrics`.** One module, one package per screen
   (`steps/`, `sleep/`, `exercise/`, `weight/`, `calories/`, `heartrate/`), plus the shared chrome
   (`ui/`). This is where the heart-rate card can be reused by two screens without a feature-to-feature
   dependency.
2. **The card modules stay where they are** (`:feature:steps` keeps `StepsCard`, and so on). Each card gains
   exactly one parameter, `onOpen: (() -> Unit)? = null`; the composable becomes clickable when it is
   non-null and draws the arrow the design requires. No card imports `:feature:metrics` and vice versa.
3. **Routes, argument parsing and composition live in `:app`**: `Routes` gains the eight (eleven with
   P11-19/P11-20) route constants, `DetailRoutes.kt` holds the `composable(...)` entries with `navArgument`,
   and `AppDashboardRoute` passes each card's `onOpen` lambda. `:app` is the only module that knows both a
   screen and its card.
4. `:feature:metrics` depends only on `:core:model`, `:core:domain` and `:core:designsystem`; it never touches
   `:core:data`, `:core:healthconnect` or another feature. Its screens get data through one use case each,
   bound in `:app`.
5. `:feature:metrics` becomes a real module (not a `.gitkeep`) and every screen keeps the project's
   conventions: `hiltViewModel()`, `stateIn(WhileSubscribed(5_000))`, `collectAsStateWithLifecycle()`,
   `LazyColumn`, one `@Preview` per composable in light and dark, tags of the form `<area>.<element>`.

## Rationale

- ADR-020 already earmarked `:feature:metrics` for this, and a shared module is the only place where two
  screens can share a component without breaking the no-feature-to-feature rule.
- Keeping the cards in their type modules avoids touching six modules' internals: the change there is one
  optional parameter and one clickable modifier.
- `:app` already composes the dashboard; making it the only navigation owner keeps the graph in one file
  instead of scattering routes across features.

## Alternatives considered

| Option | Why not |
| --- | --- |
| A screen per type module | The sleep and exercise details would both need the heart-rate card, and one feature cannot import another; it would be duplicated or moved into `:core:designsystem`, which may not depend on `:core:domain` (SC-43) |
| One new module per type | Six new modules and six new CI jobs for screens that share most of their chrome, their states and their charts |
| Screens in `:feature:dashboard` | The dashboard is a slot layout by ADR-020; making it also the home of nine screens reverses that decision for no benefit |

## Consequences

- `:feature:metrics` grows from an empty placeholder to the second-largest UI module; SC-74 records the rule
  that it may never import `:core:data` or another feature.
- `:app`'s `Routes.kt` becomes the single source of every route; a missing entry is a navigation bug with one
  place to look.
- The card modules acquire a callback but no knowledge of who implements it, so a preview can pass `null`
  and stay inert.

## Verification

- `verifyProjectRules` fails if `:feature:metrics` declares any dependency outside its allow-list, or if any
  other feature imports it.
- `DetailNavigationTest` (real `NavHost`, fake screens) and `DetailNavigationHiltTest` (real graph, seeded
  Room) prove every route and the back stack.
- Each card test asserts that the surface is clickable only when `onOpen != null`, and that the grant button
  never triggers `onOpen`.
