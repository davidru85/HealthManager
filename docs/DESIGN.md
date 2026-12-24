# UI/UX design (provisional, approved for implementation)

**Status:** Approved for implementation (provisional), 2026-12-13, by David Ruiz. This document is the binding visual/UX contract for P7/P8/P9 until a UI/UX specialist replaces it: that revision produces a new version of this document (and supersedes the affected ADRs) and the UI is reworked then. No alternatives, approximations or open questions remain for this provisional pass.

- **Revision 2026-12-24 (Material 3 alignment), approved by David Ruiz.** Adds sections 3.7-3.9 and 11 and amends 3.5, 3.6, 5.3, 5.4, 6 and 7. Section 11 is the implementation brief. Numbers of earlier sections are unchanged because code and task files cite them.
- The reference screenshot is **not** in this repository. The review was **text-only** and approved by the user; nothing below reconstructs its pixels.
- Light mode is defined here from scratch (section 3.2).
- Every contrast pair below was **measured** with the WCAG 2.1 relative-luminance formula, not estimated (section 3.2.1).
- Documentation is in English (`AGENTS.md`); in-app text is English by default with Peninsular Spanish translations (ADR-021), so section 7 lists both.

## 1. Principles

1. **Cache first, never a spinner.** The screen always shows what Room holds; sync progress is a discreet indicator (AGENTS principle 5).
2. **"No data" is not "zero".** A day without records shows `--` and a "No records" caption; a real zero shows `0`. The reference screenshot shows `0 kcal` and `0 sessions` with no data; the design corrects that.
3. **Always show the age of the data** ("Updated 3 h ago") and warn visibly beyond 24 h.
4. **Errors never block.** A banner or snackbar explains the problem; content stays visible.
5. **Calm, dark-first look** with one accent colour per data type. Colour is never the only carrier of meaning (icon and text always accompany it).
6. **Simple.** One data screen (Dashboard), one settings screen, onboarding, plus one list per type and a detail screen where it earns its place (phase 11).

## 2. What the reference screenshot shows

Dashboard, dark mode, Spanish UI, no data yet:

| Area | Observation |
| --- | --- |
| Header | Small gold uppercase "eyebrow" (`MI SALUD HOY`), large serif title (`Health Manager`), round refresh button at the right |
| Hero card | Full width, rounded 28 dp, cyan-tinted border and subtle gradient. Label `PASOS` in cyan, caption `Pasos hoy`, a pill chip `Mi Salud Hoy`, giant serif value `0 pasos` with the unit repeated in small grey text |
| Section title | Gold uppercase eyebrow repeated (`MI SALUD HOY`) |
| Grid | Two columns of rounded cards, 12 dp gaps. Each card: circular icon badge with a tinted ring (top-left), arrow (top-right), uppercase letter-spaced label, big serif value (or `--`), grey caption |
| Cards | Heart rate (coral/red), Sleep (indigo), Weight (green), Calories (amber), Exercise (pink). The last card (Exercise) leaves an empty cell |
| Surfaces | Near-black blue background, slightly lighter cards, 1.5 dp border tinted with the type's accent at low opacity |
| Typography | High-contrast serif for the title, geometric sans for everything else, wide letter-spacing on uppercase labels (system families are used, see 3.4) |

### Problems found in the reference (fixed in this design)

| # | Problem | Fix |
| --- | --- | --- |
| 1 | `Mi Salud Hoy` appears three times (eyebrow, hero chip, section title) | Hero chip removed; one eyebrow in the header; the section title says what the grid is (`Today`) |
| 2 | `0 pasos pasos`: unit duplicated | The unit is shown once, next to the value |
| 3 | The serif zero looks like the letter "o" (`o pasos`) | Numbers use lining, tabular figures; the serif is used for the title only unless the chosen font has a clear zero |
| 4 | `0 kcal`, `0 sesiones` shown when there is no data | `--` with caption "No records" (principle 2) |
| 5 | Arrows suggest navigation, but no list or detail screen existed | Resolved in phase 11: the five list cards and the steps hero are clickable; sleep, weight, calories and exercise draw `ic_arrow_forward` in the top-right corner; the steps hero draws none; heart rate and weight rows stay inert unless Q4/Q5 say otherwise |
| 6 | No sync status, no freshness, no permission/error states | Added (sections 5 and 6) |
| 7 | Odd number of cards leaves an empty cell | The last card spans both columns when the count is odd |
| 8 | Calories caption `Activas (0 basal)` | Primary figure is **total** calories; active is secondary (ADR-014) |
| 9 | Light mode missing | Section 3.2 |

## 3. Foundations

### 3.1 Colour tokens, dark theme

| Token | Hex | Use |
| --- | --- | --- |
| `background` | `#0A0B12` | Screen |
| `surface` | `#161824` | Type cards |
| `surfaceHeroStart` | `#101826` | Hero card gradient start |
| `surfaceHeroEnd` | `#0E1420` | Hero card gradient end |
| `outline` | `#262A3A` | Neutral borders, dividers |
| `onSurface` | `#F2F3F7` | Titles, values |
| `onSurfaceVariant` | `#A4A9BA` | Captions, units |
| `eyebrow` | `#D9B26F` | Uppercase eyebrows |
| `primary` | `#8ECAE6` | Focus, selected state, progress, refresh action |
| `warning` | `#FBBF24` | Stale-data banner icon and text |
| `onWarning` | `#3B2A00` | Text/icons on a `warning` fill |
| `error` | `#F2B8B5` | Error banner fill |
| `onError` | `#601410` | Text/icons on `error` |

### 3.2 Colour tokens, light theme

