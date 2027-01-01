# ADR-044: A report's language is verified, never assumed

- **Status:** Accepted — requested by the owner on 2027-01-01
- **Date:** 2027-01-01
- **Deciders:** project owner
- **Context task:** P19-36
- **Amends:** ADR-037 (what happens in automatic mode when a provider fails).

## Context

The owner saw cloud reports arrive in the phone's language and on-device reports arrive in English. Every prompt
already named the language. Google's pages for the ML Kit Prompt API, read 2027-01-01, name no supported language and
no request option for one.

## Decision

**No report is shown in a language other than the reader's**, whoever wrote it.

1. **Order.** The prompt names the language at the start and again after the data, in English and in the language
   itself.
2. **Verify.** The app detects the language of every answer with Android's `TextClassifier`, on the device. The whole
   report must read as the phone's first language, and no text of 20 characters or more may clearly read as another.
3. **Translate.** If the on-device answer fails, the on-device model is asked once to translate it, and the result is
   verified again.
4. **Refuse.** A report that still fails is `WrongLanguage`: it is not shown. Automatic mode goes on to the next
   provider the user has allowed.
5. **Fail closed.** If the detector cannot tell the language of the report, the report is refused.

## Rationale

A prompt can only ask. Only a check in code can promise. The platform detector needs no new dependency, no download
and no network.

## Alternatives considered

| Option | Why not |
| --- | --- |
| A stronger prompt alone | Nothing guarantees a small model follows it |
| ML Kit Translate for the on-device report | A new dependency and a model download per language. Worth taking if step 3 fails often |
| ML Kit Language ID | A new dependency for what the platform already does |
| System instructions of the Prompt API | They need Gemini Nano v3 or later and promise nothing about language |

## Consequences

- The promise is about what is shown, not that the phone's model can always deliver: it may end in "could not be
  written in your language". How often is unknown until it is tried on a supported phone.
- A translation pass doubles the on-device time and battery use for that report.
- A mistake of the detector hides a correct report. It fails on the safe side and "Try again" remains.
- Regional variants and scripts (such as traditional against simplified Chinese) are ordered but not verified: the
  check compares the language only.
- Titles are judged together, and texts under 20 characters only as part of the whole.
