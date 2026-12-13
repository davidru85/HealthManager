# UI/UX design (draft v0.1)

**Status:** draft, derived from one reference screenshot. It must be **refined by a UI/UX specialist agent** and approved in P0-09 before implementation. Until then, no P7/P8 UI code is written, including the design system and shell.

- Reference image (dark mode, Dashboard): the source screenshot is not present in this repository. Do not reference a missing local asset or reconstruct pixels from the prose; P0-09 must obtain the image or explicitly approve a text-only design review.
- Light mode does not exist in the reference; it is **defined here from scratch** (section 3.2).
- Values marked *(approx.)* were estimated visually from the screenshot and must be confirmed.
- This document describes **what** and **why**. Implementation tasks are in `docs/tasks/` (P7, P8, P9) and will be updated after the design is refined.
- Documentation is in English (`AGENTS.md`); in-app text is English by default with Spanish translations (D-09), so section 7 lists both.

## 1. Principles

1. **Cache first, never a spinner.** The screen always shows what Room holds; sync progress is a discreet indicator (AGENTS principle 5).
2. **"No data" is not "zero".** A day without records shows `--` and a "No records" caption; a real zero shows `0`. The reference screenshot shows `0 kcal` and `0 sessions` with no data; the design corrects that.
3. **Always show the age of the data** ("Updated 3 h ago") and warn visibly beyond 24 h.
4. **Errors never block.** A banner or snackbar explains the problem; content stays visible.
5. **Calm, dark-first look** with one accent colour per data type. Colour is never the only carrier of meaning (icon and text always accompany it).
6. **Simple.** One data screen (Dashboard), one settings screen, onboarding. Per-type detail screens are post-MVP.

## 2. What the reference screenshot shows

Dashboard, dark mode, Spanish UI, no data yet:

| Area | Observation |
| --- | --- |
| Header | Small gold uppercase "eyebrow" (`MI SALUD HOY`), large serif title (`Health Manager`), round refresh button at the right |
| Hero card | Full width, rounded (~28 dp *(approx.)*), cyan-tinted border and subtle gradient. Label `PASOS` in cyan, caption `Pasos hoy`, a pill chip `Mi Salud Hoy`, giant serif value `0 pasos` with the unit repeated in small grey text |
| Section title | Gold uppercase eyebrow repeated (`MI SALUD HOY`) |
| Grid | Two columns of rounded cards, 12 dp-ish gaps *(approx.)*. Each card: circular icon badge with a tinted ring (top-left), arrow (top-right), uppercase letter-spaced label, big serif value (or `--`), grey caption |
| Cards | Heart rate (coral/red), Sleep (indigo), Weight (green), Calories (amber), Exercise (pink). The last card (Exercise) leaves an empty cell |
| Surfaces | Near-black blue background, slightly lighter cards, 1.5 dp border tinted with the type's accent at low opacity |
| Typography | High-contrast serif for title and numbers (looks like Playfair Display *(approx.)*), geometric sans for everything else (looks like DM Sans or similar *(approx.)*), wide letter-spacing on uppercase labels |

### Problems found in the reference (fixed in this design)

| # | Problem | Fix |
| --- | --- | --- |
| 1 | `Mi Salud Hoy` appears three times (eyebrow, hero chip, section title) | Hero chip removed; one eyebrow in the header; the section title says what the grid is (`Today`) |
| 2 | `0 pasos pasos`: unit duplicated | The unit is shown once, next to the value |
| 3 | The serif zero looks like the letter "o" (`o pasos`) | Numbers use lining, tabular figures; the serif is used for the title only unless the chosen font has a clear zero |
| 4 | `0 kcal`, `0 sesiones` shown when there is no data | `--` with caption "No records" (principle 2) |
| 5 | Arrows suggest navigation, but detail screens are post-MVP | In the MVP cards are **not** clickable and show no arrow; the arrow appears when the type's detail module ships |
| 6 | No sync status, no freshness, no permission/error states | Added (sections 5 and 6) |
| 7 | Odd number of cards leaves an empty cell | The last card spans both columns when the count is odd |
| 8 | Calories caption `Activas (0 basal)` | Primary figure is **total** calories; active is secondary (ADR-014) |
| 9 | Light mode missing | Section 3.2 |

## 3. Foundations

### 3.1 Colour tokens, dark theme (default look)