| Token | Hex | Use |
| --- | --- | --- |
| `background` | `#F6F5F1` | Screen (warm off-white) |
| `surface` | `#FFFFFF` | Type cards |
| `surfaceHeroStart` | `#F0F7FB` | Hero card gradient start |
| `surfaceHeroEnd` | `#E8F2F8` | Hero card gradient end |
| `outline` | `#E3E0D8` | Neutral borders, dividers |
| `onSurface` | `#14151C` | Titles, values |
| `onSurfaceVariant` | `#5B6072` | Captions, units |
| `eyebrow` | `#8A6416` | Uppercase eyebrows (darkened gold) |
| `primary` | `#0B5E7D` | Focus, selected state, progress, refresh action |
| `warning` | `#8A5300` | Stale-data banner icon and text |
| `onWarning` | `#FFFFFF` | Text/icons on a `warning` fill |
| `error` | `#B3261E` | Error banner fill |
| `onError` | `#FFFFFF` | Text/icons on `error` |

Both themes follow the system setting (ADR-021) and are the only theme sources: there is no in-app light/dark override.

### 3.2.1 Measured contrast (WCAG 2.1, done in P0-09)

Body text needs >= 4.5:1; large text (>= 18 sp, or bold >= 14 sp) and non-text icons need >= 3:1. All pairs below pass at the stricter 4.5:1.

| Pair (theme) | Foreground / background | Ratio | Result |
| --- | --- | --- | --- |
| `onSurface` on `background` (dark) | `#F2F3F7` / `#0A0B12` | 17.71:1 | pass |
| `onSurface` on `surface` (dark) | `#F2F3F7` / `#161824` | 15.91:1 | pass |
| `onSurface` on `surfaceHeroStart` (dark) | `#F2F3F7` / `#101826` | 16.04:1 | pass |
| `onSurfaceVariant` on `background` (dark) | `#A4A9BA` / `#0A0B12` | 8.38:1 | pass |
| `onSurfaceVariant` on `surface` (dark) | `#A4A9BA` / `#161824` | 7.53:1 | pass |
| `onSurfaceVariant` on `surfaceHeroStart` (dark) | `#A4A9BA` / `#101826` | 7.59:1 | pass |
| `eyebrow` on `background` (dark) | `#D9B26F` / `#0A0B12` | 9.86:1 | pass |
| `primary` on `surface` (dark) | `#8ECAE6` / `#161824` | 9.86:1 | pass |
| `warning` on `background` (dark) | `#FBBF24` / `#0A0B12` | 11.76:1 | pass |
| `onWarning` on `warning` (dark) | `#3B2A00` / `#FBBF24` | 8.29:1 | pass |
| `onError` on `error` (dark) | `#601410` / `#F2B8B5` | 7.66:1 | pass |
| steps accent on `surface` (dark) | `#38BDF8` / `#161824` | 8.24:1 | pass |
| heart accent on `surface` (dark) | `#F87171` / `#161824` | 6.38:1 | pass |
| sleep accent on `surface` (dark) | `#8B8CF8` / `#161824` | 6.05:1 | pass |
| weight accent on `surface` (dark) | `#34D399` / `#161824` | 9.18:1 | pass |
| calories accent on `surface` (dark) | `#FBBF24` / `#161824` | 10.57:1 | pass |
| exercise accent on `surface` (dark) | `#F472B6` / `#161824` | 6.66:1 | pass |
| `onSurface` on `background` (light) | `#14151C` / `#F6F5F1` | 16.68:1 | pass |
| `onSurface` on `surface` (light) | `#14151C` / `#FFFFFF` | 18.20:1 | pass |
| `onSurface` on `surfaceHeroStart` (light) | `#14151C` / `#F0F7FB` | 16.82:1 | pass |
| `onSurfaceVariant` on `background` (light) | `#5B6072` / `#F6F5F1` | 5.73:1 | pass |
| `onSurfaceVariant` on `surface` (light) | `#5B6072` / `#FFFFFF` | 6.25:1 | pass |
| `onSurfaceVariant` on `surfaceHeroStart` (light) | `#5B6072` / `#F0F7FB` | 5.77:1 | pass |
| `eyebrow` on `background` (light) | `#8A6416` / `#F6F5F1` | 4.92:1 | pass |
| `primary` on `surface` (light) | `#0B5E7D` / `#FFFFFF` | 7.21:1 | pass |
| `warning` on `background` (light) | `#8A5300` / `#F6F5F1` | 5.80:1 | pass |
| `onWarning` on `warning` (light) | `#FFFFFF` / `#8A5300` | 6.33:1 | pass |
| `onError` on `error` (light) | `#FFFFFF` / `#B3261E` | 6.54:1 | pass |
| steps accent on `surface` (light) | `#0369A1` / `#FFFFFF` | 5.93:1 | pass |
| heart accent on `surface` (light) | `#DC2626` / `#FFFFFF` | 4.83:1 | pass |
| sleep accent on `surface` (light) | `#4F46E5` / `#FFFFFF` | 6.29:1 | pass |
| weight accent on `surface` (light) | `#047857` / `#FFFFFF` | 5.48:1 | pass |
| calories accent on `surface` (light) | `#B45309` / `#FFFFFF` | 5.02:1 | pass |
| exercise accent on `surface` (light) | `#BE185D` / `#FFFFFF` | 6.04:1 | pass |

The six type accents are **not** used for body copy: they appear on values >= 32 sp (large-text rule), units and icon tints, so the 3:1 large-text threshold applies and every measured value also passes 4.5:1.

### 3.3 Accent colours per data type

Each type has one accent used for its icon, unit, border tint and chart.

