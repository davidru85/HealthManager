# ADR-029: Warm visual language from the Stitch reference

- **Status:** Accepted 2026-12-24
- **Date:** 2026-12-24
- **Deciders:** project owner
- **Context task:** P14-00

## Context

The owner asked for the UI to follow a new reference: a set of screen captures and a Google Stitch
export built from them. The approved design (`docs/DESIGN.md`) has a cool blue-grey palette, sans-serif
values and few charts; several screens render their data as plain text where the reference draws it.
The reference is a guide, not something to copy.

## Decision

1. Adopt the reference's **warm palette** (cream canvas, white cards, gold brand colour), with contrast
   corrected to WCAG AA. A warm dark theme is derived from it; the reference has none.
2. **System font families only** (unchanged). The reference's Playfair Display and Hanken Grotesk are not
   bundled. `FontFamily.Serif` now also renders the large figures, with lining and tabular numerals.
3. **Dynamic colour stays on** (ADR-021 unchanged). The wallpaper drives the `primary` family; canvas,
   cards, text, gold eyebrow, type accents and sleep-stage colours are fixed.
4. Charts are drawn with `Canvas`, as today. No new dependency. ADR-022 chose Vico, which no module ever
   added; for the charts of `docs/DESIGN.md` §12 this decision supersedes it.
5. Screen content and semantics follow this project's earlier decisions where the reference differs
   (`docs/DESIGN.md` §13).

Points 2 and 3 were answered by the owner on 2026-12-24.

## Rationale

The palette, the hierarchy and the charts carry most of the reference's character without new
dependencies or licences. Dynamic colour keeps the app native-looking.

## Consequences

- minSdk is 34, so dynamic colour is available on every supported device. The **static** `primary` (gold)
  is therefore seen only in previews and tests; on a phone, buttons and progress bars follow the
  wallpaper. The gold identity reaches the screen through the fixed roles listed in point 3.
- The sans-serif-values rule of DESIGN §3.4 is replaced. It existed because a serif zero in the first
  reference read as the letter "o"; P14-08 verifies the system serif on a device and falls back to sans
  if it does.
- `docs/DESIGN.md` §3 is rewritten in place; phase 14 (`docs/tasks/P14.md`) implements it.
