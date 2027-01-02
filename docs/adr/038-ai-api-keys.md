# ADR-038: Provider keys are built in now and become user keys before production

- **Status:** Accepted — the owner merged the Phase 19 specification (PR #206) on 2026-12-31
- **Date:** 2026-12-31
- **Deciders:** project owner
- **Context task:** P19-01

## Context

Cloud providers need an API key. The owner is initially the only user.

## Decision

1. ~~**Now:** the keys are read from `local.properties`, then the environment, into `BuildConfig` of `:app`.~~
   **Replaced by decision 4 on 2027-01-02 (P19-20).**
2. **Before Google Play production:** each user enters their own key in Settings, stored encrypted with an
   Android Keystore key; the build-time fields and the `local.properties` entries are removed (P19-20).
3. Providers read keys only through the `AiKeyProvider` port, so step 2 replaces one binding.
4. **Step 2 is done (2027-01-02):** no provider key is a `BuildConfig` field any more; `verifyProjectRules` fails a
   build that adds one back. Each reader types their key in Settings, one masked field per cloud provider, and
   `EncryptedAiKeyStore` stores it as AES-256-GCM ciphertext under the `healthmanager_ai_keys` Keystore alias, in
   the same DataStore the wipe clears. Settings shows only the last four characters, and only when the key is long
   enough for that to say little. The on-device provider has no key. A key the Keystore can no longer open reads as
   absent and its ciphertext is dropped, with the class of the failure kept beside it, never any part of the key.

## Consequences

- **A key built into an APK or AAB can be extracted by anyone who has the file.** That risk is gone with decision
  4: the artifact carries no key and every install stores its own. The owner still has to rotate the three keys
  that earlier builds contained (`docs/user_actions.md`).
- Keys are never committed or logged. A saved key's ciphertext never leaves the device through a backup either:
  `data_extraction_rules.xml` excludes the `datastore` domain from both cloud backup and device transfer, so the
  ciphertext is not carried to another phone, where the Keystore key could not open it anyway.