| Type | Icon (Material Symbols, outlined) | Dark accent | Light accent |
| --- | --- | --- | --- |
| Steps | `directions_walk` | `#38BDF8` | `#0369A1` |
| Heart rate | `favorite` | `#F87171` | `#DC2626` |
| Sleep | `bedtime` | `#8B8CF8` | `#4F46E5` |
| Weight | `scale` | `#34D399` | `#047857` |
| Calories | `local_fire_department` | `#FBBF24` | `#B45309` |
| Exercise | `fitness_center` | `#F472B6` | `#BE185D` |

Derived colours (same rule in both themes): card border = accent at **30 %** alpha; icon badge fill = accent at **16 %** (dark) / **10 %** (light); badge ring = accent at **45 %**.

Dynamic colour (Material You) is **on** for Android 12+ (ADR-021): the generated `primary` role follows the wallpaper, and the six per-type accents of the table below stay fixed so each data type keeps its identity. Below Android 12, or when dynamic colour is unavailable, `primary` falls back to the measured `#8ECAE6` (dark) / `#0B5E7D` (light).

### 3.4 Typography

| Style | Font | Size / weight | Notes |
| --- | --- | --- | --- |
| `eyebrow` | sans | 12 sp, semi-bold, +1.5 sp tracking, UPPERCASE | colour `eyebrow` |
| `title` | serif | 32 sp, bold | screen title |
| `heroValue` | serif or sans (see problem 3) | 56 sp, bold | tabular lining figures |
| `cardValue` | same as `heroValue` | 32 sp, bold | |
| `unit` | sans | 14 sp, medium | accent colour in cards, `onSurfaceVariant` in the hero |
| `cardLabel` | sans | 12 sp, semi-bold, +1.2 sp tracking, UPPERCASE | `onSurfaceVariant` |
| `caption` | sans | 14 sp, regular | `onSurfaceVariant` |
| `body` | sans | 16 sp, regular | settings and onboarding |

Fonts: **system font families only**: `FontFamily.Serif` for the title and `heroValue`, `FontFamily.SansSerif` for everything else. No font file is bundled, so there is no font licence to track. Numerals are rendered with `FontFeatureSetting("tnum")` where the family supports it; because a system serif cannot guarantee a distinct zero, `heroValue` and `cardValue` use `FontFamily.SansSerif` bold (problem 3 above) and the serif is reserved for the screen title. All sizes are `sp` and must survive **200 % font scale**: cards have a minimum height, never a fixed one; values may wrap.

### 3.5 Shape, spacing, elevation

| Token | Value |
| --- | --- |
| Grid | 8 dp for layout rhythm, 4 dp half-step for dense content |
| Screen horizontal margin | 16 dp |
| Gap between cards | 12 dp |
| Card corner radius | 28 dp |
| Card inner padding | 16 dp |
| Icon badge | 40 dp circle, 1.5 dp ring, 20 dp icon |
| Card border | 1.5 dp |
| Elevation | none (flat); separation comes from border and surface colour |
| Minimum touch target | 48 dp |

Spacing and shape tokens are declared as `Dp` values in `:core:designsystem`, so call sites do not repeat `.dp` conversions.

### 3.6 Icons

Material Symbols (outlined, 24 px grid) as **vector drawables copied into `:core:designsystem`** (Apache 2.0). Do **not** add `material-icons-extended` (large dependency, not in the catalog). Final vector list (exactly these, no others): `ic_steps`, `ic_heart`, `ic_sleep`, `ic_weight`, `ic_flame`, `ic_exercise`, `ic_refresh`, `ic_settings`, `ic_lock`, `ic_warning`, `ic_check`, `ic_back`, `ic_arrow_forward`, `ic_check_circle`, `ic_error`, `ic_sync`, `ic_info`, `ic_chevron_right`, `ic_close`, `ic_sparkle`, `ic_arrow_upward`, `ic_arrow_downward`. A drawable is added together with the screen that uses it. Licences: Material Symbols are Apache 2.0; the vectors are copied into `:core:designsystem/src/main/res/drawable/` and `NOTICE` in that module records the licence.

### 3.7 Material 3 colour roles

Every `ColorScheme` role is assigned in both themes. A role left to the library default renders Material's baseline purple. Screens read `MaterialTheme.colorScheme` only.

| Role | Token |
| --- | --- |
| `background` / `onBackground` | `background` / `onSurface` |
| `surface`, `surfaceVariant`, `surfaceDim`, `surfaceBright`, all `surfaceContainer*` | `surface` |
| `onSurface` / `onSurfaceVariant` | `onSurface` / `onSurfaceVariant` |
| `surfaceTint` | `surface` (the design is flat, no tonal tint) |
| `outline`, `outlineVariant` | `outline` |
| `primary` / `onPrimary` | `primary` / `background` (dark), white (light) |
| `primaryContainer` / `onPrimaryContainer` | `surfaceHeroStart` / `onSurface` |
| `secondary` / `onSecondary` | same as `primary` / `onPrimary` |
| `secondaryContainer` / `onSecondaryContainer` | `outline` / `onSurface` |
| `tertiary` / `onTertiary` | `eyebrow` / `background` |
| `tertiaryContainer` / `onTertiaryContainer` | `surfaceHeroStart` / `onSurface` |
| `error`, `errorContainer` / `onError`, `onErrorContainer` | `error` / `onError` |
| `inverseSurface` / `inverseOnSurface` | the other theme's `surface` / the other theme's `onSurface` |
| `inversePrimary` | the other theme's `primary` |

