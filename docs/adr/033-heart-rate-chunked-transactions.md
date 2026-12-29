# ADR-033: Heart rate applies a page in chunks and saves the token after the page

- **Status:** Accepted — on merge of P16 sub-phase 16.1 by the owner
- **Date:** 2026-12-29
- **Deciders:** project owner (P16-02, decision D01 and D10)
- **Context task:** P16-02

## Context

`SyncEngine` receives one changes page per type and applies it through the type's syncer. The rule
in `AGENTS.md` principle 3 was written for pages of small records: a change page's data, its dirty
days and its new token commit in one Room transaction.

Heart rate breaks that assumption. One page can carry hundreds of series, each with dozens of
samples, and the previous app is remembered for a navigation delay after a large read (finding
F-031). The analysis run `20261228T161529Z` recorded the finding, proposed applying a page in chunks
(`REC-001`), and could not measure whether chunking fixes the delay, because the delay was never
reproduced under the profiler (`POT-001`).

The owner approved `REC-001` **without measuring** (decision D01) and decided, in the same answer,
that the token keeps being saved after the whole page (decision D10).

## Decision

1. A heart-rate page is applied in several Room transactions of at most 50 series each. Each
   transaction enqueues its own dirty days.
2. Records that carry samples for an already condensed day are all applied in one transaction, so
   two series that share a 5-minute slot cannot drop each other.
3. The changes token is saved after the whole page was applied, in its own write (this was already
   the code: `HeartRateSyncer.incremental`). Applying a page twice leaves the same database, so an
   interruption repeats a page and never skips one.
4. This relaxes `AGENTS.md` principle 3 **for heart rate only**.

## Rationale

- A page that cannot be applied in one transaction without a visible stall is better applied in
  bounded pieces than in a single long write that blocks every reader for its duration.
- Keeping the token save separate from the data is safe precisely because the apply is idempotent:
  a crash after the last chunk and before the token write repeats the page, and the conditional
  upsert keyed by `hc_id` makes the repeat a no-op.
- Splitting a single series is not an option: sample replacement is per series, so a series is the
  smallest unit that can be written without losing the previous version.
- Condensed days must stay in one transaction because the bucket merge reads the current buckets
  and writes them back; two chunks writing the same 5-minute slot would each see the old bucket.

## Alternatives considered

| Alternative | Why not |
| --- | --- |
| Keep one transaction for the whole page | The page can be arbitrarily large; the delay F-031 describes is the symptom, and the owner accepted chunking without waiting for the profile |
| Several chunks with a connection pool for readers | Not available with the current SQLCipher setup: `DatabaseFactory` calls `setSingleConnectionPool()`, one writer and no concurrent readers |
| Apply each series in its own transaction | Thousands of transactions per page, each with its own commit; the per-series granularity is what causes the bucket race this ADR has to prevent |
| Save the token after every chunk | A token saved after chunk 3 of 5 skips chunks 4 and 5 forever; the token must describe the whole page |

## Consequences

- A reader can observe part of a page: some series of a page are stored while others are not yet.
- Retention running between two chunks can condense a day that the next chunk also writes. This is
  the same window that already exists between two pages, and it is covered by the condensed-day
  re-read of P16-11.
- The change was not measured against F-031. Whether chunking removes the navigation delay is still
  unknown; it becomes a device observation in P16-28.
- `AGENTS.md` principle 3 carries the exception in its own sentence so the relaxation is visible
  where the rule is read.

## Verification

- `HeartRateApplierTest` proves the chunk boundary: a zone lambda that throws on its fourth call
  leaves two chunks stored with their days queued.
- The same test file proves that applying a page twice leaves the database identical, and that two
  late series sharing a slot both survive.
- `docs/SYNC_ENGINE.md` section 2 states the chunk size and the token order.
