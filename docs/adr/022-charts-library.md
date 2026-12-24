# ADR-022: charts library

- **Status:** Superseded by ADR-029 (its chart-library decision only; the rest of this record stays as history)
- **Date:** 2026-12-15
- **Deciders:** project owner (P8-02)
- **Context task:** P8-02

## Context

The dashboard needs one chart in the MVP: the seven-day steps bar chart in the steps hero card
(DESIGN §5.2). The definition deliberately left the library open ("a library to be decided, for
example Vico"), so the choice is a decision, not a given.

Constraints that apply: minSdk 34, Compose Material 3, no bundled fonts, no network at runtime, and
the project pins Kotlin **2.3.21** and its own Compose BOM in `gradle/libs.versions.toml`.

> **Superseded on 2026-12-24 by ADR-029, point 4.** ADR-029 draws every chart of DESIGN §12 with
> `Canvas` and adds no dependency, so the Vico decision below no longer governs. The context and the
> comparison are kept because they are why "no chart dependency" was checked rather than assumed.

## Decision

Use **Vico 3.2.0** (`com.patrykandpatrick.vico:compose-m3`), Apache 2.0, declared in the version
catalog. Do not add any other charting dependency.

Two consequences worth stating:

1. **Version 3.2.0, not the latest (3.4.0), because of the Kotlin floor.** Vico 3.4.0 declares
   `kotlin-stdlib` 2.4.21 and 3.3.1 declares 2.4.10; the project is on 2.3.21. Using the latest would
   force a Kotlin upgrade as a side effect of adding a chart. Version 3.2.0 declares 2.3.21 exactly,
   so the chart arrives without moving the compiler.
2. **`compose-m3`, not `compose`**, so the chart inherits the Material 3 theme and the design tokens
   instead of shipping its own styling.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Vico 3.4.0 / 3.3.1 | Require Kotlin ≥ 2.4.10; a Kotlin upgrade is a separate, larger decision and must not ride along with a chart |
| Hand-drawn `Canvas` bars | No dependency, but re-implements axes, spacing, RTL and accessibility for one chart; the seven-day bar chart is exactly the case a chart library solves well |
| MPAndroidChart | View-based; needs an interop wrapper, does not follow Material 3 theming, and its licence (Apache 2.0) is not better than Vico's |
| Compose-charts / others | Smaller community, unclear maintenance; Vico is the one the definition named as the default |
| No chart in v1 | The design shows the seven-day chart in the steps hero; dropping it needs a design change, not an engineering one |

## Consequences

- The chart is a **rendering** dependency only: `:feature:steps` draws `DailySteps.total`, never sums
  records, and the chart never becomes a source of truth.
- If ADR-022 had removed the chart, the mapped seven-day entries would remain for semantics and tests
  without rendering `steps.week_chart`. That is not this decision.
- Upgrading Vico later is now gated on the Kotlin version, which is visible in one place: the
  catalog entry and this ADR.
- The chart must still satisfy the design's accessibility requirement: a bar's value is readable by
  a screen reader from the card's merged summary, not only from the pixels.

## Verification

- `com.patrykandpatrick.vico:compose-m3:3.2.0` resolves from Maven Central; its POM declares
  `kotlin-stdlib` 2.3.21, matching `gradle/libs.versions.toml`.
- Licence verified as Apache 2.0 from the project's `LICENSE` file.
- No dependency is added until the chart is actually implemented (P8-07); the catalog entry is the
  decision, the code follows with the card.