- **Dynamic colour** (3.3) replaces only `primary`, `onPrimary`, `primaryContainer`, `onPrimaryContainer`, `secondary`, `onSecondary` and `inversePrimary`. It was specified but not implemented before this revision. The six type accents stay fixed.
- `warning` / `onWarning` and the type accents are not Material roles. They are exposed by the theme as extended colours.
- Extended colours follow the `darkTheme` value passed to `HmTheme`, not `isSystemInDarkTheme()` read a second time.

### 3.8 Material 3 typography and shapes

The styles of 3.4 map onto `MaterialTheme.typography`, and no role keeps the library default:

| Role | Style |
| --- | --- |
| `displayLarge`, `displayMedium`, `displaySmall` | `heroValue` |
| `headlineLarge` | `title` |
| `headlineMedium` | `cardValue` |
| `headlineSmall` | sans 24 sp, semi-bold (dialog titles) |
| `titleLarge` / `titleMedium` / `titleSmall` | sans 22 sp semi-bold / 16 sp medium / 14 sp medium |
| `bodyLarge` / `bodyMedium` / `bodySmall` | `body` / `caption` / sans 12 sp regular |
| `labelLarge` / `labelMedium` / `labelSmall` | `body` / `unit` / `cardLabel` |

`MaterialTheme.shapes`: `extraSmall` 4 dp, `small` 8 dp, `medium` 12 dp, `large` 16 dp, `extraLarge` 28 dp. Cards use `extraLarge`.

### 3.9 Shared components and screen frame

- **`HmCard`** (`:core:designsystem`) is the only card, used by the dashboard, lists and details, the steps hero included: `extraLarge` shape, 1.5 dp accent border, `surface` fill, no elevation. A clickable card uses `Card(onClick = ...)` so the ripple follows the corners; an inert card exposes no click action. Every clickable card except the steps hero shows the forward arrow, heart rate included.
- **`Scaffold` on every screen.** It provides the background and the content colour, so no text or icon can fall back to the default black on the dark background.
- **Edge-to-edge.** `MainActivity` applies no global `safeDrawingPadding`. Each screen applies the `Scaffold` insets: scrolling containers receive them as `contentPadding`, so content scrolls behind the system bars and the last item stays reachable. This includes the standalone rationale entry point.
- **Headers scroll with the content.** No pinned `TopAppBar`: at 200 % font scale it takes most of the screen.
- **No `NavigationBar` and no bottom sheets** (section 4).
- **Touch targets** are at least 48 dp, including radio rows.
- **Previews** cover light and dark with `uiMode = Configuration.UI_MODE_NIGHT_YES`; `backgroundColor` alone does not switch the theme.

## 4. Screen map and navigation

```
Onboarding (first run / permissions missing) ──► Dashboard ──► Settings
                                                    │
                                                    ├── Lists per type (steps, sleep, weight,
                                                    │   calories, exercise)
                                                    └── Details (steps day, sleep night, exercise)
```

- Start destination: **Dashboard** when onboarding is completed (`AppSettings.onboardingCompleted`) **and** at least one type is permitted; otherwise **Onboarding**. The rule is the pure function `StartDestinationPolicy.resolve` in `:core:domain` (P7-00b).
- Dashboard top bar actions: **Settings** then **Refresh**, as text buttons under the title, wrapped by a `FlowRow` so the second falls to a second line when the labels no longer fit. Back from Settings returns to Dashboard. They are not beside the title: sharing that row left the title the leftover width and at 200 % font scale it broke inside a word ("Healt / h / Mana / ger", QA-015).
- No bottom navigation in the MVP.

## 5. Dashboard

### 5.1 Layout (portrait, scrollable column)

```
┌──────────────────────────────────────┐
│ TODAY · MON 15 DEC                   │  eyebrow
│ Health Manager                       │  title (serif), full width
│ [Settings] [Refresh]                 │  top-bar actions, FlowRow under the title
│ Updated 3 h ago                      │  freshness line (+ sync indicator)
│ [banner: stale / error / degraded]   │  only when needed
│ ┌──────────────────────────────────┐ │
│ │ 🚶 STEPS                          │ │  hero card (steps)
│ │ Steps today                      │ │
│ │ 8,432 steps                      │ │
│ │ ▂▃▅▆▃▇▅  7-day bars              │ │
│ └──────────────────────────────────┘ │
│ TODAY                                │  section eyebrow
│ ┌────────────┐ ┌────────────┐        │
│ │ ♥ HEART    │ │ ☾ SLEEP    │        │
│ │ 72 bpm     │ │ 7 h 12 min │        │
│ │ avg today  │ │ last night │        │
│ └────────────┘ └────────────┘        │
│ ┌────────────┐ ┌────────────┐        │
│ │ WEIGHT     │ │ CALORIES   │        │
│ └────────────┘ └────────────┘        │
│ ┌──────────────────────────────────┐ │
│ │ EXERCISE (spans both columns)    │ │  odd count → last card full width
│ └──────────────────────────────────┘ │
└──────────────────────────────────────┘
```

Order of cards is fixed: Steps (hero), Heart rate, Sleep, Weight, Calories, Exercise (same as the reference). A type the user has not permitted still appears (permission card, 5.3).

### 5.2 Card content (one card use case per type, ADR-020)

