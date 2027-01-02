# ADR-031: Today first, previous 30 days once a day, 4-hour default

- **Status:** Accepted 2026-12-27 — P15-01. Owner: "I accept ADR-031 and ADR-032 as written".
  Decision 4 (the 4-hour default interval) is **superseded by ADR-047** (2027-01-02): the default is one hour.
  Decisions 1-3 and 5 stay in force.
- **Date:** 2026-12-27
- **Deciders:** project owner
- **Context task:** P15-01

## Context

Every run reads Health Connect type by type (ADR-030): the steps' yesterday, then calories' yesterday, then
sleep's yesterday, and so on. The dashboard needs **today** for all six types, and today is the last thing
the run reaches for the last type, after six initial imports and their 7-day blocks. On a first open, or after
a day without opening the app, the figure the user looks at is the one that arrives last.

The run also repeats the same 30 days every time a type's import re-opens, without asking whether that stretch
was already read today.

The 1-hour default of ADR-006 was chosen when the sync was the only way to see new data. Since phase 11 the
user can pull to refresh, and the foreground trigger already reads on every open after five minutes, so an
hourly background run mostly spends quota on a device whose owner is not looking.

## Decision

1. **Every run starts by reading today** for every permitted type, from the start of the local day to now, as
   a time-range read that applies records without moving the changes token and without writing an import
   cursor. It is followed by the normal per-type sync.
2. **The previous 30 days, today excluded, are re-read at most once per local day and per type**, after the
   per-type sync, with the same token-preserving read. A failed read leaves the day unmarked, so a later run
   the same day retries it.
3. **No preemption.** One run at a time, as today. An open that arrives while a 3-month or a 1-year load is
   running waits for it to finish instead of cancelling it.
4. **The default background interval is 4 hours.** A frequency the user already chose is kept; the choices
   offered (15 minutes, 1 hour, 2 hours, 4 hours) and WorkManager's minimum do not change.
5. **Deletions still arrive only through the changes log.** A time-range read never deletes a local row.

## Rationale

- Today's read is six small range queries, cheaper than any 7-day block of an initial import, and it is the
  only part of the run the user is looking at.
- The read is a separate pass instead of an import window change, so it cannot reopen an import, move the
  import cursor, or disturb a resumed import. A second path that re-imports today would have to reproduce the
  six page mappings and their cursors.
- Reading without the token keeps the token contract of ADR-016 (SC-16) and the "token first" rule: the token
  is requested only for a type that has none, and re-reading records it already delivered is idempotent.
- Once a day matches the granularity of the data: a day older than yesterday is not expected to change, and
  the changes log brings any correction as soon as it happens.
- 4 hours is the longest choice Settings already offers, so no new control is needed; the foreground trigger
  and pull to refresh cover the case where the app is open.

## Consequences

- Today is visible first for every type, so a fresh install shows the dashboard before the first 7-day block
  of the second type has been applied.
- Some records are read twice in a day: once by the per-type sync (the changes log, or the import block that
  covers today) and once by the today pass. Writes are idempotent; the cost is time and quota.
- The recent pass re-reads 30 days once per day. Without the history permission the window is clipped to the
  30 days Health Connect allows, so it never asks for a day it cannot see.
- Each new trigger adds a pass to every run; a run that is already throttled keeps its five-minute window
  (T2 of `docs/tasks/P15.md`), so opening the app twice inside five minutes still reads nothing.
- A background run needs `READ_HEALTH_DATA_IN_BACKGROUND`, and Android decides its exact time: a "4-hour"
  interval is a floor, not a deadline. V-16 records the delay observed on the device.
- The read-only passes never mark a type successful or failed, never reconcile and never delete: those remain
  the changes-log path's job.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Reorder the types so the one the user looks at comes first | There is no single one: the dashboard shows all six |
| Cancel the running import when the app opens | Loses the cursor work and the blocks already read; the owner ruled it out (D2) |
| Reorder the per-type import to read today's block of every type before yesterday's block of any | The import is per type and resumable per type; interleaving it breaks `import_cursor` |
| Keep the 1-hour default | More runs for the same freshness the foreground trigger already provides |