| Token | Hex | Use |
| --- | --- | --- |
| `background` | `#0A0B12` *(approx.)* | Screen |
| `surface` | `#161824` *(approx.)* | Type cards |
| `surfaceHero` | `#101826` → `#0E1420` vertical gradient *(approx.)* | Hero card |
| `outline` | `#262A3A` | Neutral borders, dividers |
| `onSurface` | `#F2F3F7` | Titles, values |
| `onSurfaceVariant` | `#A4A9BA` | Captions, units |
| `eyebrow` | `#D9B26F` *(approx.)* | Uppercase eyebrows |
| `error` / `onError` | `#F2B8B5` / `#601410` | Error banner |
| `warning` | `#FBBF24` | Stale-data banner |

### 3.2 Colour tokens, light theme (new)

| Token | Hex | Use |
| --- | --- | --- |
| `background` | `#F6F5F1` | Screen (warm off-white) |
| `surface` | `#FFFFFF` | Type cards |
| `surfaceHero` | `#F0F7FB` → `#E8F2F8` vertical gradient | Hero card |
| `outline` | `#E3E0D8` | Neutral borders, dividers |
| `onSurface` | `#14151C` | Titles, values |
| `onSurfaceVariant` | `#5B6072` | Captions, units |
| `eyebrow` | `#8A6416` | Uppercase eyebrows (darkened gold for contrast) |
| `error` / `onError` | `#B3261E` / `#FFFFFF` | Error banner |
| `warning` | `#8A5300` | Stale-data banner text/icon |

Both themes follow the system setting (D-09). Contrast targets: body text >= 4.5:1, large text and icons >= 3:1 (WCAG AA). **Every pair must be verified with a contrast checker before implementation** (open question Q1).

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

Dynamic colour (Material You) is **off**: the per-type accents are part of the product identity. This differs from the proposed default of D-09 (dynamic colour on Android 12+); decision Q2.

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

Font files: bundling two open-licence fonts (OFL) in `:core:designsystem/src/main/res/font/` is allowed (no Gradle dependency). If no font is approved, fall back to `FontFamily.Serif` and `FontFamily.SansSerif`. Decision Q3. All sizes are `sp` and must survive **200 % font scale**: cards have a minimum height, never a fixed one; values may wrap.

### 3.5 Shape, spacing, elevation

| Token | Value |
| --- | --- |
| Grid | 4 dp |
| Screen horizontal margin | 16 dp |
| Gap between cards | 12 dp |
| Card corner radius | 28 dp |
| Card inner padding | 16 dp |
| Icon badge | 40 dp circle, 1.5 dp ring, 20 dp icon |
| Card border | 1.5 dp |
| Elevation | none (flat); separation comes from border and surface colour |
| Minimum touch target | 48 dp |

### 3.6 Icons

Material Symbols (outlined, 24 px grid) as **vector drawables copied into `:core:designsystem`** (Apache 2.0). Do **not** add `material-icons-extended` (large dependency, not in the catalog). Needed: the six type icons above plus `refresh`, `settings`, `arrow_forward`, `check_circle`, `error`, `warning`, `sync`, `lock`, `info`, `chevron_right`, `close`.

## 4. Screen map and navigation

```
Onboarding (first run / permissions missing) ──► Dashboard ──► Settings
                                                    │
                                                    └── (post-MVP) Detail per data type
```

- Start destination: **Dashboard** when onboarding is completed (`AppSettings.onboardingCompleted`) **and** at least one type is permitted; otherwise **Onboarding**. The rule is the pure function `StartDestinationPolicy.resolve` in `:core:domain` (P7-00b).
- Dashboard top bar actions, right to left: **Refresh** (round button, as in the reference), **Settings** (gear). Back from Settings returns to Dashboard.
- No bottom navigation in the MVP.

## 5. Dashboard

### 5.1 Layout (portrait, scrollable column)

