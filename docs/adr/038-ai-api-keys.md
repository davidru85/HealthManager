# ADR-038: Provider keys are built in now and become user keys before production

- **Status:** Accepted — the owner merged the Phase 19 specification (PR #206) on 2026-12-31
- **Date:** 2026-12-31
- **Deciders:** project owner
- **Context task:** P19-01

## Context

Cloud providers need an API key. The owner is initially the only user.

## Decision

1. **Now:** `GEMINI_API_KEY`, `CHATGPT_API_KEY` and `OPENROUTER_API_KEY` are read from `local.properties`, then
   the environment, into `BuildConfig` of `:app`. An empty key makes that provider unavailable.
2. **Before Google Play production:** each user enters their own key in Settings, stored encrypted with an
   Android Keystore key; the build-time fields and the `local.properties` entries are removed (P19-20).
3. Providers read keys only through the `AiKeyProvider` port, so step 2 replaces one binding.

## Consequences

- **A key built into an APK or AAB can be extracted by anyone who has the file.** While decision 1 holds,
  every build handed to another person (the P21-03 closed track included) carries the owner's keys. Building
  with the three entries empty produces a keyless artifact.
- Keys are never committed or logged.
