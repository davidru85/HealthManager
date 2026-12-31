# ADR-041: Accept the on-device library's diagnostics

- **Status:** Accepted — chosen by the owner on 2026-12-31
- **Date:** 2026-12-31
- **Deciders:** project owner
- **Context task:** P19-09, before P19-12

## Context

`com.google.mlkit:genai-prompt` runs the model on the phone, and by the
[ML Kit disclosure](https://developers.google.com/ml-kit/android-data-disclosure) it also sends Google
diagnostics and usage data on its own: per-installation identifiers, device and app information, performance
figures and input and output sizes. The disclosure does not list their content and documents no opt-out. This
contradicts "nothing else is sent anywhere".

## Decision

Keep the on-device provider and declare that transmission in the privacy policy and the Data safety form
(P19-18). The alternatives were removing the provider, so that every report went to a cloud, or looking for an
undocumented way to switch the transmission off.

## Consequences

The on-device path keeps health values on the phone, but the app is no longer free of automatic transmissions.
No health value may be added to what is sent. A later change to what the library collects reopens this decision.
