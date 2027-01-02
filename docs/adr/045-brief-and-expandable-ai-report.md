# ADR-045: Brief summary and expandable AI report

- **Status:** Accepted — the owner requested the report behaviour and phase-20 specification on 2027-01-02.
- **Deciders:** owner.
- **Supersedes:** the presentation details of ADR-043 and P19-33 where they require the assessment and every
  report section to be visible immediately. ADR-043's answer content, advice rules and export decision remain.

## Context

Many users do not want to spend much time reading an AI report. A useful short explanation should be visible at a
glance, while readers who want more context still need the complete analysis, figures and findings. The current
report has a multi-sentence assessment and its detail sections visible together. Making that existing text shorter
would lose detail, and clipping it in the UI would produce an incomplete sentence.

## Decision

1. Each generated report has two required and separate fields: a brief `summary` (1–2 sentences, at most 200
   characters, at most one figure) and a detailed `assessment` that keeps the existing provider-specific length
   limits.
2. The top AI-generated summary card opens collapsed. It shows the headline, complete summary and a labelled **Show
   detailed analysis** control. The control reveals or hides only the detailed `assessment`, `wentWell` and
   `toImprove` content inside that card. The existing segmented list below it stays visible and unchanged in both
   states, including objective figure tiles and charts and the current findings/reference/missing items. A **Show
   summary only** control returns the top card to its brief state.
3. Expanding does not call a model again. Expansion state is transient UI state, survives configuration change for
   the same report, and resets when a different report is loaded.
4. The export action remains available while collapsed. PDF and Markdown always include the summary and the full
   detailed report, independent of the screen state.
5. Prompts must make the analysis understandable to a person unfamiliar with health terminology: explain the
   observation in everyday words, state its personal comparison only when supported, separate co-occurrence from
   cause, and offer an optional practical habit only when a specific finding supports it. Missing measurements,
   small day-to-day changes and approximate device data are described without alarm or invented certainty.

## Rationale

The two-field contract keeps the first view short without hiding the detailed analysis behind a second model call or
truncating text. The user controls detail level, while the app retains a complete report for accessibility and
export. Prompt constraints keep the report useful and grounded without treating metrics as diagnoses or targets.

## Consequences

- `AiReportContent`, provider response schemas, parser, prompts, fixtures and golden files gain a required
  `summary` field.
- Full and compact providers must return both fields in the device language. The parser rejects a missing, blank or
  overlong summary instead of silently shortening it.
- The top AI text card gains collapsed/expanded states and localized, accessible controls. The existing segmented
  list, including objective figures/charts and all of its current items, keeps its current presentation and
  visibility. This does not add a database migration or report persistence.
- Existing PDF and Markdown exports gain the brief summary but retain all current detailed content.
- Provider and device quality must be rechecked with invented fixtures after the prompt and answer-contract change;
  a successful parse alone is not evidence that the summaries are useful.
