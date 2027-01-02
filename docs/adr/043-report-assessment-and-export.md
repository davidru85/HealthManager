# ADR-043: An assessment at the top of the report, habit advice, and export through the share sheet

- **Status:** Accepted — approved by the owner in session on 2027-01-01
- **Date:** 2027-01-01
- **Deciders:** project owner
- **Context task:** P19-32 to P19-35
- **Amends:** ADR-042, decisions 3 and 4. Its other decisions stand.
- **Amended by:** ADR-045 (2027-01-02): decision 1 splits into a required brief `summary` shown collapsed and a
  detailed `assessment` shown on demand. The answer content, advice rules and export decision here stand.

## Context

The owner finds the reports complete but technical: to use them the reader already has to understand health metrics.
The owner also wants to take a report out of the app as a PDF or Markdown file.

## Decision

1. **Assessment first.** The report opens with one long block in everyday words: how it went, what went well, what
   to improve and, for each thing to improve, what to do about it. The headline and this block replace `summary`,
   `actions` and each finding's `tone`. The other blocks follow as one segmented list.
2. **Habit advice.** Heart rate, weight and calories may now carry advice about habits (moving, sleeping, measuring
   regularly) that follows from a change in the reader's own data. **No heart-rate, weight or calorie value is ever
   called good or bad**, and no population figure is used for them. Sleep and activity keep the two figures of
   ADR-042. No diagnosis, medicines, diets, supplements or score.
3. **Export.** The reader chooses PDF or Markdown, and the app hands the file to Android's share sheet. The app sends
   it nowhere itself; the reader picks the destination.
4. **No new dependency.** The PDF is drawn with the platform's `android.graphics.pdf.PdfDocument`. The file is shared
   through `androidx.core.content.FileProvider`.

## Rationale

A reader who does not know the metrics needs a judgement and a next step before the numbers. Habit advice gives the
next step without deciding what a healthy pulse or weight is, which the app cannot know without age, sex or height.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Judge heart rate and weight against general ranges | Closest to medical advice, and the app knows nothing about the reader's body |
| Keep ADR-042's limit | Three report types would say what changed and nothing about what to do |
| Share plain text | The owner asked for a file in PDF or Markdown |
| A PDF library | A new dependency for headings, paragraphs and tables |

## Consequences

- A second exception to "no health data leaves the device": a report the reader exports. `AGENTS.md`, the definition
  and the privacy policy say so in the commit that adds it (P19-35). The consent version does not change: nothing new
  is sent to a provider.
- A shared file is out of the app's control. Wiping the app's data does not remove copies already shared.
- The rule against calling a value good or bad is kept by the prompt and the quality check, not by code.
- Habit advice may weigh on the Google Play review of a health app. P19-21 revisits it.
- The answers are longer: more cost per report, and the on-device model has less room (P19-23 still open).
- The 23 of 26 recorded for P19-30 no longer describes the prompts; the check is run again after P19-32.
