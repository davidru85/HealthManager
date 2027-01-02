# ADR-047: Background sync defaults to one hour

- **Status:** Accepted 2027-01-02 — POT-001 (analysis run `20270102T154119Z`), owner decision quoted below
- **Date:** 2027-01-02
- **Deciders:** project owner
- **Context task:** POT-001
- **Supersedes:** ADR-031 decision 4 (the 4-hour default interval) and, through it, the default of ADR-006.
  ADR-031 decisions 1-3 and 5 (today first, the daily 30-day re-read, no preemption, deletions only through
  the changes log) stay in force, and its rationale and consequences are unchanged.

## Context

ADR-006 (2026-12-13) set the default background interval to **1 hour**. ADR-031 (2026-12-27) raised it to
**4 hours**, on the argument that phase 11 gave the user pull to refresh and the foreground trigger reads on
every open after five minutes, so an hourly background run mostly spends quota on a device whose owner is not
looking.

That argument left the specification split. The product requirements this project is audited against
(`IB-05`) state a background sync of approximately one hour that stays configurable, and the analysis run
`20270102T154119Z` raised the difference as POT-001: the source-of-truth documents, the code
(`DomainConstants.DEFAULT_SYNC_INTERVAL`, `AppSettings.DEFAULT_SYNC_INTERVAL`,
`SettingsKeys.DEFAULT_SYNC_INTERVAL_MINUTES`, the Settings screen's initial value) and the tests all carried
4 hours.

The owner resolved it on 2027-01-02: **background sync defaults to approximately one hour and remains
configurable.**

## Decision

1. **The default background interval is 1 hour.** A new install schedules a one-hour
   `PeriodicWorkRequest` before the user chooses anything.
2. **It stays configurable.** The four choices Settings offers (15 minutes, 1 hour, 2 hours, 4 hours), the
   stored `sync_interval_minutes` key, the `UPDATE` policy and `MIN_SYNC_INTERVAL` (15 minutes) do not change.
3. **A stored choice is kept.** Only an absent value reads the default; a user who picked 4 hours keeps 4
   hours. No migration rewrites an existing `sync_interval_minutes`.
4. Nothing else of ADR-031 changes: the today-first pass, the daily re-read of the previous 30 days, the
   no-preemption rule and the changes-log-only deletions are untouched.

## Rationale

- An hour is the interval the product requirement states, and the audited specification is the one the build
  must match; a documented default that the code contradicts is the defect POT-001 names.
- Health Connect data changes continuously (steps, heart rate, calories) and the changes log keeps the sync
  cheap: a run that finds no change writes nothing. One hour bounds how stale the cache can be on a device
  that was not opened, which is what a health dashboard is judged on.
- The foreground trigger and pull to refresh still cover the open app, so the background interval only
  decides how old the data may be when it is first shown.
- Keeping the four choices means an owner who prefers fewer runs picks 2 or 4 hours; the decision changes the
  default, not the range.

## Consequences

- Android decides the exact time a periodic job runs, so "1 hour" is a floor, not a deadline; V-16 records the
  delay observed on a device.
- A device left alone now runs up to 24 syncs a day instead of 6. Each run reads today for the permitted types,
  then the changes log; the 30-day re-read still happens at most once per local day and type (ADR-031), so the
  extra runs cost the today pass, not a second full re-read.
- Health Connect quota is spent on a device nobody is looking at. That is the trade the owner accepted; the
  foreground throttle (5 minutes) is unchanged and still prevents a second read when the app is opened.
- `AppSettings.DEFAULT_SYNC_INTERVAL` mirrors `DomainConstants.DEFAULT_SYNC_INTERVAL` and both are tested
  against 1 hour, so the two cannot drift.

## Alternatives considered

| Option | Why not |
| --- | --- |
| Keep 4 hours (ADR-031) | Contradicts the stated product requirement; this is the conflict POT-001 records |
| Default to 15 minutes | The minimum WorkManager allows, and four times the runs of the chosen value for a freshness the changes log does not need |
| Default to 2 hours | No source asks for it; it splits the difference without satisfying the stated requirement |
| Drop the configurability to force one value | The requirement says the interval stays configurable, and Settings already offers the range |
