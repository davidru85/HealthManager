# ADR-026: The sleep list presents recorded sessions

- **Status:** Proposed
- **Date:** 2026-12-19
- **Deciders:** project owner (Q9, P11-01)
- **Context task:** P11-01
- **Supersedes:** ADR-013's presentation rule for the sleep **list** only (the merge and nap rules stand)

## Context

ADR-013 decided that a night and its naps stay separate, and that sessions from the same origin less than
two hours apart are merged into one night assigned to the last session's wake-up day. Its Consequences
section said the dashboard shows the night as the main figure and naps separately.

The mockup for the sleep list shows one card per recorded session, labelled "Sesión de Sueño", with its own
start and end. The owner answered Q9 = **B**: the list must show recorded sessions, not merged nights.

Two facts make that answer safe to follow: the merge rule was introduced so the **duration** of a night is
not split into two shorter bars; and the dashboard card and the list's seven-day chart both read the
night aggregate, so they keep showing one value per wake date either way.

## Decision

1. The **sleep list** shows one card per recorded session, ordered by end instant, newest first. Each card
   carries its own start and end, its duration, and opens that session's detail.
2. Naps are still identified by the ADR-013 rule (start between 09:00 and 20:00 local, duration under three
   hours) and are labelled `sleep_nap` instead of `sleep_session`; the rule decides the **label**, not the
   grouping.
3. The **night aggregate** keeps the ADR-013 merge: gap under two hours, same origin, assigned to the wake
   date of the last session. The dashboard card and the seven-day chart read it, so a split night still
   contributes one bar and one duration.
4. The sleep detail opened from a list card resolves the night that contains that session (ADR-013) and
   shows the merged night's stages, so the detail and the chart agree; the session's own start and end are
   shown in the summary.
5. Deleted sessions disappear from the list through Room, exactly as the dashboard already behaves.

## Rationale

The owner's reason, recorded: the list is where the user checks whether Health Connect recorded what they
actually slept, and a merged night hides the boundary between two recorded sessions. The aggregate stays
merged where a **number** is shown, which is where merging was needed.

## Alternatives considered

| Option | Why not |
| --- | --- |
| One card per merged night and per nap (Q9=A, the ADR-013 presentation) | Hides the recorded boundaries the owner wants to see, and the list is the only screen that can show them |
| One card per night and a separate section for naps | Not what the owner chose; adds a second ordering rule the requirement does not have |
| Remove the merge rule entirely | Would split the dashboard's "last night" and the seven-day chart into fragments; the rule exists for the number, and the number is still wanted |

## Consequences

- A split night appears once in the chart and twice in the list. That is intentional and must be asserted
  by a test, or a future reader will "fix" it.
- The list's ordering key is the session end, not the wake date, so two sessions of the same night are
  adjacent but not grouped.
- ADR-013 keeps its status and its thresholds; only its presentation sentence for the list is superseded.

## Verification

- `ObserveSleepListUseCaseTest`: two sessions of one night produce two entries ordered by end; a nap is
  labelled as a nap; the seven-day chart still has one bar for that wake date.
- `SleepListScreenTest`: the label differs between a night session and a nap, and the click passes the
  session id.
- `ObserveSleepDetailUseCaseTest`: opening the second session of a night shows the merged night's stages.
