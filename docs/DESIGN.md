# UI/UX design (provisional, approved for implementation)

**Status:** Approved for implementation (provisional), 2026-12-13, by David Ruiz. This document is the binding visual/UX contract for P7/P8/P9 until a UI/UX specialist replaces it: that revision produces a new version of this document (and supersedes the affected ADRs) and the UI is reworked then. No alternatives, approximations or open questions remain for this provisional pass.

- **Revision 2026-12-24 (Material 3 alignment), approved by David Ruiz.** Adds sections 3.7-3.9 and 11 and amends 3.5, 3.6, 5.3, 5.4, 6 and 7. Section 11 is the implementation brief. Numbers of earlier sections are unchanged because code and task files cite them.
- **Revision 2026-12-24 (warm visual language, ADR-029, phase 13), approved with ADR-029 accepted on 2026-12-24.** Rewrites sections 3 and 5.1-5.2, amends 6, and adds 12 (charts) and 13 (reference mapping). Sections 2 and 11 are history: their colour values and fonts are superseded. Implementation brief: `docs/tasks/P13.md`.
- **Revision 2026-12-30 (Material 3 Expressive, ADR-036, phase 18), approved with ADR-036 accepted on 2026-12-30.** Adds section 14. **Precedence: from phase 18, section 14 wins over every earlier section it differs from** (3.1-3.5, 3.7-3.9, 5.1, 5.2, 9, 12). Those sections describe the app as built before phase 18. Implementation brief: `docs/tasks/P18.md`.
- **Revision 2027-01-02 (brief and expandable AI report, ADR-045, phase 20).** Updates section 15 with a short initial summary and an expandable full report. Section 14 remains the source for visual tokens and components; detailed implementation contract: `docs/tasks/P20.md`.
- The reference screenshot is **not** in this repository. The review was **text-only** and approved by the user; nothing below reconstructs its pixels.
- Light mode is defined here from scratch (section 3.2).
- Every contrast pair below was **measured** with the WCAG 2.1 relative-luminance formula, not estimated (section 3.2.1).
- Documentation is in English (`AGENTS.md`); in-app text is English by default with Peninsular Spanish translations (ADR-021), so section 7 lists both.

## 1. Principles

1. **Cache first, never a spinner.** The screen always shows what Room holds; sync progress is a discreet indicator (AGENTS principle 5).
2. **"No data" is not "zero".** A day without records shows `--` and a "No records" caption; a real zero shows `0`. The reference screenshot shows `0 kcal` and `0 sessions` with no data; the design corrects that.
3. **Always show the age of the data** ("Updated 3 h ago") and warn visibly beyond 24 h.
4. **Errors never block.** A banner or snackbar explains the problem; content stays visible.
5. **Calm, warm look** (cream canvas in light, warm near-black in dark) with one accent colour per data type. Colour is never the only carrier of meaning (icon and text always accompany it).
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

