# ADR-032: History is loaded on demand from the end of each list

- **Status:** Accepted 2026-12-27 — P15-01. Owner: "I accept ADR-031 and ADR-032 as written"
- **Date:** 2026-12-27
- **Deciders:** project owner
- **Context task:** P15-01

## Context

ADR-030 imported a year for a type the moment its list was opened. Opening six lists in a row asked for six
years of Health Connect data the user may never scroll to, and each year competed with the today read of
ADR-031 for quota and for the single run slot. The same decision left a Settings "History range" control that
no longer controlled anything the user could see: opening a list overrode it.

After a manual review on 2026-12-27 the owner asked for history to be loaded when the user reaches for it, and
for the depth already loaded to be remembered.

## Decision

1. **Every list shows 30 days** by default: today plus the 30 previous local days, newest first, or the depth
   that type already holds if a previous version imported more.
2. **A "Load more" button ends each list.** First press: 90 days for that type. Second press: 365 days. Then
   the button disappears. The button is shown even when the older stretch may be empty; after a level is
   loaded it moves to the next one or disappears.
3. **The loaded depth is remembered per type**, across restarts, in the settings DataStore. The importer uses
   the depth the user requested; the list shows the depth that has finished importing.
4. **The history permission is requested by the button.** Without it the button asks for history access; if
   the user denies it, the button is hidden. A grant made later in Settings brings it back.
5. **The "History range" setting is removed.** The list buttons are the only control of depth.
6. **Charts and detail screens show what Room already holds**; they never request older data.
7. Opening a list **imports nothing**. A type that already holds more than 30 days keeps it and shows it.
8. No Room schema change: the requested depth, the loaded depth and the declined flag live in DataStore. The
   old `full_history_types` flag is migrated on read into "one year".

## Rationale

- The user pays for history when they ask for it, not when a screen loads.
- A depth per type matches the data: a year of steps is useful, a year of heart-rate samples is quota and
  storage; the button lets the user choose differently per list.
- The requested/loaded pair makes an interrupted load resumable from the list: the button shows a spinner while
  the requested depth is above the loaded one, and the list keeps the rows it already had.
- Removing the setting removes a control that could not agree with the actual state of any list.

## Consequences

- Nothing older than 30 days is read without a tap. A fresh install holds 30 days per type; the lists show 30
  days and a button.
- A type that already imported a year (ADR-030) is migrated to "one year requested and loaded", so the update
  shows the same rows it showed before and hides the button.
- While a load runs, its list shows a spinner at the bottom and keeps the visible row in place as the new rows
  are appended.
- A load that fails leaves the loaded depth unchanged and the button returns; there is no error dialog, per
  the non-blocking error rule.
- Without the history permission, Health Connect only exposes 30 days before the first grant, so the buttons
  can only load what that permission allows; a device that refuses it forever keeps 30 days.
- The charts and the detail screens do not widen the window, so a detail screen for an old day only exists if
  the list loaded that deep.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Keep ADR-030 and open the list at a year | What the owner rejected: opening a list is not a request for a year |
| Keep the setting and add buttons | Two controls for one value that can disagree |
| Three fixed levels per type in Settings | The user wants the depth where they read the data, not in a settings screen |
| A Room column per depth | A schema change for a preference the DataStore already holds |