| Card | Value | Unit | Caption | Secondary line (optional, caption style) |
| --- | --- | --- | --- | --- |
| Steps (hero) | today's total, e.g. `8,432` | `steps` | `Steps today` | 7-day bar chart drawn with Canvas, no chart dependency (charts decision: P8-02 records ADR-022 with this answer) |
| Heart rate | today's average | `bpm` | `Average today` | `48–131 bpm · Resting 58` (parts omitted when null) |
| Sleep | last night's asleep time `7 h 12 min` | none | `Last night` | `Deep 1 h 20 · REM 1 h 40`, or `No stage data`; `+ 1 nap · 40 min` when naps exist |
| Weight | latest weight `72.4` | `kg` (or `lb` per locale, ADR-016) | `Latest record` | trend line `▼ 0.3 kg vs previous` (arrow icon + text, never colour alone) |
| Calories | today's **total** `2,150` | `kcal` | `Total today` | `Active 480 kcal`; if only active exists the value is `--` (ADR-014) |
| Exercise | number of today's sessions `2` | `sessions` | `Today` | latest session `Run · 42 min` |

Numbers use the device locale's grouping (`8,432` / `8.432`).

### 5.3 States

| State | Where | Visual |
| --- | --- | --- |
| Loading (until Room's first emission only) | whole screen | Skeleton cards (static placeholder shapes), **no spinner**. Lasts milliseconds |
| Content | cards | As 5.2 |
| No data for a type | card | Value `--`, caption `No records` |
| No records today, but the period has data | card | Value `--`, caption `No records today` (`steps_no_data_today` / `Sin registros hoy`). The hero never shows the empty-state sentence over a chart that has bars |
| Zero (real) | card | Value `0`, normal caption |
| Importing (first run) | hero + affected cards | Card shows data already imported plus a line `Importing week 2 of 5` and a determinate linear progress bar in the accent colour |
| Syncing | top area | Refresh icon rotates; freshness line reads `Updating…` and keeps the previous age after it. Content untouched |
| Fresh | freshness line | `Updated 3 h ago` (`onSurfaceVariant`) |
| Stale (> 24 h) | freshness line + banner | Line in `warning` colour with `warning` icon; banner `Data is more than a day old. Open Health Connect or refresh.` |
| Never synced | freshness line | `Not synced yet` |
| Permission missing for a type | card | Card keeps its accent but shows lock icon, caption `Permission needed` and a text button `Grant access`. If cached data exists, show it and a small `Permission revoked` chip |
| Background permission missing / unavailable (degraded mode, ADR-007) | persistent banner | `Background sync is off. Data updates when you open the app.` + button `Turn on` (hidden if the feature is unavailable on the device) |
| Sync error | snackbar then banner | Short reason (no technical text): `Couldn't reach Health Connect. Showing saved data.` + `Retry` |
| Health Connect unavailable | banner | `Health Connect isn't available on this device. Showing saved data.` |

Banners stack in this priority (max two visible): error > stale > degraded mode.

A banner is a card with a leading icon, the message and an optional text button: error uses `error` / `onError` with `ic_error`, stale uses `warning` / `onWarning` with `ic_warning`, degraded mode uses `surface` with an `outline` border and `ic_info`. Lists and details use the same component.

The loading skeleton bars are filled with `outline`, so they are visible.

Lists and details render states the same way: no data shows the shared "No records" component; permission missing shows the lock row with `Grant access`, then any cached content; failure shows the error banner, then any cached content.

### 5.4 Interaction

- Pull to refresh and the round refresh button both trigger a manual sync (`SyncTrigger.MANUAL`). Both are required (accessibility: the button is the non-gesture path).
- Cards open their list (problem 5, phase 11).
- The screen never starts a sync by itself; the process-level trigger does (AGENTS rule).

### 5.5 Accessibility

- Each card is **one** semantics node (`mergeDescendants`) with a spoken summary, e.g. `Sleep. Last night 7 hours 12 minutes. Deep 1 hour 20, REM 1 hour 40.` / `Weight. No records.`
- Hero value and card values: `stateDescription` carries the unit.
- Sync state is a live region (`polite`): `Updating` then `Updated just now`; errors use `assertive`.
- Icon-only buttons have `contentDescription` (`Refresh`, `Settings`).
- Minimum 48 dp targets; layouts verified at 200 % font scale; contrast verified in both themes with the measured table of section 3.2.1.
- Animations respect the system "remove animations" setting.

## 6. Other screens (wireframe level)

### 6.1 Onboarding (4 steps, one screen each, linear)

1. **Availability.** Illustration slot + title `Health Connect is required` + body + button. Variants: update required (`Update Health Connect`), unavailable (`Not supported on this device`, terminal).
2. **Permissions.** List of the six types, each a row: type icon + name + one-line purpose + status chip (`Granted` / `Not granted`). One button `Allow access` opens the system dialog for all missing permissions; partial grants are shown row by row; the user may continue with at least one type.
3. **Why we need access (rationale / privacy).** Three short points (read only; data stays on the device; you can delete it any time) + link `Privacy policy` + `Continue`. This is also the screen Health Connect opens for the rationale intent.
4. **Background and history.** Two cards: `Keep data up to date in the background` (mandatory step, button `Allow` and a secondary `Not now` that enters degraded mode) and `Import up to 1 year of history` (optional). Then `Finish`, which triggers the first sync and opens the Dashboard in its importing state.

Layout: the content scrolls. The primary button is full width and sits at the bottom when the content is short; it scrolls with the content when it is long. Each screen has one filled button. In Permissions it is `Allow access` while something is missing and `Continue` once all is granted (`Continue` is outlined before that). In Background and history, `Finish` is the filled button, the two options are cards with tonal buttons. A granted type shows `ic_check` next to its status text.

Common: top step indicator (`1 / 4`), `Back` except on step 1, same tokens as the Dashboard.

### 6.2 Settings

Single scrolling list with section headers (eyebrow style):

| Section | Rows |
| --- | --- |
| Sync | Last sync + status per type (six rows with icon, `Synced 3 h ago` / error / `Permission needed`); `Sync now` button; `Sync frequency` (15 min / 1 h / 2 h / 4 h; default 1 h) |
| Data | `History range` (30 days … 1 year, limited to 30 days when history permission is missing); `Source priority` per type (reorderable list of the apps writing that type); `Units` (shows the regional default) |
| Access | `Granted permissions` summary; `Open Health Connect settings`; `Unlink from Health Connect` (confirmation dialog) |
| Privacy | `Privacy policy`; `Delete all local data` (confirmation dialog, destructive style) |
| About | Version, licences |

Components: every row is a `ListItem`; section headers are marked as headings; screen margins are applied as `contentPadding`. Choice rows are selectable over their full width with `Role.RadioButton` and are at least 48 dp high. Source priority uses `ic_arrow_upward` and `ic_arrow_downward` in icon buttons, keeping their current content descriptions. The revocation prompt is an `HmCard`.

Confirmation dialogs use plain language and name the consequence (`Your data in Health Connect is not affected`).

### 6.3 Detail per data type (phase 11, specified)

One list per type (steps, sleep, weight, calories, exercise, heart rate) and five detail screens (steps day, sleep night, exercise session, heart-rate day and weight entry, the last two added by questions Q4 and Q5), all in `:feature:metrics` (ADR-025, accepted in P11-01). The disabled AI analysis pill uses a `surface` fill, an `outline` border and `onSurfaceVariant` content, with no alpha. Chart legends and axis labels are spaced 8 dp from the plot. The visual language is this document's §3 tokens, **not** the mockups: header with a round back button, an uppercase eyebrow and a serif title, plus a refresh button on lists only; the per-type accent from §3.3; flat cards with the border and radius of §3.5. There is **no** 7/30/90 segmented control: each list uses one fixed window (`docs/tasks/P11.md`, question Q7).

Element by element, state by state and formula by formula, the contract is `docs/tasks/P11.md` (P11-03 chrome and states, P11-09..P11-17 and P11-19/P11-20 the screens). Where the two disagree, that file wins for layout because it was written from the mockups; this document wins for tokens, colour and type.

## 7. Copy (English default / Spanish)

| Key | English | Spanish |
| --- | --- | --- |
| `app_name` | Health Manager | Health Manager |
| `dashboard_eyebrow` | Today | Hoy |
| `section_today` | Today | Hoy |
| `steps_label` | Steps | Pasos |
| `steps_caption` | Steps today | Pasos hoy |
| `steps_unit` | steps | pasos |

`steps_unit` is owned by `:core:designsystem` (one declaration, read by `:feature:steps` and `:feature:metrics`); every other string lives in the module whose screen shows it.
| `heart_label` | Heart rate | Frecuencia cardíaca |
| `heart_caption` | Average today | Promedio hoy |
| `sleep_label` | Sleep | Sueño |
| `sleep_caption` | Last night | Anoche |
| `weight_label` | Weight | Peso |
| `weight_caption` | Latest record | Último registro |
| `calories_label` | Calories | Calorías |
| `calories_caption` | Total today | Total hoy |
| `calories_active` | Active %1$s kcal | Activas %1$s kcal |
| `exercise_label` | Exercise | Ejercicios |
| `exercise_unit` | sessions | sesiones |
| `exercise_caption` | Today | Hoy |
| `no_records` | No records | Sin registros |
| `updated_just_now` | Updated just now | Actualizado ahora mismo |
| `updated_minutes` | Updated %1$d min ago | Actualizado hace %1$d min |
| `updated_hours` | Updated %1$d h ago | Actualizado hace %1$d h |
| `updated_days` | Updated %1$d d ago | Actualizado hace %1$d d |
| `updating` | Updating… | Actualizando… |
| `not_synced` | Not synced yet | Aún sin sincronizar |
| `stale_banner` | Data is more than a day old. Refresh or open Health Connect. | Los datos tienen más de un día. Actualiza o abre Health Connect. |
| `importing_week` | Importing week %1$d of %2$d | Importando semana %1$d de %2$d |
| `permission_needed` | Permission needed | Permiso necesario |
| `grant_access` | Grant access | Conceder acceso |
| `degraded_banner` | Background sync is off. Data updates when you open the app. | La sincronización en segundo plano está desactivada. Los datos se actualizan al abrir la app. |
| `sync_error` | Couldn't reach Health Connect. Showing saved data. | No se pudo acceder a Health Connect. Mostrando datos guardados. |
| `retry` | Retry | Reintentar |
| `refresh` | Refresh | Actualizar |
| `settings` | Settings | Ajustes |

| `app_name` | Health Manager | Health Manager |
| `dashboard_title` | Health Manager | Health Manager |
| `settings_title` | Settings | Ajustes |
| `onboarding_step` | Step %1$d of %2$d | Paso %1$d de %2$d |
| `onboarding_back` | Back | Atrás |
| `onboarding_continue` | Continue | Continuar |
| `availability_title` | Health Connect is required | Se necesita Health Connect |
| `availability_update` | Update Health Connect | Actualizar Health Connect |
| `availability_update_button` | Update | Actualizar |
| `availability_unsupported` | Health Connect isn't available on this device. | Health Connect no está disponible en este dispositivo. |
| `permissions_title` | Allow access to your data | Permite el acceso a tus datos |
| `permissions_allow` | Allow access | Permitir acceso |
| `permissions_granted` | Granted | Concedido |
| `permissions_not_granted` | Not granted | No concedido |
| `permissions_partial_hint` | You can continue with at least one type. | Puedes continuar con al menos un tipo. |
| `rationale_title` | Why we need access | Por qué necesitamos acceso |
| `rationale_read_only` | Health Manager only reads data; it never writes to Health Connect. | Health Manager solo lee datos; nunca escribe en Health Connect. |
| `rationale_on_device` | Your data stays on this device. | Tus datos permanecen en este dispositivo. |
| `rationale_delete_anytime` | You can delete the local data at any time. | Puedes borrar los datos locales cuando quieras. |
| `rationale_privacy_unavailable` | Privacy policy available before release | Política de privacidad disponible antes del lanzamiento |
| `background_title` | Keep data up to date | Mantén los datos al día |
| `background_allow` | Allow | Permitir |
| `background_not_now` | Not now | Ahora no |
| `history_title` | Import up to 1 year of history | Importar hasta 1 año de historial |
| `finish` | Finish | Finalizar |
| `sync_now` | Sync now | Sincronizar ahora |
| `sync_frequency` | Sync frequency | Frecuencia de sincronización |
| `history_range` | History range | Rango de historial |
| `source_priority` | Source priority | Prioridad de fuentes |
| `units` | Units | Unidades |
| `granted_permissions` | Granted permissions | Permisos concedidos |
| `open_health_connect_settings` | Open Health Connect settings | Abrir ajustes de Health Connect |
| `unlink` | Unlink from Health Connect | Desvincular de Health Connect |
| `privacy_policy` | Privacy policy | Política de privacidad |
| `delete_all_data` | Delete all local data | Borrar todos los datos locales |
| `about` | About | Acerca de |
| `version` | Version | Versión |
| `licences` | Licences | Licencias |
| `sync_error_permission_missing` | Permission needed. Showing saved data. | Falta el permiso. Mostrando los datos guardados. |
| `sync_error_unavailable` | Health Connect isn't available. Showing saved data. | Health Connect no está disponible. Mostrando los datos guardados. |
| `sync_error_quota` | Health Connect is busy. Showing saved data. | Health Connect está ocupado. Mostrando los datos guardados. |
| `sync_error_transient` | Couldn't reach Health Connect. Showing saved data. | No se pudo acceder a Health Connect. Mostrando los datos guardados. |
| `sync_error_storage` | Couldn't save new data. Showing saved data. | No se pudieron guardar los datos nuevos. Mostrando los datos guardados. |
| `sync_error_unexpected` | Something went wrong. Showing saved data. | Algo ha ido mal. Mostrando los datos guardados. |
| `sleep_no_stages` | No stage data | Sin datos de fases |
| `sleep_deep_rem` | Deep %1$s · REM %2$s | Profundo %1$s · REM %2$s |
| `nap_one` | + 1 nap · %1$s | + 1 siesta · %1$s |
| `nap_many` | + %1$d naps · %2$s | + %1$d siestas · %2$s |
| `weight_vs_previous` | %1$s %2$s vs previous | %1$s %2$s respecto al anterior |
| `steps_accessibility_value` | Steps. Today %1$s steps. | Pasos. Hoy %1$s pasos. |
| `steps_accessibility_no_data` | Steps. No records. | Pasos. Sin registros. |
| `heart_accessibility_value` | Heart rate. Average today %1$s bpm. | Frecuencia cardíaca. Promedio hoy %1$s lpm. |
| `sleep_accessibility_value` | Sleep. Last night %1$s. | Sueño. Anoche %1$s. |
| `weight_accessibility_value` | Weight. Latest %1$s. | Peso. Último %1$s. |
| `calories_accessibility_value` | Calories. Total today %1$s kcal. | Calorías. Total hoy %1$s kcal. |
| `exercise_accessibility_value` | Exercise. Today %1$s sessions. | Ejercicios. Hoy %1$s sesiones. |
| `card_accessibility_no_data` | %1$s. No records. | %1$s. Sin registros. |
| `card_accessibility_permission` | %1$s. Permission needed. | %1$s. Permiso necesario. |
| `exercise_type_other` | Workout | Entrenamiento |
| `exercise_type_running` | Running | Correr |
| `exercise_type_walking` | Walking | Caminar |
| `exercise_type_biking` | Biking | Bicicleta |
| `exercise_type_strength` | Strength | Fuerza |
| `exercise_type_swimming` | Swimming | Natación |
| `exercise_type_yoga` | Yoga | Yoga |
| `steps_week_chart_description` | Steps, last 7 days: %1$s | Pasos, últimos 7 días: %1$s |

All Spanish strings use Peninsular Spanish. Every key above is the exact resource name used by `docs/tasks/P7.md`, `P8.md` and `P9.md`; `HmIcons` drawable names are listed in section 3.6.

## 8. Module-per-feature and this design

Architecture decision ADR-020: **one UI module per data section** (one per Health Connect data type), plus `onboarding`, `dashboard`, `settings` and `metrics`.

| Data type | Feature module | Owns |
| --- | --- | --- |
| Steps | `:feature:steps` | hero card (composable + ViewModel) |
| Heart rate | `:feature:heartrate` | card |
| Sleep | `:feature:sleep` | card |
| Weight | `:feature:weight` | card |
| Calories | `:feature:calories` | card |
| Exercise | `:feature:exercise` | card |
| (all types, phase 11) | `:feature:metrics` | the six lists and five detail screens, with routes wired in `:app` |
| Dashboard | `:feature:dashboard` | top bar, freshness line, banners, pull to refresh, grid layout **with slots** |

Composition rule: feature modules never depend on each other. `:feature:dashboard` exposes `DashboardScreen(hero: @Composable () -> Unit, cards: List<@Composable () -> Unit>)`; `:app` passes `StepsCard()` as the hero and the other five cards, in the order of section 5.1. The grid layout (two columns, last odd card spanning both) is the Dashboard's responsibility, so a card never knows its position.

Shared look-and-feel lives in `:core:designsystem` (tokens, theme, `HmCard`, `HmIconBadge`, `HmEyebrow`, `SyncStatusLine`, `HmBanner`, `HmProgress`). The accent of each type is a design-system token (`HmAccent`) keyed by a design-system enum (`:core:designsystem` depends on nothing); each type module chooses its own accent.

## 9. Responsive behaviour, artwork and motion

- **Breakpoints (phones, tablets, foldables, landscape).** Width < 600 dp: one column for the hero and a two-column card grid; width >= 600 dp: hero full width and a three-column card grid; width >= 840 dp: three-column grid with a 720 dp content max width, centred. Landscape phones use the same rules and scroll vertically; no separate landscape layout. Foldables follow the width at each moment (no fixed orientation assumption).
- **Artwork.** No illustrations or raster art: onboarding and empty states are text plus the Material Symbols vectors of section 3.6. This keeps the APK small and the visual language consistent.
- **Motion.** The loading skeleton is static (no shimmer). Content appears without a transition on its first emission. The refresh icon rotates only while a sync runs and stops immediately when it ends; with the system "remove animations" setting the rotation is disabled and only the text changes.
- **Settings navigation.** One scrolling list with the section headers of 6.2; no sub-screens in the MVP. Confirmation dialogs are Material 3 dialogs owned by the Settings screen.

## 10. Design approval

- **Status:** Approved for implementation (provisional).
- **Approved by:** David Ruiz, 2026-12-13.
- **Scope of the approval:** this provisional design, reviewed text-only (the reference screenshot is not in the repository), covering the ten decisions below. A later UI/UX specialist review produces a new version of this document and supersedes the affected ADRs; the UI is reworked at that point.
- **Decisions closed here:** contrast measured for every pair (3.2.1); dynamic colour on with fixed per-type accents (3.3); system font families with sans numerals for values (3.4); 7-day steps chart drawn with Canvas in the MVP (5.2; P8-02 records it in ADR-022); breakpoints (9); no artwork (9); no manual theme override (3.2); Material Symbols vectors (3.6); static skeleton and system-driven motion (9); single-list Settings (9, 6.2).

## 11. Material 3 alignment: implementation brief

Sections 3.7-3.9, 5.3, 6 and 9 are the target. This section recorded where `main` (commit `eae44439`) differed; **phase 13 (P13-01..P13-07, 2026-12-24) fixed every row below**, and the "Where" column names the file where the fix lives.

### 11.1 Defects fixed in phase 13

| Defect | Where it was, and where the fix lives |
| --- | --- |
| Lists and details had no `Surface` or `Scaffold`: in dark theme the back and refresh icons and unstyled texts drew black | was `MetricsScaffold.kt`, detail screens; now the `Scaffold` in `MetricsScaffold.kt` (P13-04) |
| Dynamic colour not implemented | was `HmTheme.kt`; now `HmColorRoles.withDynamic` in `HmTheme.kt` (P13-01) |
| Unassigned colour roles showed baseline purple (dialogs, snackbar, progress track, steps card, revocation prompt) | was `HmTheme.kt`; now all 48 roles in `HmColorRoles` (P13-01) |
| `hmAccent` ignored `HmTheme(darkTheme)`; several "dark" previews rendered light | was `HmTheme.kt`, previews; now `LocalHmExtendedColors` and `uiMode` previews (P13-01) |
| Skeleton bars had no fill | was `MetricsStates.kt`; now `background(MetricsTones.skeletonBar(…))` (P13-04) |
| Stale data used `error` or no colour instead of `warning` | was `MetricsScaffold.kt`, `DashboardScreen.kt`; now `MetricsTones.staleFreshness` and `DashboardBannerTone` (P13-03, P13-04) |
| Grid was always two columns; section 9 asks for three from 600 dp and a 720 dp maximum from 840 dp | was `DashboardScreen.kt`; now `DashboardGridPolicy` (P13-03) |
| Heart rate card was clickable without the arrow | was `HeartRateCard.kt`; now `HmCardHeader` draws it (P13-02) |
| Steps hero used `OutlinedCard` with a 12 dp radius | was `StepsCard.kt`; now `HmCard` (P13-02) |
| The weekly steps chart had no content description | was `StepsWeekChart.kt`; now `weekDescription` (P13-03) |

### 11.2 Work order

One commit per step, each with its tests and `@Preview`s: theme; `HmCard`; dashboard; lists and details; settings; onboarding; edge-to-edge. These are items P13-01 to P13-07 of `BACKLOG.md` (one sub-phase). Follow the delivery workflow in `AGENTS.md`.

Delivered as seven commits on one branch (2026-12-24). Two rules learned while doing it, both now enforced by tests:

- **A card's test tag is a parameter, not a modifier.** Two `testTag` modifiers on one node resolve to whichever ran first; `HmCard(tag = …)` makes the node's tag unambiguous, and the same defect is why the edge-to-edge inset is a wrapper node (`EdgeToEdgeContent`) rather than a modifier on each screen's root.
- **A colour rule is asserted as a pure value, not by capturing pixels.** A Robolectric capture comes back transparent, so a screenshot test passes whatever the colour was; `MetricsTones` and `HmColorRoles` are pure and the tests read them inside the composition.

### 11.3 Constraints

- No change to business logic, navigation routes, ViewModels or state contracts. Stateless composables may gain callback parameters wired in `:app`.
- Existing test tags and accessibility summaries are preserved.

### 11.4 Out of scope

Per-type icon badges on cards, the onboarding step indicator and a back button in Settings are not part of this pass, even where sections 3.5 and 6.1 describe them.
