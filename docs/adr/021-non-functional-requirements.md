# ADR-021: Non-functional requirements

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

The definition fixed units (ADR-016) but left the other non-functional requirements open: which languages ship, how the theme behaves, and what accessibility baseline every screen must meet. Without them a UI task has to invent values, and `docs/DESIGN.md` cannot be approved (P0-09 is gated on this ADR).

## Decision

- **Languages.** English is the default (`values/strings.xml`); Spanish (Peninsular) ships in `values-es/strings.xml`. Every user-visible string is a string resource; no hard-coded user-facing text in Kotlin.
- **Units and dates.** Units follow ADR-016 (regional settings, metric default). Dates and times are formatted with `java.time.format` using the device locale and the injected `LocaleProvider`.
- **Theme.** Material 3, light and dark schemes, following the system setting (no in-app manual override). Dynamic colour is enabled on Android 12+ (API 31+) with a static fallback scheme below that and when the wallpaper colour is unavailable.
- **Accessibility baseline.** Touch targets >= 48 dp; every non-decorative icon has a `contentDescription` (decorative ones are explicitly marked); text contrast meets WCAG AA; layouts must not clip at 200 % font scale; each dashboard card exposes one merged semantics node (`Modifier.semantics(mergeDescendants = true)`) with a spoken summary; asynchronous state changes (sync running, error, import progress) are announced through live regions.

## Rationale

English plus Spanish covers the developer's own use and the contacts the app is distributed to (ADR-001). Following the system theme avoids a second preference to persist. Dynamic colour keeps the app native-looking without a design system dependency. The accessibility numbers are the Android/WCAG baseline and are testable: Compose UI tests can assert content descriptions, merged semantics and font-scale layouts, and Compose's own lint rules catch hard-coded text and touch targets.

## Consequences

- `:core:designsystem` owns the light/dark/static/dynamic schemes and the shared components; features never hard-code colours, dimensions or strings.
- Every new user-visible string lands in both `values/strings.xml` and `values-es/strings.xml` in the same change.
- `docs/DESIGN.md` (P0-09) must supply verified contrast pairs, the font rules and the final icon list; P10-04 verifies TalkBack behaviour and 200 % scaling on the device.
- Manual theme override, additional languages and per-card expanded semantics are out of scope until a superseding ADR.
