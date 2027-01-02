# Architecture decision records

All decisions are closed (decided 2026-12-13; ADR-020 added 2026-12-13; ADR-021 added by P0-04; ADR-023 added 2026-12-14; ADR-024..ADR-026 written and accepted by P11-01 on 2026-12-19 and 2026-12-20; ADR-031 and ADR-032 written and accepted by P15-01 on 2026-12-27; ADR-035 written 2026-12-29 for POT-001; ADR-047 written 2027-01-02 for POT-001 of run `20270102T154119Z`). Do not reopen without the user; to change one, supersede it with a new ADR.

| ADR | Decision | Status |
| --- | --- | --- |
| [001](001-distribution.md) | Distribution | Accepted |
| [002](002-relationship-with-healthmanager.md) | Relationship with HealthManager | Accepted |
| [003](003-minsdk.md) | minSdk | Accepted |
| [004](004-room-version.md) | Room version | Accepted |
| [005](005-connect-client-version.md) | connect-client version | Accepted |
| [006](006-background-sync-frequency.md) | Background sync frequency | Superseded in part by ADR-031 (2026-12-27) and again by ADR-047 (2027-01-02): 1 hour by default |
| [007](007-background-permission-denied-or-unavailable.md) | Background permission denied or unavailable | Accepted |
| [008](008-deduplication-for-sleep-exercise-heart-rate-and-weight.md) | Deduplication for sleep, exercise, heart rate and weight | Accepted |
| [009](009-history-depth.md) | History depth | Amended by ADR-032 (2026-12-27): the depth is loaded from each list |
| [010](010-database-encryption.md) | Database encryption | Accepted |
| [011](011-heart-rate-sample-retention.md) | Heart rate sample retention | Accepted |
| [012](012-sleep-day.md) | Sleep day | Accepted |
| [013](013-naps-and-split-nights.md) | Naps and split nights | Accepted |
| [014](014-primary-calories-figure.md) | Primary calories figure | Accepted |
| [015](015-data-after-revoking-permissions.md) | Data after revoking permissions | Accepted |
| [016](016-units.md) | Units | Accepted |
| [017](017-product-questions-and-mvp-scope.md) | Product questions and MVP scope | Accepted |
| [018](018-duplicates-across-sources-cross-cutting.md) | Duplicates across sources (cross-cutting) | Accepted |
| [019](019-background-sync-cross-cutting.md) | Background sync (cross-cutting) | Accepted |
| [020](020-module-per-data-section.md) | One feature module per data section | Accepted |
| [021](021-non-functional-requirements.md) | Non-functional requirements | Accepted |
| [023](023-compile-sdk-37.md) | compileSdk 37 | Accepted |
| [022](022-charts-library.md) | Charts library: Vico 3.2.0 | Superseded by ADR-029 (2026-12-24): the charts are `Canvas`, no dependency |
| [024](024-hourly-aggregates.md) | Hourly aggregates are stored in Room | Accepted 2026-12-20 — P11-01 |
| [025](025-list-and-detail-screens.md) | Lists and detail screens live in `:feature:metrics` | Accepted 2026-12-20 — P11-01 |
| [026](026-sleep-list-recorded-sessions.md) | The sleep list presents recorded sessions | Accepted 2026-12-20 — P11-01 |
| [027](027-resting-heart-rate-rule.md) | The day's resting heart rate is the mean of its readings | Accepted 2026-12-21 — P5-14 |
| [028](028-version-code-bumped-only-on-deployment.md) | `versionCode` is bumped only when a build is deployed | Accepted 2026-12-21 — POT-001, POT-004 |
| [029](029-warm-visual-language.md) | Warm visual language from the Stitch reference | Accepted 2026-12-24 — P13-01 |
| [030](030-two-tier-history-sync.md) | Two-tier history sync: 30 days first, the full range when a list is opened | Superseded by ADR-032 (2026-12-27) |
| [031](031-today-first-and-daily-recent-read.md) | Today first, previous 30 days once a day, 4-hour default | Accepted 2026-12-27 — P15-01; decision 4 (4-hour default) superseded by ADR-047 (2027-01-02) |
| [032](032-history-on-demand.md) | History is loaded on demand from the end of each list | Accepted 2026-12-27 — P15-01 |
| [033](033-heart-rate-chunked-transactions.md) | Heart rate applies a page in chunks and saves the token after the page | Accepted on merge of P16 16.1 — P16-02 |
| [034](034-lists-and-details-per-type-module.md) | Lists and details live in their type module, shared UI in `:core:ui` | Accepted on merge of P16 16.1 — P16-02 |
| [035](035-version-code-starts-above-v1.md) | `versionCode` starts at 3, above the last v1 build | Accepted 2026-12-29 — POT-001; supersedes ADR-028's starting value, not its deployment policy |
| [036](036-m3-expressive.md) | Material 3 Expressive, tonal surfaces and navigation transitions | Accepted 2026-12-30 |

ADR-001..ADR-020 were reviewed decision by decision against `docs/HealthManager_definition.md` (P0-01, 2026-12-14); each Decision section matches its row in the definition's Decisions table. ADR-021 (non-functional requirements) is added by P0-04 and ADR-022 (charts) by P8-02.

ADR-037..ADR-040 (Phase 19, AI analysis): [037 providers](037-ai-providers-and-routing.md), [038 keys](038-ai-api-keys.md), [039 entry points](039-ai-entry-points.md), [040 data and consent](040-ai-data-and-consent.md).

[ADR-041](041-ml-kit-diagnostics.md): the on-device library's own diagnostics are accepted and declared.

[ADR-042](042-ai-report-context-references-and-format.md) : AI report context, reference values,
structured answer and replaceable prompts; amends ADR-040.

[ADR-043](043-report-assessment-and-export.md) (Accepted): an assessment at the top of the report, habit advice and
export through the share sheet; amends ADR-042.

[ADR-044](044-report-language-is-verified.md): a report's language is verified on the device, and a report in another
language is never shown.

[ADR-045](045-brief-and-expandable-ai-report.md) (Accepted): each report opens with a short, plain-language summary;
the user can expand the complete analysis, and both export formats always retain the full report.

[ADR-046](046-owner-only-ai-terms-accepted.md) (Accepted): the three provider gaps — Play's report control, the
Gemini consumer-use terms and OpenAI with a reader's key — are accepted for an owner-only build and tracked as
P19-37, P19-38 and P19-39; any distribution reopens the decision.

[ADR-047](047-background-sync-defaults-to-one-hour.md) (Accepted 2027-01-02): the background sync defaults to one
hour and stays configurable; supersedes decision 4 of ADR-031 (4 hours), whose today-first, daily-30-day and
no-preemption decisions stay in force.

## Template

Copy any ADR above. Sections: Context, Decision, Rationale, Consequences. Statuses: Proposed, Accepted, Superseded by ADR-NNN.

Note: references like `ADR-8` in the text mean ADR-008 (numbers match the decision No. in the definition).

ADR-024, ADR-025 and ADR-026 were accepted by the owner on 2026-12-20 (P11-01, step 4). The phase-11 items
that depend on them are unblocked from that date.