> **Phase 18:** where this section differs from [section 14](#14-material-3-expressive-adr-036), section 14 wins.

### 3.1 Colour tokens, dark theme

| Token | Hex | Use |
| --- | --- | --- |
| `background` | `#141210` | Screen |
| `surface` | `#1F1C19` | Cards, round buttons |
| `surfaceHeroStart` | `#2C2619` | Container tint (`primaryContainer` fallback) |
| `outline` | `#3A352F` | Neutral card borders, dividers, gridlines |
| `onSurface` | `#F4F0EA` | Titles, values |
| `onSurfaceVariant` | `#B5ADA3` | Captions, units, axis labels |
| `eyebrow` | `#D9B26F` | Gold eyebrows, cumulative line |
| `primary` | `#D9B26F` | Static fallback only (3.3) |
| `warning` | `#FBBF24` | Stale-data banner icon and text |
| `onWarning` | `#3B2A00` | Text/icons on a `warning` fill |
| `error` | `#F2B8B5` | Error banner fill |
| `onError` | `#601410` | Text/icons on `error` |

### 3.2 Colour tokens, light theme

| Token | Hex | Use |
| --- | --- | --- |
| `background` | `#F7F3ED` | Screen (cream) |
| `surface` | `#FFFFFF` | Cards, round buttons |
| `surfaceHeroStart` | `#F1EADB` | Container tint (`primaryContainer` fallback) |
| `outline` | `#E9E2D8` | Neutral card borders, dividers, gridlines |
| `onSurface` | `#1C1917` | Titles, values |
| `onSurfaceVariant` | `#655E56` | Captions, units, axis labels |
| `eyebrow` | `#7A5F1C` | Gold eyebrows, cumulative line |
| `primary` | `#7A5F1C` | Static fallback only (3.3) |
| `warning` | `#8A5300` | Stale-data banner icon and text |
| `onWarning` | `#FFFFFF` | Text/icons on a `warning` fill |
| `error` | `#B3261E` | Error banner fill |
| `onError` | `#FFFFFF` | Text/icons on `error` |

Both themes follow the system setting (ADR-021); there is no in-app override.

### 3.2.1 Measured contrast (WCAG 2.1, 2026-12-24)

Body text needs >= 4.5:1; large text and graphical objects >= 3:1.

| Foreground on background | Light | Dark |
| --- | --- | --- |
| `onSurface` on `background` / `surface` | 15.82 / 17.49 | 16.46 / 14.94 |
| `onSurfaceVariant` on `background` / `surface` | 5.78 / 6.39 | 8.43 / 7.65 |
| `eyebrow` on `background` / `surface` | 5.46 / 6.03 | 9.39 / 8.52 |
| `warning` on `background` / `surface` | 5.73 / 6.33 | 11.19 / 10.16 |
| `onWarning` on `warning` | 6.33 | 8.29 |
| `onError` on `error` | 6.54 | 7.66 |
| `onPrimary` on static `primary` | 6.03 | 9.39 |
| `onSurface` / `onSurfaceVariant` on `surfaceHeroStart` | 14.60 / 5.33 | 13.23 / 6.77 |
| steps accent on `surface` / hero wash | 5.93 / 5.28 | 7.92 / 6.92 |
| heart accent on `surface` / hero wash | 5.74 / 5.04 | 6.13 / 5.47 |
| sleep accent on `surface` / hero wash | 6.29 / 5.58 | 6.96 / 6.13 |
| weight accent on `surface` / hero wash | 5.48 / 4.90 | 8.82 / 7.62 |
| calories accent on `surface` / hero wash | 5.56 / 4.97 | 10.16 / 8.60 |
| exercise accent on `surface` / hero wash | 6.04 / 5.31 | 6.40 / 5.69 |
| stage awake / REM / light / deep on `surface` | 3.23 / 4.39 / 6.21 / 10.61 | 12.31 / 8.65 / 5.85 / 3.64 |

Borders and gridlines are decorative and are not measured.

### 3.3 Accent colours per data type

| Type | Icon (Material Symbols, outlined) | Dark accent | Light accent |
| --- | --- | --- | --- |
| Steps | `directions_walk` | `#38BDF8` | `#0369A1` |
| Heart rate | `favorite` | `#F87171` | `#C81E1E` |
| Sleep | `bedtime` | `#9C9DFA` | `#4F46E5` |
| Weight | `scale` | `#34D399` | `#047857` |
| Calories | `local_fire_department` | `#FBBF24` | `#A94E08` |
| Exercise | `fitness_center` | `#F472B6` | `#BE185D` |

Sleep stages are four shades of the sleep hue, never other types' accents:

| Stage | Dark | Light |
| --- | --- | --- |
| Awake | `#DAD8FF` | `#8A84E4` |
| REM | `#B4B2FC` | `#7069E0` |
| Light | `#8E8CF7` | `#544CD6` |
| Deep | `#6A64E0` | `#332AA0` |

Derived colours (both themes):

- **Accent card border:** accent at 30 % alpha.
- **Icon badge:** fill accent at 16 % (dark) / 10 % (light), ring accent at 45 %.
- **Hero wash:** linear gradient, top-left `surface` to bottom-right accent composited at 8 % over `surface`.

Dynamic colour stays **on** (ADR-021, ADR-029). minSdk is 34, so on every supported device the wallpaper drives the `primary` family (buttons, progress bars, selection). Everything in the tables above, the gold `eyebrow` included, is fixed. The static `primary` is what previews and tests show.

### 3.4 Typography

| Style | Font | Size / weight | Notes |
| --- | --- | --- | --- |
| `eyebrow` | sans | 11 sp, semi-bold, +1.2 sp | UPPERCASE, colour `eyebrow` or an accent |
| `title` | serif | 30 sp, bold | screen title |
| `heroValue` | serif | 44 sp, bold | `lnum, tnum` |
| `cardValue` | serif | 28 sp, bold | `lnum, tnum`; dashboard cards, peak cards |
| `listValue` | sans | 20 sp, bold | `tnum`; headline of a list row (new) |
| `statValue` | sans | 16 sp, bold | `tnum`; statistics and label/value rows (new) |
| `unit` | sans | 14 sp, medium | accent colour in cards, `onSurfaceVariant` in the hero |
| `cardLabel` | sans | 11 sp, semi-bold, +0.8 sp | UPPERCASE, `onSurfaceVariant` |
| `rowLabel` | sans | 13 sp, semi-bold | accent colour, sentence case (new) |
| `caption` | sans | 13 sp, regular | `onSurfaceVariant` |
| `body` | sans | 16 sp, regular | settings and onboarding |

System font families only: `FontFamily.Serif` and `FontFamily.SansSerif`; no font file is bundled. All sizes are `sp` and survive **200 % font scale**: minimum heights, never fixed ones; text may wrap. P13-08 checks that the serif zero cannot be read as "o".

### 3.5 Shape, spacing, elevation

| Token | Value |
| --- | --- |
| Grid | 8 dp rhythm, 4 dp half-step |
| Screen horizontal margin | 20 dp |
| Gap between cards | 12 dp (lists and grid); 16 dp between detail sections |
| Card corner radius | 24 dp |
| Card inner padding | 18 dp |
| Card border | 1 dp |
| Elevation | none |
| Icon badge | 40 dp circle, 1 dp ring, 20 dp icon |
| Round icon button | 48 dp circle, `surface` fill, 1 dp `outline`, 20 dp icon |
| Minimum touch target | 48 dp |
| Chart heights | week strip 64 dp; hourly 200 dp; trend 160 dp; labeled bars 170 dp |

Tokens are `Dp` values in `:core:designsystem`.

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
| `primary` / `onPrimary` | `primary` / `background` (dark), white (light); replaced by dynamic colour on devices |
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

`MaterialTheme.shapes`: `extraSmall` 4 dp, `small` 8 dp, `medium` 12 dp, `large` 16 dp, `extraLarge` 24 dp. Cards use `extraLarge`. `listValue`, `statValue` and `rowLabel` have no Material role; they are read from `HmType`.

### 3.9 Shared components and screen frame

> **Phase 18:** where this section differs from [section 14](#14-material-3-expressive-adr-036), section 14 wins.

- **`HmScreenHeader`**: optional round back button, gold eyebrow, serif title on its own full-width row, round action buttons. Used by the dashboard, lists, details and Settings.
- **`HmHeroCard`**: the hero wash and accent border. Used by the dashboard steps card and the hero of each detail screen.
- **`HmCard`** (`:core:designsystem`) is the card under all of these: `extraLarge` shape, 1 dp border, `surface` fill, no elevation. The border is the **accent** on the dashboard and on heroes, and **neutral** (`outline`) on lists, detail sections and Settings. A clickable card uses `Card(onClick = ...)` so the ripple follows the corners; an inert card exposes no click action. Every clickable dashboard card except the steps hero shows the forward arrow; a clickable list row shows a chevron.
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

> **Phase 18:** where this section differs from [section 14](#14-material-3-expressive-adr-036), section 14 wins.

```
┌──────────────────────────────────────┐
│ MY HEALTH TODAY            (⚙) (↻)   │  eyebrow + round buttons
│ Health Manager                       │  title (serif), own row
│ Updated 3 h ago                      │  freshness line
│ [banner: stale / error / degraded]   │  only when needed
│ ┌ hero: wash + accent border ──────┐ │
│ │ STEPS                            │ │
│ │ Steps today                      │ │
│ │ 8,432 steps                      │ │
│ │ ▂▃▅▆▃▇▅  7-day bars              │ │
│ └──────────────────────────────────┘ │
│ YOUR DATA                            │  section eyebrow
│ ┌────────────┐ ┌────────────┐        │
│ │ (♥)      → │ │ (☾)      → │        │  icon badge, arrow
│ │ HEART RATE │ │ SLEEP      │        │
│ │ 72 bpm     │ │ 7 h 12 min │        │  serif value + accent unit
│ │ caption    │ │ caption    │        │
│ └────────────┘ └────────────┘        │
│  Weight · Calories · Exercise (wide) │
└──────────────────────────────────────┘
```

Order of cards is fixed: Steps (hero), Heart rate, Sleep, Weight, Calories, Exercise. A type the user has not permitted still appears (5.3). Column rules are in section 9; an odd last card spans the row.

### 5.2 Card content (one card use case per type, ADR-020)

> **Phase 18:** where this section differs from [section 14](#14-material-3-expressive-adr-036), section 14 wins.

| Card | Value | Unit | Caption | Secondary line (optional, caption style) |
| --- | --- | --- | --- | --- |
| Steps (hero) | today's total, e.g. `8,432` | `steps` | `Steps today` | 7-day bar chart drawn with Canvas, no chart dependency (ADR-029 point 4 supersedes ADR-022: every chart is `Canvas`) |
| Heart rate | today's average | `bpm` | `Average today` | `48–131 bpm · Resting 58` (parts omitted when null) |
| Sleep | last night's asleep time `7 h 12 min` | none | `Last night` | `Deep 1 h 20 · REM 1 h 40`, or `No stage data`; `+ 1 nap · 40 min` when naps exist |
| Weight | latest weight `72.4` | `kg` (or `lb` per locale, ADR-016) | `Latest record` | trend line `▼ 0.3 kg vs previous` (arrow icon + text, never colour alone) |
| Calories | today's **total** `2,150` | `kcal` | `Total today` | `Active 480 kcal`; if only active exists the value is `--` (ADR-014) |
| Exercise | number of today's sessions `2` | `sessions` | `Today` | latest session `Run · 42 min` |

Numbers use the device locale's grouping (`8,432` / `8.432`).

**Anatomy.** Grid card: row with `HmIconBadge` and the arrow; `cardLabel`; `cardValue` with the unit inline on the same baseline in the accent colour; caption; secondary line. Hero: accent `cardLabel`, caption, `heroValue` with the unit inline in `onSurfaceVariant`, week strip. Week strip: 6 dp rounded tops, today at full accent and other days at 30 %, day labels below.

### 5.3 States

| State | Where | Visual |
| --- | --- | --- |
| Loading (until Room's first emission only) | whole screen | Skeleton cards (static placeholder shapes), **no spinner**. Lasts milliseconds |
| Content | cards | As 5.2 |
| No data for a type | card | Value `--`, caption `No records` |
| No records today, but the period has data | card | Value `--`, caption `No records today` (`steps_no_data_today` / `Sin registros hoy`). The hero never shows the empty-state sentence over a chart that has bars |
| Zero (real) | card | Value `0`, normal caption |
| Importing (first run) | hero + affected cards | A card with saved data shows it unchanged while the import runs behind it. Only a card with nothing saved yet shows the line `Importing week 2 of 5` and a determinate linear progress bar in the accent colour |
| Syncing | top area | When cached Room data for the surface has a successful sync timestamp less than 7 elapsed days old (strict: exactly 7 days is stale), and the run was not started by the user, show no running indicator, rotating refresh icon, `Updating…` copy, progress semantics or live announcement. Otherwise keep the existing running visuals; missing cache or missing timestamp also keep them. A sync the user starts from any control (dashboard refresh button and pull to refresh, the error banner's Retry, a list or detail refresh/retry, Settings `Sync now`) is **always** shown, also when it joins an automatic run (`SyncStatus.Running.userRequested`, P17-02); the flag is process-wide. The dashboard is one surface over its permitted types and is quiet only when all of them are recent, using the oldest success. Implemented once in `QuietRefreshPolicy` (`:core:domain`) and read by the dashboard header, the six list routes and the five detail screens' shared progress line. Content stays usable and navigation is never blocked. Phase 17 defines the exact cache and boundary.
| Fresh | freshness line | `Updated 3 h ago` (`onSurfaceVariant`). The age is that of the permitted type whose last successful sync is oldest. |
| Stale (> 24 h) | freshness line + banner | Line in `warning` colour with `warning` icon; banner `Data is more than a day old. Open Health Connect or refresh.` |
| Never synced | freshness line | `Not synced yet` |
| Not synced | card, list, detail | One centred line `Not synced yet` (`metrics_not_synced` / `Aún sin sincronizar`, tag `metrics.not_synced`). Distinct from `No records`: the type has never run |
| Failed, nothing saved | card, list, detail | Card caption `Couldn't update.`; list and detail `metrics_error_title_no_data` plus the reason and `Retry` (hidden for a missing grant) |
| Failed, cached data on screen | card, list, detail | The cached content, plus `Couldn't update. Showing saved data.` and the reason, with `Retry` |
| Permission missing for a type | card | Card keeps its accent but shows lock icon, caption `Permission needed` and a text button `Grant access`. If cached data exists, show it and a small `Permission revoked` chip |
| Background permission missing / unavailable (degraded mode, ADR-007) | fixed line under the freshness line (tag `dashboard.degraded`) | `Background sync is off. Data updates when you open the app.` (`degraded_line`) + button `Turn on` (tag `dashboard.degraded_action`, shown only when the permission is missing). Never a banner: it stays visible with an error and a stale banner on screen |
| Sync error | snackbar then banner | Short reason (no technical text): `Couldn't reach Health Connect. Showing saved data.` + `Retry` |
| Health Connect unavailable | banner | `Health Connect isn't available on this device. Showing saved data.` |

Banners stack in this priority (max two visible): error > stale. The degraded notice is not in this list: it is the fixed line above.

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

Visuals (phase 13): tokens of section 3; titles in the serif `title` style; permission rows lead with `HmIconBadge` in the type accent; the two background and history cards use the neutral border.

Layout: the content scrolls. The primary button is full width and sits at the bottom when the content is short; it scrolls with the content when it is long. Each screen has one filled button. In Permissions it is `Allow access` while something is missing and `Continue` once all is granted (`Continue` is outlined before that). In Background and history, `Finish` is the filled button, the two options are cards with tonal buttons. A granted type shows `ic_check` next to its status text.

Common: top step indicator (`1 / 4`), `Back` except on step 1, same tokens as the Dashboard.

### 6.2 Settings

Single scrolling list under an `HmScreenHeader` with a back button. Each section is a gold eyebrow followed by one neutral-border card holding its rows:

| Section | Rows |
| --- | --- |
| Sync | Last sync + status per type (six rows with icon, `Synced 3 h ago` / error / `Permission needed`); `Sync now` button; `Sync frequency` (15 min / 1 h / 2 h / 4 h; default 1 h) | The rows say `Syncing…` only for a run the surface shows: a user-requested run always, an automatic one only while that type's cache is at least seven days old. `Sync now` is disabled only while a run the user started is in flight; during an automatic run the policy hides it stays enabled, and a tap joins that run and makes it visible (P17-02).
| Data | `Source priority` per type (reorderable list of the apps writing that type); `Units` (shows the regional default) |
| Access | `Granted permissions` summary; `Open Health Connect settings`; `Unlink from Health Connect` (confirmation dialog) |
| Privacy | `Privacy policy`; `Delete all local data` (confirmation dialog, destructive style) |
| About | Version, licences |

Components: every row is a `ListItem`; section headers are marked as headings; screen margins are applied as `contentPadding`. Choice rows are selectable over their full width with `Role.RadioButton` and are at least 48 dp high. Source priority uses `ic_arrow_upward` and `ic_arrow_downward` in icon buttons, keeping their current content descriptions. The revocation prompt is an `HmCard`.

Confirmation dialogs use plain language and name the consequence (`Your data in Health Connect is not affected`).

### 6.3 Lists and detail screens

Six lists (steps, sleep, weight, calories, exercise, heart rate) and five details (steps day, sleep night, exercise session, heart-rate day, weight entry), each in its type's module (ADR-034; supersedes ADR-025), with the shared chrome in `:core:ui`. There is **no** range selector: every list covers **30 days** (today plus the 30 previous local days) or the depth that type already holds, and opening a list imports nothing (ADR-032). The depth grows from the list footer. While that type imports, the frame shows the caption `metrics_history_importing` (`Loading history: 3 of 53 weeks` / `Cargando el historial: 3 de 53 semanas`) under the header, and nothing when the type is not importing. Data rules come from `docs/tasks/P11.md`; layout, colour, type and copy come from this document and `docs/tasks/P13.md`, which win over P11 where they differ.

**Frame.** `HmScreenHeader`: round back button; on lists a round refresh button. Lists: eyebrow `Telemetry and metrics`. Details: eyebrow = the long date of the item. The header scrolls with the content. The dashboard, the lists and the details carry the AI pill at the bottom end (ADR-039): `ai_analysis` on the dashboard and lists, `ai_ask` on details. Each one opens the report about its own screen (P19-17). Scrolling content reserves its height, and on the dashboard the snackbar sits above it.

**List row** (neutral card): a column with `rowLabel` in the accent, `listValue` headline, optional caption line, caption timestamp; a chevron centred at the end when the row opens something.

| List | Above the rows | `rowLabel` | Headline | Caption lines | Chevron |
| --- | --- | --- | --- | --- | --- |
| Steps | caption `Days with data: N` (no card) | `Today` / `Yesterday` / weekday and date | `8,432 steps` | numeric date | yes |
| Sleep | chart card: title, 7-night labeled bars, then `Average` and `Best` `HmStat`s | `Sleep session` / `Nap` | duration | start → end | yes |
| Weight | chart card: title, trend chart (fill, dashed latest), then Current, Min, Max, Change `HmStat`s in a `FlowRow` | `Weight entry` | value with unit | date and time | yes |
| Calories | nothing | `Total` or `Active` title (as P11-17) | main figure or `--` | secondary figure; hour range | no |
| Exercise | nothing | `Recorded activity` | type name | title when it adds something; start → end | yes |
| Heart rate | nothing | day label | average with `bpm`, or `--` | range and resting; sample count | yes |

**List footer.** A centred, full-width item after the last row, drawn only while the list has content or no rows at all (not while it is `Loading`, `Failed` or `PermissionMissing`). Four states, one per value of `LoadOlderState`:

| State | Drawing |
| --- | --- |
| `HIDDEN` | Nothing. The last row is the end of the list |
| `NEEDS_ACCESS` | Outlined button `Load more`; pressing it opens the history permission dialog |
| `AVAILABLE` | Tonal button `Load more`; pressing it loads the next depth for that type and becomes `LOADING` |
| `LOADING` | `CircularProgressIndicator` centred in the button's place, content description `Loading older data` |

The footer stays at the bottom: new rows are inserted above it and Compose keeps the visible row in place, so the list does not jump. No snackbar or dialog reports a failed load; the footer returns to `AVAILABLE`. Test tags: `metrics.older.access`, `metrics.older.button`, `metrics.older.spinner`.

**Details.** Sections are separated by 16 dp; section titles are gold `eyebrow` headings inside neutral cards.

| Detail | Title | Sections, top to bottom |
| --- | --- | --- |
| Steps day | `Steps details` | hero (accent label `Steps`, total with unit); card `Distribution by hour` with the hourly chart and `HmLegend` (per hour, cumulative, total); two peak cards side by side (`Peak hour`, `Peak steps`), stacked when they do not fit |
| Sleep night | `Sleep stages` | hero (label, `HH:mm - HH:mm`, duration); card: `Stage proportion` bar (20 dp, 2 dp gaps), `Night progression` (four labelled lanes); card `Breakdown` (swatch, name, duration in `statValue`, percent); heart-rate card. No stages: one line replaces the two cards |
| Exercise session | `Exercise details` | unboxed block (type in `cardValue`, time range); card `Summary` (label left, value right); heart-rate card; card `Origin` |
| Heart-rate day | `Heart rate day` | hero (average, range, samples, resting); heart-rate card |
| Weight entry | `Weight entry` | hero (value, unit, signed change); trend card (dashed line at this entry); card of label/value rows |

**Heart-rate card** (shared): gold title `Heart rate`, trend chart without fill, `Min`, `Average`, `Max` `HmStat`s aligned start, centre, end. A label/value row wraps the value under the label when both do not fit.

## 7. Copy (English default / Spanish)

| Key | English | Spanish |
| --- | --- | --- |
| `app_name` | Health Manager | Health Manager |
| `dashboard_eyebrow` | My health today | Mi salud hoy |
| `dashboard_cards` | Your data | Tus datos |
| `steps_label` | Steps | Pasos |
| `steps_caption` | Steps today | Pasos hoy |
| `steps_unit` | steps | pasos |

`steps_unit` is owned by `:core:designsystem` (one declaration, read by `:feature:steps` and the shared cards); every other string lives in the module whose screen shows it, and a string two or more type modules use lives in `:core:ui`.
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
| `metrics_load_older` | Load more | Cargar más |
| `metrics_load_older_access` | Allow history access to load more | Permitir el historial para cargar más |
| `metrics_load_older_loading` | Loading older data | Cargando datos anteriores |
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

Strings added or removed by phase 13 are listed, with their exact text, in `docs/tasks/P13.md` (P13-04 to P13-06).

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
| (each type) | the type's own module | its list and detail screen, with routes wired in `:app` (ADR-034) |
| Dashboard | `:feature:dashboard` | top bar, freshness line, banners, pull to refresh, grid layout **with slots** |

Composition rule: feature modules never depend on each other. `:feature:dashboard` exposes `DashboardScreen(hero: @Composable () -> Unit, cards: List<@Composable () -> Unit>)`; `:app` passes `StepsCard()` as the hero and the other five cards, in the order of section 5.1. Each card's state comes from its own ViewModel in its type module (ADR-034), obtained with `hiltViewModel()`; `:app` only collects the six and fills the slots. The grid layout (two columns, last odd card spanning both) is the Dashboard's responsibility, so a card never knows its position.

Shared look-and-feel lives in `:core:designsystem` (tokens, theme, `HmCard`, `HmIconBadge`, `HmEyebrow`, `SyncStatusLine`, `HmBanner`, `HmProgress`). The accent of each type is a design-system token (`HmAccent`) keyed by a design-system enum (`:core:designsystem` depends on nothing); each type module chooses its own accent.

## 9. Responsive behaviour, artwork and motion

> **Phase 18:** where this section differs from [section 14](#14-material-3-expressive-adr-036), section 14 wins.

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

Sections 3.7-3.9, 5.3, 6 and 9 are the target. This section recorded where `main` (commit `eae44439`) differed; **phase 12 (P12-01..P12-07, 2026-12-24) fixed every row below**, and the "Where" column names the file where the fix lives.

### 11.1 Defects fixed in phase 12

| Defect | Where it was, and where the fix lives |
| --- | --- |
| Lists and details had no `Surface` or `Scaffold`: in dark theme the back and refresh icons and unstyled texts drew black | was `MetricsScaffold.kt`, detail screens; now the `Scaffold` in `MetricsScaffold.kt` (P12-04) |
| Dynamic colour not implemented | was `HmTheme.kt`; now `HmColorRoles.withDynamic` in `HmTheme.kt` (P12-01) |
| Unassigned colour roles showed baseline purple (dialogs, snackbar, progress track, steps card, revocation prompt) | was `HmTheme.kt`; now all 48 roles in `HmColorRoles` (P12-01) |
| `hmAccent` ignored `HmTheme(darkTheme)`; several "dark" previews rendered light | was `HmTheme.kt`, previews; now `LocalHmExtendedColors` and `uiMode` previews (P12-01) |
| Skeleton bars had no fill | was `MetricsStates.kt`; now `background(MetricsTones.skeletonBar(…))` (P12-04) |
| Stale data used `error` or no colour instead of `warning` | was `MetricsScaffold.kt`, `DashboardScreen.kt`; now `MetricsTones.staleFreshness` and `DashboardBannerTone` (P12-03, P12-04) |
| Grid was always two columns; section 9 asks for three from 600 dp and a 720 dp maximum from 840 dp | was `DashboardScreen.kt`; now `DashboardGridPolicy` (P12-03) |
| Heart rate card was clickable without the arrow | was `HeartRateCard.kt`; now `HmCardHeader` draws it (P12-02) |
| Steps hero used `OutlinedCard` with a 12 dp radius | was `StepsCard.kt`; now `HmCard` (P12-02) |
| The weekly steps chart had no content description | was `StepsWeekChart.kt`; now `weekDescription` (P12-03), and the strip draws rounded tops with the other days at 30 % (P13-04) |

### 11.2 Work order

One commit per step, each with its tests and `@Preview`s: theme; `HmCard`; dashboard; lists and details; settings; onboarding; edge-to-edge. These are items P12-01 to P12-07 of `BACKLOG.md` (one sub-phase). Follow the delivery workflow in `AGENTS.md`.

Delivered as seven commits on one branch (2026-12-24). Two rules learned while doing it, both now enforced by tests:

- **A card's test tag is a parameter, not a modifier.** Two `testTag` modifiers on one node resolve to whichever ran first; `HmCard(tag = …)` makes the node's tag unambiguous, and the same defect is why the edge-to-edge inset is a wrapper node (`EdgeToEdgeContent`) rather than a modifier on each screen's root.
- **A colour rule is asserted as a pure value, not by capturing pixels.** A Robolectric capture comes back transparent, so a screenshot test passes whatever the colour was; `MetricsTones` and `HmColorRoles` are pure and the tests read them inside the composition.

### 11.3 Constraints

- No change to business logic, navigation routes, ViewModels or state contracts. Stateless composables may gain callback parameters wired in `:app`.
- Existing test tags and accessibility summaries are preserved.

### 11.4 Out of scope

Per-type icon badges on cards, the onboarding step indicator and a back button in Settings were out of scope for **phase 12** only. Phase 13 delivered the badges (P13-02, P13-04) and Settings' back button (P13-07); the onboarding step indicator is still not built, because P13 does not name it.

## 12. Charts

> **Phase 18:** where this section differs from [section 14](#14-material-3-expressive-adr-036), section 14 wins.

All charts are drawn with `Canvas`; no chart dependency is added. Common rules:

- Height from 3.5; full card width. Labels are `caption` text measured and drawn with the current font scale, `onSurfaceVariant`, 8 dp from the plot.
- **No data is not zero:** a missing bar draws nothing, a real zero draws a 1 px stub, a missing point breaks the line.
- Each chart is one semantics node with a spoken description that carries its figures.
- Colour is never the only carrier: series are named in a legend or by labels.
- No animation and no touch interaction.

| Chart | Where | Marks |
| --- | --- | --- |
| Week strip | dashboard hero | 7 bars, 6 dp rounded tops; today full accent, others 30 % |
| Hourly | steps day | one bar per hour bucket placed **by local hour** on a 24-slot axis (a repeated DST hour shares its slot), 56 % of the slot, 3 dp rounded tops, accent; cumulative line 2 dp in `eyebrow`, scaled so the day total is the top; 1 dp dashed line at the top in `outline`; x labels `0h 6h 12h 18h 24h` |
| Labeled bars | sleep list | 7 slots, one per wake date; bar 26 dp at most, 6 dp rounded tops; value above (`8.6h`), weekday below; value labels are all hidden if any is wider than its slot |
| Trend | weight list and detail | 3 gridlines with min, mid, max labels; line 2 dp with 3 dp dots; vertical fill from accent at 22 % to transparent (list only); dashed line in the accent at 35 %; first and last date below |
| Heart rate | sleep, exercise and heart-rate details | 3 gridlines with labels; line 1.5 dp, no dots, gaps kept; start and end time below |
| Proportion bar | sleep detail | one segment per stage present, stage colours |
| Progression | sleep detail | one labelled lane per stage, blocks 8 dp high, stage colours |

## 13. Reference mapping (ADR-029)

The owner's reference (screen captures and a Google Stitch export) guides the look. It is not in the repository and is not a source of truth.

| Reference | This design | Why |
| --- | --- | --- |
| Cream canvas, white cards, gold, per-type colours, serif titles and figures | Adopted, contrast corrected | the requested look; its gold and muted grey were below AA |
| Playfair Display, Hanken Grotesk | System serif and sans | owner, 2026-12-24 |
| Fixed gold buttons, light theme only | Dynamic colour kept; dark theme derived | owner; ADR-021 |
| Gold "AI" floating button | A pill in the primary colour that opens the report, on the dashboard, lists and details | ADR-039; it was a disabled neutral pill while AI was post-MVP (Q8) |
| `Mi Salud Hoy` three times; unit written twice | Once | section 2; Q13 |
| Dashboard averages, all-time session count, active calories | Today, last night, total calories | Q12, ADR-014 |
| 44 dp buttons; back button beside the title | 48 dp; title on its own row | 3.9; 200 % font scale (QA-015) |
| Progress line under list headers | Only while importing | it is a state, not decoration |
| Raw package name as origin | App label | P11-14 |
| Calories per record | Per clock hour | P11-17 |
| Hard-coded strings and colours, `Icons.Rounded` | Resources, tokens, vendored vectors | ADR-021; section 3.6 |

## 14. Material 3 Expressive (ADR-036)

This section is the complete list of values for phase 18. **Implementers use these values and no others.** A value
that is missing here is not to be guessed: stop and ask the owner. Anything this section does not mention keeps
what sections 1-13 say (copy, states, accessibility, routes, data rules).

### 14.1 Colour

The palette, the gold eyebrow, the type accents (3.3), the stage colours (3.3), dynamic colour and the extended
`warning` colours do not change. What changes is that surfaces get **four tones**, so hierarchy is carried by
tone instead of by borders.

| Token (`HmLightColors` / `HmDarkColors`) | Light | Dark | Used by |
| --- | --- | --- | --- |
| `background` (the screen) | `#F3ECE1` | `#141210` | every screen; window background |
| `card` (replaces the token named `surface`) | `#FFFCF8` | `#211E1A` | cards, hero base, list rows, AI pill, skeleton cards |
| `inner` (new) | `#F6F0E6` | `#2B2722` | a tinted area inside a card; the "Not granted" chip |
| `control` (new) | `#F1E9DC` | `#37322B` | round icon buttons, tonal buttons, dialogs |

`outline`, `onSurface`, `onSurfaceVariant`, `eyebrow`, `primary`, `surfaceHeroStart`, `warning`, `onWarning`,
`error`, `onError` keep the values of 3.1 and 3.2.

**`ColorScheme` roles** (replaces the surface rows of 3.7; rows not listed here keep 3.7):

| Role | Token |
| --- | --- |
| `background`, `surface`, `surfaceDim`, `surfaceTint` | `background` |
| `surfaceBright`, `surfaceContainerLowest`, `surfaceContainerLow` | `card` |
| `surfaceContainer`, `surfaceVariant` | `inner` |
| `surfaceContainerHigh`, `surfaceContainerHighest` | `control` |
| `secondaryContainer` / `onSecondaryContainer` | `control` / `onSurface` |
| `inverseSurface` / `inverseOnSurface` | the other theme's `card` / the other theme's `onSurface` |

Code reads a card's fill from `colorScheme.surfaceContainerLow`, **never** from `colorScheme.surface` (which is
now the screen).

**Window background.** `app/src/main/res/values/colors.xml` `window_background` = `#F3ECE1` and
`app/src/main/res/values-night/colors.xml` = `#141210`. They still hold the pre-ADR-029 values (`#F6F5F1`,
`#0A0B12`), which would show behind a fading screen.

**Composites** (accent or colour drawn with alpha over `card`):

| Composite | Light | Dark |
| --- | --- | --- |
| Hero gradient, top-left to bottom-right | accent 12 % → accent 6 % | accent 12 % → accent 6 % |
| Icon badge fill | accent 14 % | accent 14 % |
| "Granted" chip fill | weight accent 10 % | weight accent 16 % |
| Week strip, days that are not today | accent 30 % | accent 30 % |

**Measured contrast** (WCAG 2.1 relative luminance, computed 2026-12-30). Text needs >= 4.5:1; icons, bars and
other graphics >= 3:1. Ratios are on `background` / `card` / `inner` / `control`.

| Foreground | Light | Dark |
| --- | --- | --- |
| `onSurface` | 14.90 / 17.10 / 15.43 / 14.51 | 16.46 / 14.62 / 13.06 / 11.19 |
| `onSurfaceVariant` | 5.44 / 6.24 / 5.63 / 5.30 | 8.43 / 7.49 / 6.69 / 5.73 |
| `eyebrow`, static `primary` | 5.14 / 5.90 / 5.32 / 5.01 | 9.39 / 8.34 / 7.45 / 6.38 |
| `warning` | 5.39 / 6.19 / 5.58 / 5.25 | 11.19 / 9.94 / 8.88 / 7.61 |
| `error` as text | 5.57 / 6.39 / 5.77 / 5.43 | 10.94 / 9.72 / 8.69 / 7.44 |
| steps | 5.06 / 5.80 / 5.23 / 4.92 | 8.72 / 7.75 / 6.92 / 5.93 |
| heart rate | 4.89 / 5.61 / 5.06 / 4.76 | 6.76 / 6.00 / 5.36 / 4.59 |
| sleep | 5.36 / 6.15 / 5.55 / 5.22 | 7.67 / 6.81 / 6.09 / 5.21 |
| weight | 4.67 / 5.36 / 4.84 / 4.55 | 9.72 / 8.63 / 7.71 / 6.61 |
| calories | 4.73 / 5.43 / 4.90 / 4.61 | 11.19 / 9.94 / 8.88 / 7.61 |
| exercise | 5.15 / 5.90 / 5.33 / 5.01 | 7.06 / 6.27 / 5.60 / 4.80 |

| Accent on its composite | Light: hero 12 % (text) / badge 14 % (icon) | Dark: hero / badge |
| --- | --- | --- |
| steps | 4.87 / 4.72 | 6.26 / 6.01 |
| heart rate | 4.61 / 4.46 | 5.02 / 4.85 |
| sleep | 5.14 / 4.98 | 5.54 / 5.33 |
| weight | 4.53 / 4.40 | 6.87 / 6.57 |
| calories | 4.59 / 4.46 | 7.63 / 7.26 |
| exercise | 4.84 / 4.68 | 5.20 / 5.02 |

On the hero wash `onSurface` is at least 11.23 and `onSurfaceVariant` at least 5.12. "Granted" chip text:
4.66 light, 6.28 dark (a 14 % fill would give 4.40 in light, which fails, hence 10 %). Stage colours on `card`:
light 3.16 / 4.29 / 6.07 / 10.37, dark 12.05 / 8.47 / 5.73 / 3.57.

### 14.2 Typography

System families as in 3.4 (`serif` = `FontFamily.Serif`, `sans` = `FontFamily.SansSerif`). No line height is set.
Serif roles keep `fontFeatureSettings = "lnum, tnum"` where they show numbers. Sizes do not get a manual cap at
200 % font scale: Android 14's non-linear font scaling handles large text.

| Material role | Family | Size | Baseline weight | Emphasized weight |
| --- | --- | --- | --- | --- |
| `displayLarge`, `displayMedium` | serif | 52 sp | Bold | Bold |
| `displaySmall` | serif | 36 sp | Bold | Bold |
| `headlineLarge`, `headlineMedium` | serif | 32 sp | Bold | Bold |
| `headlineSmall` | sans | 24 sp | SemiBold | Bold |
| `titleLarge` | sans | 22 sp | SemiBold | Bold |
| `titleMedium` | sans | 16 sp | Medium | Bold |
| `titleSmall` | sans | 14 sp | Medium | Bold |
| `bodyLarge` | sans | 16 sp | Normal | Medium |
| `bodyMedium` | sans | 13 sp | Normal | Medium |
| `bodySmall` | sans | 12 sp | Normal | Medium |
| `labelLarge` | sans | 14 sp | SemiBold | Bold |
| `labelMedium` | sans | 14 sp | Medium | Bold |
| `labelSmall` (+0.8 sp tracking) | sans | 11 sp | Bold | Bold |

| `HmType` style | Change from 3.4 | Material role |
| --- | --- | --- |
| `eyebrow` | none (11 sp, SemiBold, +1.2 sp) | none |
| `title` | 30 → 32 sp | `headlineLarge` |
| `heroValue` | 44 → 52 sp | `displayLarge`, `displayMedium` |
| `cardValue` | 28 → 32 sp | `headlineMedium` |
| `listValue` | 20 → 22 sp | none |
| `statValue` | none | none |
| `unit` | none | `labelMedium` |
| `cardLabel` | SemiBold → Bold | `labelSmall` |
| `rowLabel`, `caption`, `body` | none | `caption` = `bodyMedium`, `body` = `bodyLarge` |
| `buttonLabel` (new) | 14 sp SemiBold sans | `labelLarge` |

Serif roles that are already Bold have identical emphasized styles: the system serif has no heavier cut.

**Where an emphasized style is used** (nowhere else):

| Use | Style |
| --- | --- |
| Label of every button | `labelLargeEmphasized` |
| Label of the **selected** radio row in Settings | `bodyLargeEmphasized` |
| Dashboard and metrics freshness line **when stale** (older than 24 h) | `bodyMediumEmphasized` |
| Dialog title | `headlineSmallEmphasized` |

### 14.3 Shape

`MaterialTheme.shapes`, the ten-step scale (`full` is `CircleShape`, `none` is `RectangleShape`):

| Role | dp | Assigned to |
| --- | --- | --- |
| `extraSmall` | 4 | stage proportion segments |
| `small` | 8 | inner corners of a list group |
| `medium` | 12 | pressed state of every button |
| `large` | 16 | banners, snackbar, status chip |
| `largeIncreased` | 20 | every card that is not a hero or a grouped row; skeleton card |
| `extraLarge` | 28 | dialogs (library default) |
| `extraLargeIncreased` | 32 | hero card |
| `extraExtraLarge` | 48 | unused |

Component constants that are deliberately off the scale (in `HmShape`): `iconBadgeCorner` 14 dp,
`groupOuterCorner` 24 dp. Chart constants: week strip and sleep-list bars 8 dp on **all four** corners; hourly
bars 3 dp rounded tops (unchanged); night-progression blocks 6 dp; stage proportion bar 12 dp.

### 14.4 Spacing and elevation

| Token (`HmSpacing`) | dp |
| --- | --- |
| `halfStep` / `grid` / `cardGap` / `sectionGap` / `screenMargin` | 4 / 8 / 12 / 16 / 20 (unchanged) |
| `cardPadding` | 18 (unchanged) |
| `heroPadding` (new) | 22 |
| `groupGap` (new) | 3 |

`HmElevation.flat` = 0 dp: every card, hero, row, banner and pill, with `tonalElevation` and `shadowElevation`
both flat. `HmElevation.floating` = 3 dp: snackbar and dialog, which keep the library default. No shadow is
added anywhere.

### 14.5 Motion

The theme is `MaterialExpressiveTheme` with `MotionScheme.expressive()`. Springs (values of `material3` 1.5.0;
code reads them from `MaterialTheme.motionScheme`, it never writes these numbers):

| Spring | Damping | Stiffness | Used for |
| --- | --- | --- | --- |
| `fastSpatialSpec` | 0.6 | 800 | button shape morph (library) |
| `fastEffectsSpec` | 1.0 | 3800 | button colour (library) |
| `defaultSpatialSpec` | 0.8 | 380 | shared-axis slide; list row ↔ detail bounds |
| `defaultEffectsSpec` | 1.0 | 1600 | container-transform cross-fade |
| `slowSpatialSpec` | 0.8 | 200 | dashboard card ↔ list bounds |
| `slowEffectsSpec` | 1.0 | 800 | unused |

A fade that must happen **after** another one cannot be a spring (springs have no start delay). Those two
values live in `:core:designsystem` `HmMotion` and are this project's own choice:

| `HmMotion` | Value |
| --- | --- |
| `FADE_OUT_MILLIS` | 90, `LinearEasing` |
| `FADE_IN_MILLIS` | 210, delayed by `FADE_OUT_MILLIS`, `LinearEasing` |
| `AXIS_OFFSET` | 30 dp |
| `FADE_THROUGH_INITIAL_SCALE` | 0.92 |

**Remove animations** (system setting): Compose scales every animation by the system animator scale, so all of
the above collapse to an immediate change. Nothing extra is coded. The refresh-icon rotation keeps its own
check (9).

No other motion is added: charts do not animate, the skeleton is static, content does not animate on its first
emission, lists do not animate item placement.

### 14.6 Components

| Component | Specification |
| --- | --- |
| `HmCard` | fill `surfaceContainerLow`, **no border**, shape `largeIncreased`, padding `cardPadding`, children spaced `halfStep`, flat. It no longer takes an accent or a border choice; `HmCardBorder` is deleted |
| `HmHeroCard` | gradient of 14.1 over `surfaceContainerLow`, **no border**, shape `extraLargeIncreased`, padding `heroPadding`, flat |
| `HmIconBadge` | 40 dp, shape `RoundedCornerShape(iconBadgeCorner)`, fill accent 14 %, **no ring**, 20 dp icon in the accent |
| `HmRoundIconButton` | 48 dp, fill `surfaceContainerHigh`, **no ring**, icon 20 dp in `onSurface`; round at rest, `medium` while pressed. Disabled: same fill, `onSurfaceVariant` icon, no click action |
| Buttons (`HmButton`, `HmTonalButton`, `HmOutlinedButton`, `HmTextButton`) | the Material button of that kind with `shapes(shape = CircleShape, pressedShape = medium)`, at least 48 dp high, label `labelLargeEmphasized`. Colours are the library defaults |
| List group | consecutive rows of one list, gap `groupGap`. Outer corners `groupOuterCorner` (24), corners between rows `small` (8). A group of one has 24 on all four corners |
| List row (`MetricsListRow`) | as 6.3 (`rowLabel` accent, `listValue`, captions, 20 dp chevron when clickable), inside a group shape |
| Banner | `error`/`onError` or `warning`/`onWarning` fill as today, shape `large`, **no border** |
| Snackbar | library `Snackbar` with shape `large` |
| Dialog | library `AlertDialog` (shape `extraLarge`, fill `surfaceContainerHigh`); title `headlineSmallEmphasized`; actions are `HmTextButton` |
| Skeleton card | 96 dp high, fill `surfaceContainerLow`, shape `largeIncreased`; bars 14 dp high, fully rounded, `outline` |
| AI pill | on every screen that carries it (ADR-039): fill `primary`, content `onPrimary`, no border, 48 dp minimum height; `CircleShape`; labels `ai_analysis` and `ai_ask`. The component keeps an inert look, fill `surfaceContainerLow` and 1 dp `outline` border, for a call without an action |
| Status chip (`HmStatusChip`) | shape `large`, padding 10 dp × 6 dp, text `unit`. Granted: fill of 14.1, text and `ic_check` in the weight accent. Not granted: fill `surfaceContainer`, text `onSurface` |
| Load-older footer | `NEEDS_ACCESS`: `HmOutlinedButton`; `AVAILABLE`: `HmTonalButton`; `LOADING`: 24 dp spinner (6.3) |
| Progress indicators | unchanged. No wavy indicator, no `LoadingIndicator`, no `MaterialShapes`, no chips component |

### 14.7 Screens

**Dashboard.** Header: eyebrow, round buttons, 32 sp title; freshness; degraded line; banners; hero; `Your data`
eyebrow; card grid. **Card order: Heart rate, Sleep, Weight, Calories, Exercise** (5.1; the code currently
shows Heart rate, Weight, Calories, Sleep, Exercise, which is a defect). Columns:

| Width | Font scale < 1.5 | Font scale >= 1.5 |
| --- | --- | --- |
| < 600 dp | 2 | **1** |
| >= 600 dp | 3 | 2 |

The odd last card still spans the row; the 720 dp maximum from 840 dp is unchanged. The hero's value and unit
wrap (the unit moves below the number) instead of clipping.

**Lists.** Header, freshness and captions as today; chart card (`HmCard`); then **all rows of the list as one
group**; then the footer. Vertical space: `groupGap` between rows of the group, `cardGap` between everything
else. Calories rows (not clickable) are grouped too.

**Details.** `HmHeroCard` and `HmCard` as above, `cardGap` between them (unchanged). Sleep night: stage
proportion bar 24 dp high, outer radius 12, segments radius 4 with a 3 dp gap; night-progression lanes 16 dp
high with 12 dp blocks of radius 6; the stage-name column is as wide as the widest name (measured, never
wrapped) with an 8 dp gap before the lane; breakdown swatches are 10 dp circles. The label/value rows of the
exercise summary and weight entry stay inside one card (not a group).

**Settings.** Under each section eyebrow, rows are **groups** instead of one card with dividers
(`HorizontalDivider` disappears):

| Section (top to bottom) | Content |
| --- | --- |
| eyebrow `Sync` | label `settings_status_title`; group of six sync rows (type icon 20 dp in the type accent, name `body`, detail `caption`); `HmButton` `Sync now`, full width, **outside** any card |
| eyebrow `Sync frequency` (new heading, string `settings_frequency`) | the disabled caption when it applies; group of four radio rows |
| eyebrow `Data` | label `Units`; group of three radio rows; for each priority type: its label and a group of source rows (one row holding the "no sources" caption when empty) |
| revocation prompt (when present) | one `HmCard`, not grouped |
| eyebrow `Access` | group of one row: unlink |
| eyebrow `Privacy` | group of two rows: privacy policy, delete all local data |

**Onboarding.** Permissions: the six rows are one group; each row is badge, name, status chip. Background and
history: two separate `HmCard`s (two different choices, not a group). Availability and rationale: text and
buttons only. No step indicator or new button is added.

### 14.8 Navigation transitions

Three patterns, chosen from the **unordered** pair of route templates:

| Pair | Pattern |
| --- | --- |
| either side is `onboarding` | Fade through |
| `dashboard` ↔ `steps`, `heartrate`, `sleep`, `weight`, `calories`, `exercise` | Container transform |
| `steps` ↔ `steps/{date}`; `sleep` ↔ `sleep/{sessionId}`; `weight` ↔ `weight/{weightId}`; `exercise` ↔ `exercise/{sessionId}`; `heartrate` ↔ `heartrate/{date}` | Container transform |
| every other pair (today: `dashboard` ↔ `settings`) | Horizontal shared axis |

| Pattern | Forward (enter / exit) | Back and predictive back (enter / exit) |
| --- | --- | --- |
| Shared axis | slide in from +30 dp and fade in after / slide out to −30 dp and fade out first | slide in from −30 dp and fade in after / slide out to +30 dp and fade out first. Mirrored in right-to-left |
| Fade through | fade in after and scale 0.92 → 1 / fade out first | the same |
| Container transform | the screen cross-fades (`defaultEffectsSpec`) while the source card or row grows into the destination screen | the reverse: the screen shrinks into the card or row |

Slides use `defaultSpatialSpec`. Fades "first/after" use `HmMotion` (14.5).

**Container transform details.** The source card or row and the **whole destination screen** share bounds
through `sharedBounds`, scaled to the width and aligned top centre, clipped to the source's shape. Bounds spring:
`slowSpatialSpec` for dashboard card ↔ list, `defaultSpatialSpec` for list row ↔ detail. Keys are typed: the
data type for a card; the data type plus the route argument (date or record id) for a row. **If the source is
not on screen** (the row was scrolled away, or the key has no match), the pair shows its cross-fade only, with no
error. The source screen is not dimmed (the prototype's 12 % dim is deliberately left out).

**While a transition runs.** On a pop the library draws the leaving screen above the entering one, so its
invisible rows still receive touches. Every navigation therefore names the screen it comes from and is ignored
unless that screen is still the current destination (`openFrom`). The bounds springs finish at a one-pixel
visibility threshold, which keeps that window to about 0.75 s; a tap inside it is ignored (owner, 2026-12-31).

**Predictive back.** `android:enableOnBackInvokedCallback="true"`. The gesture seeks the "back" column above.
The library's own predictive defaults (fade plus scale to 0.7) are replaced.

### 14.9 Sources and limits

- The official pages `m3.material.io/styles/motion/transitions/transition-patterns` and
  `applying-transitions` returned only a page title on 2026-12-30 (they render in the browser). **The pattern
  assignment, the 30 dp offset, the 0.92 scale and the 90/210 ms fades are this project's own choice**, not
  quoted guidance.
- Shape steps, emphasized type and the two motion schemes follow the official pages listed in
  `docs/tasks/P18.md`. The surface tones, figure sizes and group corners were chosen by the owner from mockup
  option B (2026-12-30).

## 15. AI report screen (phases 19 and 20)

The metrics frame (§6.3) without the AI pill: eyebrow "AI analysis", a title by what was asked about (health,
trend, day or session) and one body.

| State | Body |
| --- | --- |
| Checking | Indeterminate bar |
| Consent needed | The consent dialog over the frame |
| Choose | Radio rows, "Automatic" first and selected, each provider with its local or cloud hint; "Generate report"; "Download the on-device model" when it can be fetched |
| Downloading, generating | Indeterminate bar and one line saying which |
| Report | Brief AI summary card, collapsed by default; objective figure tiles and chart stay visible in both states |
| Failed | The reason in the error colour and "Try again". A report that could not be written in the phone's language is this state (ADR-044) |

The report, top to bottom:

1. **Collapsed by default:** the hero card in the type's accent contains the headline, the complete `summary` text
   (1–2 sentences, at most 200 characters) and a small text button, **Show detailed analysis**. The summary is never
   ellipsized. Hide only the detailed assessment and positive/improvement text in this card. Keep the existing
   segmented list below it entirely visible and unchanged in both states: figure tiles, chart, findings, reference
   and missing-data item keep their current components and order. The disclaimer, provider/model and export action
   remain available.
2. **Expanded:** keep the headline and summary visible, then reveal the detailed `assessment` and the non-empty "What
   went well" and "What to improve" sections (with "What you can do" under each improvement). Keep the existing
   segmented list below the card unchanged, including its objective figure tiles and chart, AI-written findings,
   general guidance and missing-data item. Put **Show summary only** after the detailed AI text in the hero card.
   Empty assessment subsections are not drawn.
3. **Export:** "Export report" is available in both states. Its dialog warns that the file holds health data and
   offers "PDF", "Markdown" and "Cancel"; then Android's share sheet. Both formats always include the summary and
   the full detailed report, independent of expansion state. A file that cannot be written is said in the error
   colour under the button.
4. **The file shows what the screen shows (P20-06):** the figures as a table *and* as comparison bars, the chart
   drawn as bars (or one stacked bar for sleep stages), each bar with its value in words beside it. Markdown uses
   plain `█` cells so a reader without a renderer loses no shape and no number. The filename carries no health value.

Expansion is UI state only: it does not call the model again, is retained across configuration changes for the same
report, and resets when a different report is loaded. It affects only detail inside the top AI card; the existing
segmented list remains visible. Both controls have visible text, an expansion direction icon, a minimum 48 dp target and
expanded/collapsed semantics. Motion follows the system setting; the control and content work with animation
disabled. Preview both states in both themes and at 200 % font scale. The full mockup is
`mockups/prototype/2027-01-02_1131/`; the implementation contract is `docs/tasks/P20.md`.

Every number in a figure or chart is the app's own (`AiReport.facts`), never the model's. A comparison is an arrow
**and** a sentence, and a screen reader hears the sentence. A finding's direction is words, never colour
alone. A figure without data is not drawn. Which figures each report has: `docs/tasks/P19.md` §15.
