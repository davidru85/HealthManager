# ADR-037: AI reports use an on-device model and cloud providers

- **Status:** Accepted — the owner merged the Phase 19 specification (PR #206) on 2026-12-31
- **Date:** 2026-12-31
- **Deciders:** project owner
- **Context task:** P19-01

## Context

The definition always placed LLM analysis after the MVP, "integrating several LLMs as in the previous app".
The previous app (commit `fcc8466`) tried Gemini Nano on the device and then Gemini, OpenAI and OpenRouter.
On 2026-12-31 the owner chose to keep that shape for Phase 19.

## Decision

1. Four providers: on-device (ML Kit GenAI Prompt API), Gemini, OpenAI and OpenRouter.
2. In **Automatic** mode the order is on-device, Gemini, OpenAI, OpenRouter; the first success wins.
3. The user may instead pick one available provider. A picked provider never falls back to another.
4. No request leaves the device without the cloud consent of ADR-040. Without it, Automatic means on-device only.
5. New modules `:core:ai` (providers, prompts, HTTP) and `:feature:insights` (report screen). Both depend only
   on `:core:model` and `:core:domain`, plus `:core:designsystem` and `:core:ui` for the feature.
6. The app gains the `INTERNET` permission. This ends the v1 invariant "no health data leaves the device" for
   the consented cloud path only.
7. AI reports do not wait for the product questions (X-02) and are built before the Google Play release (SC-85).

## Rationale

The on-device model keeps data local where the phone supports it; the cloud covers every other phone and
long histories, since the on-device context is about 4,000 tokens.

## Consequences

- New dependencies (Ktor, kotlinx.serialization, ML Kit GenAI Prompt), added in P19-09 with `docs/VERSIONS.md`.
- `tools/inspect-release-aab.rb`, the privacy policy, the Data safety form and `AGENTS.md` change.
- Model ids are configuration, verified on a date and recorded (P19-02), because providers retire them.
