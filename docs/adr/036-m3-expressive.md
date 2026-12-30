# ADR-036: Material 3 Expressive, tonal surfaces and navigation transitions

- **Status:** Accepted 2026-12-30
- **Date:** 2026-12-30
- **Deciders:** project owner
- **Context task:** P18-01

## Context

Phase 18 refines the design with Material 3 Expressive and replaces the library's default screen fade. The
owner compared three mockups (the current design, a light refinement "A" and a fuller "B") and chose **B** on
2026-12-30. B changes things ADR-029 and `docs/DESIGN.md` §3 had fixed: borders, the single surface colour,
figure sizes and corner radii.

## Decision

1. The theme is `MaterialExpressiveTheme` with `MotionScheme.expressive()`.
2. **Hierarchy is carried by surface tone, not by borders.** Four warm tones (screen, card, inner, control);
   cards and heroes lose their borders. This amends ADR-029 decision 1 ("white cards", and the accent borders of
   the design built on it): the light screen becomes a slightly deeper cream and the card a warm white. Palette
   family, accents, gold eyebrow, system fonts and dynamic colour (ADR-021, ADR-029 points 2 and 3) stand.
3. Ten-step shape scale; 20 dp cards, 32 dp hero, connected list groups (24 dp outside, 8 dp inside, 3 dp gap).
4. Larger figures (hero 52 sp, card and title 32 sp) and explicit baseline and emphasized type styles.
5. Stable Expressive component options only: pressed-shape morph on buttons. **No**
   `@ExperimentalMaterial3ExpressiveApi` API.
6. The dashboard uses one column below 600 dp at font scale 1.5 or more (new behaviour).
7. Container transform (card to list, row to detail), horizontal shared axis (Settings) and fade through
   (onboarding), with predictive back.

`docs/DESIGN.md` §14 holds every value.

## Rationale

Tone and shape give the hierarchy that accent borders on every card could not, since twelve bordered cards all
compete equally. The transforms show where a screen came from. Everything needed is in the artifacts the app
already resolves, so there is no new dependency or module (V-18).

## Consequences

- `HmCard` loses its `accent` and border parameters; call sites change mechanically (P18-05).
- Tests that assert borders, the single surface colour, the old sizes or the old shapes are rewritten in the
  item that changes the value.
- Two things the phase does while it touches these files, both cases of code that already contradicted the
  design: the dashboard card order returns to `docs/DESIGN.md` §5.1 (P18-06), and the window background takes
  the current screen colour (P18-05). "Load more" becomes outlined or tonal as §6.3 already says (P18-06).
- The transition offsets, scale and fade times are this project's choice: the official transition pages could
  not be read (`docs/DESIGN.md` §14.9).
- Contrast is measured for every new pair (§14.1). The system serif has no weight above Bold, so emphasized
  serif styles equal the baseline ones.
- Device behaviour (motion feel, predictive back, 200 % font scale, wallpaper colours) is verified in P18-10.
