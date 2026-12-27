# ADR-010: Database encryption

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Options considered: None or SQLCipher.

## Decision

SQLCipher prepared from v1 and enabled before handing the app to contacts; database always excluded from backups.

## Rationale

Auto Backup could copy the database to the cloud and a compromised device exposes it. The random key is protected by Android Keystore without requiring an unlocked device so background sync keeps working.

## Consequences

The `SQLiteDriver` is injected with Hilt from v1. Enabling it (phase 9) deletes the unencrypted DB and resyncs. If the key is lost: delete DB and resync from Health Connect.

The key is lost only when decryption fails with `AEADBadTagException` (the ciphertext cannot be authenticated with this key) or `KeyPermanentlyInvalidatedException` (the Keystore invalidated it). Any other `GeneralSecurityException`, including one from `KeyStore.getKey`, is treated as transient: it propagates and the next process start retries instead of destroying cached history (POT-001, 2026-12-27).