```
┌──────────────────────────────────────┐
│ TODAY · MON 15 DEC          ⚙   ⟳    │  eyebrow + top-bar actions
│ Health Manager                       │  title (serif)
│ Updated 3 h ago                      │  freshness line (+ sync indicator)
│ [banner: stale / error / degraded]   │  only when needed
│ ┌──────────────────────────────────┐ │
│ │ 🚶 STEPS                          │ │  hero card (steps)
│ │ Steps today                      │ │
│ │ 8,432 steps                      │ │
│ │ ▂▃▅▆▃▇▅  last 7 days (optional)  │ │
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
| Steps (hero) | today's total, e.g. `8,432` | `steps` | `Steps today` | 7-day mini bar chart (optional, depends on the charts decision P8-02) |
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

### 5.4 Interaction

- Pull to refresh and the round refresh button both trigger a manual sync (`SyncTrigger.MANUAL`). Both are required (accessibility: the button is the non-gesture path).
- Cards are not clickable in the MVP (problem 5).
- The screen never starts a sync by itself; the process-level trigger does (AGENTS rule).

### 5.5 Accessibility

- Each card is **one** semantics node (`mergeDescendants`) with a spoken summary, e.g. `Sleep. Last night 7 hours 12 minutes. Deep 1 hour 20, REM 1 hour 40.` / `Weight. No records.`
- Hero value and card values: `stateDescription` carries the unit.
- Sync state is a live region (`polite`): `Updating` then `Updated just now`; errors use `assertive`.
- Icon-only buttons have `contentDescription` (`Refresh`, `Settings`).
- Minimum 48 dp targets; layouts verified at 200 % font scale; contrast verified in both themes (Q1).
- Animations respect the system "remove animations" setting.

## 6. Other screens (wireframe level)

### 6.1 Onboarding (4 steps, one screen each, linear)

1. **Availability.** Illustration slot + title `Health Connect is required` + body + button. Variants: update required (`Update Health Connect`), unavailable (`Not supported on this device`, terminal).
2. **Permissions.** List of the six types, each a row: type icon + name + one-line purpose + status chip (`Granted` / `Not granted`). One button `Allow access` opens the system dialog for all missing permissions; partial grants are shown row by row; the user may continue with at least one type.
3. **Why we need access (rationale / privacy).** Three short points (read only; data stays on the device; you can delete it any time) + link `Privacy policy` + `Continue`. This is also the screen Health Connect opens for the rationale intent.
4. **Background and history.** Two cards: `Keep data up to date in the background` (mandatory step, button `Allow` and a secondary `Not now` that enters degraded mode) and `Import up to 1 year of history` (optional). Then `Finish`, which triggers the first sync and opens the Dashboard in its importing state.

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

Confirmation dialogs use plain language and name the consequence (`Your data in Health Connect is not affected`).

### 6.3 Detail per data type (post-MVP, reserved)

One screen per type, in that type's module: accent header, 7/30/90-day segmented control, chart, list of days. Not designed here.

## 7. Copy (English default / Spanish)

| Key | English | Spanish |
| --- | --- | --- |
| `app_name` | Health Manager | Health Manager |
| `dashboard_eyebrow` | Today | Hoy |
| `section_today` | Today | Hoy |
| `steps_label` | Steps | Pasos |
| `steps_caption` | Steps today | Pasos hoy |
| `steps_unit` | steps | pasos |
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

All Spanish strings use Peninsular Spanish.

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
| (all types, post-MVP) | `:feature:metrics` | shared detail screens (7/30/90 days) |
| Dashboard | `:feature:dashboard` | top bar, freshness line, banners, pull to refresh, grid layout **with slots** |

Composition rule: feature modules never depend on each other. `:feature:dashboard` exposes `DashboardScreen(hero: @Composable () -> Unit, cards: List<@Composable () -> Unit>)`; `:app` passes `StepsCard()` as the hero and the other five cards, in the order of section 5.1. The grid layout (two columns, last odd card spanning both) is the Dashboard's responsibility, so a card never knows its position.

Shared look-and-feel lives in `:core:designsystem` (tokens, theme, `HmCard`, `HmIconBadge`, `HmEyebrow`, `SyncStatusLine`, `HmBanner`, `HmProgress`). The accent of each type is a design-system token (`HmAccent`) keyed by a design-system enum (`:core:designsystem` depends on nothing); each type module chooses its own accent.

## 9. Open questions for the UI/UX specialist

| ID | Question |
| --- | --- |
| Q1 | Verify WCAG AA contrast for every text/background pair in both themes; adjust hexes. |
| Q2 | Dynamic colour off (this document) vs on (D-09 proposal). Confirm. |
| Q3 | Pick the two fonts (serif + sans) or approve the system fallback; confirm a numeric style with a clearly distinct zero. |
| Q4 | Hero card: keep the 7-day mini chart or leave it out of the MVP? Which chart style (bars/line)? |
| Q5 | Tablet / landscape / foldable behaviour (currently single column on phones; grid on wide screens is not designed). |
| Q6 | Empty-state illustrations and onboarding artwork (currently text only). |
| Q7 | Is a manual theme override (system / light / dark) wanted in Settings? (not in the MVP today.) |
| Q8 | Final iconography: Material Symbols as proposed, or custom. |
| Q9 | Skeleton loading style and motion details. |
| Q10 | Settings: is one long list enough, or group into sub-screens? |
