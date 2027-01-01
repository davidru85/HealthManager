# ADR-042: Report context, reference values, structured answer and replaceable prompts

- **Status:** Accepted — the owner merged the sub-phase 19.4 specification (PR #212) on 2027-01-01
- **Date:** 2027-01-01
- **Deciders:** project owner (answered in session, 2027-01-01)
- **Context task:** P19-22
- **Amends:** ADR-040, decisions 1 and 5. Its other decisions stand.

## Context

The reports of sub-phases 19.1 to 19.3 have four limits:

- The prompts ask the model to compare the person with their earlier data, but a night, a session, a steps day and a
  heart-rate day send no earlier data.
- Comparing only with oneself cannot tell a user that five hours of sleep is little.
- The answer is free text with headings and bullets.
- The prompts are Kotlin code and do not explain the fields they send.

## Decision

1. **Context.** Each report also carries figures **computed by the app** from the previous 30 days of the same kind:
   averages, extremes, usual times. It carries summaries, not extra rows. `docs/tasks/P19.md` section 13 lists them.
2. **Consent.** Because new fields are sent, `AI_CONSENT_VERSION` becomes 2, the consent text says that the previous
   30 days are summarised, and consent is asked again. The privacy policy changes in the same commit.
3. **Reference values.** Sleep and activity reports may quote the two general figures of
   `docs/tasks/P19-prompts.md` section 3, marked as general guidance. No other population value, no diagnosis, no
   health score and no medical advice. Heart rate, weight, calories and steps are compared only with the user's own
   data.
4. **Structured answer.** The model returns JSON with a fixed shape. The app draws every figure and chart from its
   own data; the model writes only the explanation. The medical disclaimer is a fixed string of the app.
5. **Replaceable prompts.** Prompt texts are resource files under a versioned folder, read through one interface.
   Changing a prompt does not change Kotlin code.

## Rationale

The app's figures are exact and tested; a model's arithmetic is neither. Summaries compare as well as 30 raw rows
and send less. The two reference figures come from published consensus and make a short night or a quiet week
understandable without judging the person.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Keep the screen's data only | No comparison is possible |
| Send 30 or 90 days of rows | More health data leaves the phone and the model has to do the arithmetic |
| Richer free text | Cannot be laid out as cards, and numbers stay unverifiable |
| Keep the ban on population values | The owner chose understandable reports; only two sourced figures are allowed |

## Consequences

- Users who consented to version 1 are asked again.
- A model may return JSON that cannot be read. That is a new, visible failure with a retry.
- Quoting general guidance may weigh on the Google Play review of a health app. P19-21 already revisits it.
- Heart-rate variability is not analysed: the app does not read it. Reading it would need a new permission, a schema
  change and new Play declarations, and is a separate decision.
