# Phase 19.4: prompts

The texts are the files under `core/ai/src/main/resources/prompts/v2/`, and those files are the only copy.
`prompts/active.txt` names the folder in use, so a new set is a new folder and one line. Tasks: [P19](P19.md),
sections 12 to 16. Decision: [ADR-042](../adr/042-ai-report-context-references-and-format.md).

## 1. How a request is composed

`base` + `screen` + `reference` (night sleep and activity only) + `output` + `DATA:` + JSON. A nap has its own screen
text and no guidance.

| File under `prompts/v2/` | Used by |
| --- | --- |
| `base.txt`, `base-compact.txt` | every request; `compact` is the on-device model |
| `screens/<name>.txt` | one per row of section 4 |
| `reference/sleep.txt` | `dashboard`, `trend-sleep`, `sleep-night` |
| `reference/activity.txt` | `dashboard`, `trend-exercise`, `exercise-session` |
| `output.txt`, `output-compact.txt` | every request; both require `summary` and the detailed `assessment` |

## 2. Sources of the general guidance (the only population values)

Sources read on 2027-01-01: Watson et al., AASM and Sleep Research Society joint consensus statement, *Sleep* 2015;
38(6):843-844; WHO fact sheet "Physical activity", <https://www.who.int/news-room/fact-sheets/detail/physical-activity>.

## 3. What every prompt now requires (phase 20, ADR-045)

`base.txt` and `base-compact.txt` ask for two separate texts: a `summary` of 1 to 2 sentences and at most 200
characters, with at most one figure, that stands on its own; and the detailed `assessment` with the screen's length.
Every `screens/<name>.txt` has one numbered step for the summary and one for the assessment, in the screen's own
words. The rules they all share:

1. The summary states the main observation and its everyday meaning, and no advice unless one clear, low-effort
   action follows from the data.
2. The assessment gives, per finding, the observation, the comparison with the reader's own usual when one exists,
   and why it matters in daily life; a necessary term is explained the first time.
3. Device data is approximate and may be incomplete; a missing value is not zero; age, sex, symptoms, goals,
   whether the person was awake, and causes are never inferred.
4. Comparisons use the reader's own baseline only when it exists and the periods are comparable; too little history
   is said, not filled in; small differences are ordinary variation; more is not automatically better.
5. Advice follows from a stated finding, is optional and concrete, and leaves `toImprove` empty when no useful action
   follows. No treatment, supplement, diet, calorie restriction or numerical target the data does not supply.
6. Co-movement is not causation: a `connection` finding needs at least 14 shared days and says only that the two
   measures changed together.
7. `reference` carries general guidance and nothing else; a nap has no sleep reference, and activity guidance is
   never reported as met or not met because intensity is unknown.

`output-compact.txt` no longer shows a fixed `"topic":"sleep"` example, which taught the on-device model a wrong
topic; it lists the nine topics and the four comparison values instead.

## 4. Changing a text

Edit the file, run `./gradlew :core:ai:testDebugUnitTest`, and update the golden files under
`core/ai/src/test/resources/prompts/` (one full and one compact per screen), which show each request exactly as sent.
The placeholders are `{language}` (its English name) and `{nativeLanguage}` (its own name). `language.txt` closes
every request, after the data; `translate.txt` is the on-device second pass (ADR-044). The answer format in `output.txt` and `output-compact.txt` must stay in
step with `AiAnswerSchema` and `AiAnswerParser`.
