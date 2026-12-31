# Mockup screens: owner decisions (P11-01)

Answered by the owner on **2026-12-19**, in the session that specified phase 11. These answers are
inputs, not suggestions: `docs/tasks/P11.md` refers to them as `[Qn]`, and an item whose question is
`Unanswered` stays blocked. The wording of each option is the wording the owner saw; nothing was
paraphrased into a different choice.

A row marked **decided** is binding and its consequences are already written into the affected items.
A row marked **Unanswered** blocks every item that names it and nothing else.

| Id | Question | Answer | Consequence |
| --- | --- | --- | --- |
| Q1 | What does "sleep duration" mean: time asleep, or time in bed? | **A — time asleep, awake excluded** | One rule everywhere (dashboard, list, chart, detail): `SleepNight.asleep`. The chart and the list agree with ADR-013's `asleep`. `SLEEP_DURATION_MODE` is not needed: the model already carries both durations and every screen reads `asleep`. |
| Q2 | Which date does the sleep detail header show: the wake date or the start date? | **A — wake date (ADR-012)** | No superseding ADR. ADR-012 stands unchanged; grouping and header both use the wake date. |
| Q3 | Which calories figure is the main one: total or active? | **A — total main, active secondary (ADR-014)** | No superseding ADR. The calories list shows `calories_total_hour` as the title and `calories_active` as the secondary line. |
| Q4 | The dashboard heart-rate card would have an arrow, but no heart-rate mockup exists | **B — design heart-rate screens now**, shape chosen: **list of days with the daily summary + day detail with the sample chart** | New item **P11-19** (a screen the requirement never defined; approved element by element in the session). The card becomes clickable and draws the arrow. |
| Q5 | Weight rows would have a chevron, but no weight detail mockup exists | **B — design a weight detail screen now**, shape approved **exactly as proposed**: header (long date eyebrow, serif title), hero (label, date + time, weight, signed change), trend chart with the dashed line at that entry, a four-row card (Weight, Date, Change, Source), and the five states | New item **P11-20**. The rows become clickable with a chevron. |
| Q6 | The weight chart is titled "last year" but its axis spans about two months | **A — axis from the first to the last entry** | `WeightChartMath.axis(entries, today, AxisWindow.FIRST_TO_LAST)`. The card title stays `weight_chart_title` ("Trend (last year)"): the title describes the window the chart reads (365 days), not the axis it draws. |
| Q7 | How much history does each list show? | **A — calories 30 days, every other list 365 days** | `ListWindows.CALORIES_DAYS = 30`, `STEPS_DAYS = SLEEP_DAYS = WEIGHT_DAYS = EXERCISE_DAYS = 365`. The hourly backfill uses the same numbers. |
| Q8 | The mockups have AI buttons; AI analysis is post-MVP | **B — render them disabled** | The list screens draw the mockup's floating pill (icon + `ai_analysis`) at the bottom end, **disabled**: no click action, announcement reads as unavailable, and it never appears on a detail screen. P11-03 owns the component; every list item asserts it is present and disabled. **Superseded on 2026-12-31 by ADR-039** (implemented by P19-03..P19-17). |
| Q9 | The sleep list says "sleep sessions", but ADR-013 merges split nights and separates naps | **B — one card per recorded session** | Superseded by **ADR-026**: the list presents recorded sessions, newest end first; the merge rule of ADR-013 stays for the night aggregate (dashboard and chart), which still shows one bar per wake date. |
| Q10 | Sleep data with no stage type (`SLEEPING`, `UNKNOWN`) has no row in the mockup | **B — count it as Light** | `SleepStageGrouping.of(SLEEPING) = LIGHT`, `of(UNKNOWN) = LIGHT`. There is no "Unclassified" group anywhere: the bar, the timeline and the breakdown have exactly four groups, Awake, REM, Light, Deep. `sleep_no_stages` still shows when the session has no stages at all. |
| Q11 | The dashboard mockup has no Settings button; the current app has one | **A — keep it** | Settings stays reachable from the dashboard top bar. No new entry point. |
| Q12 | The dashboard mockup differs from the current app (values, captions, exercise total instead of today's count) | **A — keep the current content, only add navigation** | The cards gain an `onOpen` callback and the arrow; their content, captions and mappers are untouched. |
| Q13 | The steps mockups repeat the unit ("30632 pasos pasos") | **A — show the unit once** | `formatSteps` + `steps_unit` once, in the list row and in the detail hero. The dashboard hero already did this. |

## Follow-up choices recorded with the answers

| Id | Question | Answer |
| --- | --- | --- |
| Q4a | Q4=B needs a screen the requirement never defined. Which shape? | **List of days with the daily summary + day detail with the sample chart** (the same pattern as steps), rather than list only. |
| Q5a | Q5=B needs a screen too. Approve the proposed layout? | **Exactly as proposed**: header, hero with the signed change, trend chart, four-row card, five states. Simpler and "revert" were offered and rejected. |
| Q-order | Where do the two new screens go: before or after the navigation item? | **After P11-18**, as their own sub-phase 11.6 with one pull request. P11-18 therefore wires only the routes whose screens exist, and P11-19/P11-20 add `heartrate`, `heartrate/{date}` and `weight/{weightId}` plus the callbacks that open them. |

## What did **not** change

**Q7 amended on 2026-12-26 by ADR-030:** the calories list reads 365 days, like the other lists.

- No answer reopens a closed decision except Q9, which ADR-026 supersedes for the list presentation only.
- The visual language is still `docs/DESIGN.md`; the mockups decided layout, not tokens, colour or type.
- Nothing from `mockups/` is quoted here: the values in the screenshots are real health data.

## Renumbering (SC-77, 2026-12-19)

The numbers in this section are those of 2026-12-19; the release phase was renumbered again on 2026-12-27 (SC-78).

The owner asked for the two phases to be renumbered, not only reordered. This record and every item use the
**new** numbers; the mapping is:

| Before | After | Was |
| --- | --- | --- |
| Phase 12, `P12-01`..`P12-20`, `docs/tasks/P12.md` | **Phase 11, `P11-01`..`P11-20`, `docs/tasks/P11.md`** | the screens |
| Phase 11, `P11-01`..`P11-06`, `docs/tasks/P11.md` | **Phase 12, `P12-01`..`P12-06`, `docs/tasks/P12.md`** | the Play release |
| sub-phases `12.1`..`12.6` | **`11.1`..`11.6`** | the screens |
| sub-phases `11.1`, `11.3` | **`12.1`, `12.3`** | the release |

Anything written **before** 2026-12-19 that says `P12-09` means the steps list (now `P11-09`), and anything that
says `P11-01` means the Play declaration (now `P12-01`). That includes PR #108 and #109 and the commits before this
one; the git history is not rewritten.
