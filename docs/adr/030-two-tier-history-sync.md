# ADR-030: Two-tier history sync (30 days first, the full range when a list is opened)

- **Status:** Superseded by ADR-032 (2026-12-27)
- **Date:** 2026-12-26
- **Deciders:** project owner
- **Context task:** P14-01

## Context

The first sync imports the whole configured history range (365 days by default, ADR-009) for all six types,
one type after another, and recomputes the daily totals only after a type's last 7-day block. The user sees
nothing useful until a type has finished, and the last type waits for the five before it.

After a manual review on 2026-12-26 the owner asked for this:

1. Right after the grant, synchronise only the last 30 days and show them on the main screen.
2. When the user opens a list, show the 30 days that are already stored at once, and import the full 365 days
   of that type in the background.
3. Every list is sorted newest first.

## Decision

1. **The automatic import covers 30 days** for every type, whatever the history setting says.
2. **Opening a list asks for that type's full history.** The request is persisted as a per-type flag in the
   settings DataStore (`full_history_types`). There is no schema change.
3. **A type's target range is:** the configured history range (365 days by default) if the type is flagged,
   otherwise the smaller of the configured range and 30 days. A type whose stored import window is already
   longer than 30 days counts as flagged, and is flagged, so an existing install keeps its depth.
   Without the history permission the range stays capped at 30 days, as before.
4. **The existing re-open mechanism does the import.** `reopenImportIfWindowWidened` sees that the target
   range is now longer than the stored window and re-imports from now back to the target range, in 7-day
   blocks, newest first, resumable.
5. **Each 7-day block is aggregated and resolved before the next one is read**, so data appears in the lists
   and on the dashboard block by block. This is what SC-05 already required.
6. **The request runs in the application scope**, not in a ViewModel scope, so leaving the list does not
   cancel it.
7. **The calories list reads 365 days**, like the other lists. This replaces the calories part of answer Q7
   of P11-01 (30 days).
8. **The one-shot hourly backfill covers 30 days** for both hourly types. Days older than that get their
   hourly rows from the import's own drain. This amends point 3 of ADR-024's decision.

ADR-009 is unchanged: the history permission is still optional and the default range is still one year. What
changes is when that year is read.

## Rationale

- Reusing the re-open path means one import algorithm, already tested for resume, paging and window changes,
  for both tiers. A second "older blocks only" importer would duplicate six page mappings.
- A DataStore flag avoids a Room migration for one boolean per type.

## Consequences

- While a type's full history is loading, its phase is `IMPORTING`: its card and its Settings row show
  progress and keep their cached content.
- The re-import reads the newest 30 days a second time. Writes are idempotent, so this only costs time.
- While a type's full history is loading, **its new changes are applied when the import finishes** (the
  changes token is kept), and because only one sync runs at a time, a pull to refresh or "Sync now" joins the
  running import and stays busy until it ends.
- Types still import one after another. A list opened while another type's year is loading waits for that
  run to end before its own year starts.
- The dashboard only has 30 days until a list is opened. The weight card shows no value if the last weigh-in
  is older than 30 days and the weight list was never opened.
- If the app is in the background without the background read permission, the import stops and resumes on the
  next foreground entry. That is the same as an interrupted initial import today.
- Per-block aggregation makes more Health Connect calls (about 53 aggregate calls per aggregate type and
  year, instead of about 12). The quotas are unpublished; a quota failure leaves the cursor and the next run
  resumes (V-15).
- Without the history permission nothing older than 30 days before the first grant can be read; the lists
  then show only what is stored.

## Alternatives considered

| Option | Why not |
| --- | --- |
| A separate importer for the older blocks that leaves the incremental sync running | Duplicates the six import paths and needs new cursor columns and a migration |
| Start the request from the list ViewModel's `init` | Forbidden (AGENTS.md), and leaving the screen would cancel the import |
| Import 365 days in the background right after the first 30 | Not what the owner asked: the full year is loaded for the category the user opens |
| Keep the calories list at 30 days | The owner's request names calories among the categories with the full year |
