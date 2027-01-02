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

## 3. Changing a text

Edit the file, run `./gradlew :core:ai:testDebugUnitTest`, and update the golden files under
`core/ai/src/test/resources/prompts/` (one full and one compact per screen), which show each request exactly as sent.
The placeholders are `{language}` (its English name) and `{nativeLanguage}` (its own name). `language.txt` closes
every request, after the data; `translate.txt` is the on-device second pass (ADR-044). The answer format in `output.txt` and `output-compact.txt` must stay in
step with `AiAnswerSchema` and `AiAnswerParser`.
