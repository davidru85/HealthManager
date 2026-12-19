# Post-MVP (X items): planning contracts

**Non-executable until separately specified and approved (SC-40/SC-62).** X-01..X-05 are post-MVP planning inputs, not implementation tasks. Do not create production code, dependencies, modules, schema changes, releases, external accounts or tests for them from this file. Do not silently choose a product question, chart/module architecture, LLM/provider/data-sharing policy, legal disclosure, crash-reporting policy or rollout strategy.

## X-00 Detailed-specification and approval protocol

**Prerequisites for planning only:** the existing `[ ]` X-01..X-05 lines remain in `BACKLOG.md`; no duplicate `X-nna` status lines are created. The user explicitly asks to plan one named X item. Its prerequisites below are `[x]`, except where a section explicitly allows parallel product/legal research.

**Deliverable:** one `docs/tasks/X-<nn>.md` for that item, following `docs/tasks/README.md` §1 and containing Goal, exact item-ID Depends on, Read first, complete Files, APIs/data contracts, ordered Steps, named behavioral Tests, scoped Verify commands with expected results, User action required gates, Done when, Do not and Stop and ask if. The detailed file resolves every question in the corresponding section below; unresolved external/product/legal inputs are listed as hard stops, not replaced by guesses or placeholders.

**Approval protocol:**
1. X-00 prepares the detailed specification only. It must not contain no-op production implementations, intentionally red tests, sample keys/URLs presented as real values, or instructions to start implementation before approval.
2. **User action required:** user reviews the entire per-item file and explicitly approves the exact scope/contracts. Product, legal, privacy, module/dependency and external-service decisions need their own named approvals; approval of a UI sketch is not approval of an LLM or release.
3. Only after approval, record `Spec approved <date>` beside the existing stable ID (`X-01`, etc.) in `BACKLOG.md`; leave its checkbox `[ ]` until implementation actually starts under the normal protocol. X-00 itself may close for that specification. Status stays only in the existing backlog row; never add a second row or move status into `X.md`.
4. Implementation then follows `docs/tasks/README.md` §1 and the approved file. Any later contract change returns the item to planning and requires user review.

**X-00 acceptance for each detailed spec:** all prerequisite IDs verified; all section questions answered or represented as explicit pre-implementation user gates; every changed file/test/command listed; no ambiguous external actions; user approval recorded in the detailed file; no implementation performed by X-00.

---

## X-01 Per-type detail screens (7/30/90-day chart + accessible list)

**Scope note (2026-12-19):** the list and detail screens are planned and specified as phase 12
(`docs/tasks/P12.md`, P12-09..P12-18): a list per type plus a detail for steps, sleep and exercise, **without** a
7/30/90 selector. This item stays `[ ]` until those items are merged; it then closes as delivered by that phase,
or is re-scoped to the range selector alone. Do not plan the screens twice.

**Planning prerequisites:** P11-03 (MVP distributed), all P2-07 pass-through/card use cases, P8-02 ADR-022, P8-08/P8-09, P9-02 units/source behavior, P10-04 accessibility, and **phase 12 merged** (`P12-09..P12-18`): the lists and details exist and DESIGN §6.3 is now specified in `docs/tasks/P12.md`, so X-00 plans only what phase 12 left out, namely the 7/30/90 selector and any extra per-type visualisation. M2 alone is not a sufficient item dependency.

**Required deliverables in `docs/tasks/X-01.md`:**
- Exact route/state/module/navigation file list, chart mappers/components, EN/ES strings, app navigation bindings and test files. If `:feature:metrics` is selected, explain its shared UI without feature-to-feature dependencies; if per-type modules are selected, identify each changed module and any superseding ADR-020 change requiring approval. The user chooses; the agent does not default silently.
- Domain range contract using existing `ObserveDailyStepsUseCase`, `ObserveCaloriesUseCase`, `ObserveExerciseUseCase`, `ObserveSleepUseCase`, `ObserveWeightUseCase`, `ObserveHeartRateUseCase`: inclusive `today-(N-1)..today`, N=7/30/90, injected `Clock`/`ZoneId`; no Health Connect reads or new repository totals. Missing days stay missing, never zero. Define sleep wake-date and cross-midnight behavior, exercise ordering, weight latest/empty days, and HR daily/bucket behavior.
- Per-type visualization: steps/calories per-day bars, exercise session list/timeline, sleep night bars plus naps, weight line/points, heart-rate daily range line/bars. Every chart has a text summary and an equivalent scrollable per-point/session list with localized units/dates; chart color is never the sole carrier.
- UI states: Loading until first Room emission, Content, NoData, partial range, PermissionMissing with/without cache, Importing with cache/progress, Failed/stale via existing dashboard conventions. Dashboard cards become clickable only in this item; back returns to the same Dashboard scroll/state; no deep links unless user separately requests them.
- Accessibility, landscape/foldable/large-font and reduced-motion layouts; range selector semantics; 48 dp targets; chart summaries and list navigation.

**Questions requiring explicit product/design approval:** module home; final chart library/custom Canvas decision and whether ADR-022 is superseded; exact chart axes/labels/aggregation and missing-day presentation; card click affordance; list ordering and empty/partial copy EN/ES; whether range selection persists and where; supported form factors. Any new dependency needs catalog/version approval. No medical target bands or scores may be introduced.

**Required test plan:** mapper tests for each type at 7/30/90, inclusive boundaries, leap/DST/zone cases, missing days, zero-vs-missing, permission/cache priority, unit override; ViewModel tests no sync in init/range changes cancel prior collection; UI tests every state/range, back navigation, chart-list equivalence and semantics; accessibility/font suite extension. Performance evidence uses a 365-day synthetic Room fixture even though UI options are 7/30/90, to prove the repository/mapper does not regress on retained history; it does not add a 365-day UI option. Define a measured threshold/device only after user approves a performance budget.

**Acceptance:** approved design/module/chart choices, complete per-type files/contracts/states/copy, all named tests and commands, accessible non-chart equivalent, and no hidden HC query or medical interpretation.

---

## X-02 Product questions using a personal baseline (no scores or medical advice)

**Planning prerequisites:** P11-03; P2-07 and P5-13 complete for every type used; ADR-017. X-01 is **not** a mandatory dependency: X-02 consumes domain aggregates and may ship before detail screens if its approved presentation needs no X-01 route. If its chosen UX embeds X-01 screens, add X-01 explicitly at specification time.

**Required deliverables in `docs/tasks/X-02.md`:**
- User-approved finite question list (for example only at planning stage: sleep duration regularity, activity compared with the user's own baseline, weight trend). For each: exact domain input use case, eligible days, baseline window, minimum data days, comparison direction/tolerance, missing/partial-day handling, timezone/DST behavior, units and deterministic example outputs.
- Baseline algorithm as a pure domain contract: explicit trailing/calendar window, whether today is included, aggregation/median/mean rule, minimum coverage and recalculation trigger. Compare only the user with their own history; no population norms, diagnosis, health score, alarm or advice.
- Presentation module/state/routes/files and approved EN/ES copy. Explicit `Not enough data`, `No data`, permission-missing cached/uncached, importing and stale states. Never fill a baseline with zeros.
- If answers persist, name DataStore/Room ownership, retention and migration; otherwise specify ephemeral derivation. No new storage by default without a user-approved reason.

**Questions requiring explicit product/design approval:** exact questions and wording; baseline window/minimum days/tolerances; presentation location and frequency; notifications (none unless separately approved); whether weight/sleep/activity answers can be shown together; disclaimer/copy review. Medical/legal review is required if wording could be interpreted as diagnosis, recommendation or risk assessment; the agent cannot approve its own copy.

**Required test plan:** hand-computed pure tests for each question; exact minimum-days minus/at boundary; missing/zero distinction; DST/leap/zone; permission loss; identical inputs deterministic; no future data; no medical/score terms in resource checks; UI tests every state; integration proves only existing Room-backed use cases are read and no sync is started.

**Acceptance:** every question has an approved deterministic definition and non-medical copy, baseline boundaries/fixtures are fully specified, all file/test/verify paths exist in the spec, and no LLM/provider dependency is introduced (that belongs to X-03).

---

## X-03 Optional LLM insights (`:core:ai` + `:feature:insights`)

**Planning prerequisites:** X-02 approved deterministic question/baseline semantics; P11-03; explicit user request to plan off-device processing. Before execution, the user must approve new modules/dependencies, provider, exact payload, consent UX and updated Play/Health Connect disclosures. Planning research may compare providers without keys or transmission.

**Required deliverables in `docs/tasks/X-03.md`:**
- Exact module/file/dependency allow-list and API signatures: provider-neutral request/response/error types, domain-only input from X-02 use cases, consent repository, invocation/cancellation/offline behavior, redaction and retention. Features still cannot import `:core:data` or HC SDK types.
- A byte-level data inventory: every health value/date/unit/locale/timezone/device/app field that could leave the device, why necessary, aggregation/minimization, endpoint/host, transport, retention and whether provider training/logging applies. No raw record ids, Health Connect tokens, contacts, free text or signing/provider secrets in logs. User must approve the inventory and provider terms.
- Explicit consent state machine: never consented, explanation, granted, revoked, request running, unavailable/offline, failure; revocation stops future sends and defines deletion of any local remote-response cache. Consent is separate from Health Connect permission and is never bundled/preselected.
- Provider configuration uses `local.properties`/environment only; missing key produces a real disabled/unavailable UI state, not a fake insight or crash. X-00 must define whether missing-key behavior is a repository returning `Unavailable` or no provider binding; no silent no-op success. Keys are never committed or printed. No live provider call in routine tests.
- Networking is a new capability requiring explicit manifest/dependency approval and supersedes v1's no-`INTERNET` invariant only for the approved build/scope. Update AGENTS/SC-08, Data safety, privacy policy and Health Connect third-party-sharing review before any release. Legal/compliance approval is a hard external gate.

**Questions requiring explicit user/provider/legal decisions:** provider/model/region and terms; paid account/key ownership; exact payload and retention; training opt-out; consent copy and withdrawal/deletion; offline copy; rate limits/cost; whether responses are stored; Play Data safety answers; Health Connect policy eligibility; output disclaimer and prohibited advice; crash/reporting behavior. Do not select any of these by convention.

**Required test plan:** consent transitions/persistence/revocation; payload allow-list and no-extra-field serialization; no token/id/log leakage; missing key disabled state; cancellation/timeouts/offline/server errors/malformed output; domain-only input and no HC reads from the provider; UI every state; contract tests with a local fake server only, no real external call. Live provider smoke test is separately user-authorized, uses synthetic non-health fixtures, and is not a release verification substitute.

**Acceptance:** approved modules/provider/data inventory/consent/legal disclosures; exact APIs/files/tests; real failure/offline behavior; no secret or health value logged; no external call until explicit user authorization and consent. X-03 cannot be marked ready while any legal/data-sharing question is open.

---

## X-04 Google Play production release

**Planning prerequisites:** P11-03 approved closed track with actual dates/status; closed-test crash/feedback evidence supplied by the user; P10-02/P10-01 still green for the exact candidate or rerun under a new release item. Production is not implied by closed testing.

**Required deliverables in `docs/tasks/X-04.md`:**
- Candidate version/AAB hash and changes since closed test; exact local verification commands, artifact inspections, upgrade matrix from the last distributed version(s), migration tests and rollback limitations. Schema version is already frozen from first distribution.
- User-approved rollout plan: track, countries, percentages, halt criteria, observation windows, reviewer/contact owner, support policy and release notes. Dates/percentages are inputs, never invented.
- Explicit crash/ANR reporting decision. Play Console's built-in reports versus a third-party SDK have different privacy/dependency implications; neither is silently added. Any SDK requires a new privacy/Data safety/consent review.
- Separate agent artifact-preparation checklist and user-only console steps, as in P11-03. External staged-rollout percentages/status come only from user confirmation.

**Questions requiring explicit user/legal/product decisions:** production timing/countries/rollout percentages; support/contact and content rating/questionnaire updates; crash reporting/privacy; whether feedback issues block; rollback/halt action and user communications; pricing/distribution changes if any. Google review/policy outcomes cannot be predeclared.

**Required test/verification plan:** `./gradlew clean check :app:bundleRelease -Phm.release=true -Phm.migrations=true`, AAB identity/signature/hash/backup/permission inspection, signed upgrade from distributed builds with migrations and retained data, P10 matrix deltas, user-confirmed upload/submission/rollout observations. No agent upload or console mutation.

**Acceptance:** all local evidence is tied to the candidate hash; rollout/crash/privacy decisions are approved; user performs external actions; actual review/rollout status/dates recorded. X-04 stays incomplete while review or rollout is pending.

---

## X-05 Upgrade to `connect-client` 1.2.0

**Planning prerequisites:** an actual 1.2.0 beta/stable release approved by the user; official release notes/API diff and migration guide; P11-03 distributed baseline; V-01..V-07 closed for 1.1.0; P10-02/P10-05 baseline evidence. Do not use an alpha or assume 1.2.0 APIs from current documentation.

**Required deliverables in `docs/tasks/X-05.md`:**
- Evidence table `API/behavior | 1.1.0 | verified 1.2.0 | source | affected file/test`: permissions, feature availability, changes tokens/paging/deletions, record DTOs/metadata, aggregate period behavior, expiry/errors, fake client/testing artifact compatibility and manifest/rationale actions.
- Exact catalog/module file changes and compatibility versions. Only `:core:healthconnect` should expose SDK surface changes; list evidenced data/domain/UI changes if the API forces them. No broad unrelated dependency upgrade.
- New V-01..V-06 rerun protocol against the selected 1.2.0 artifact and real device/HC version; token/changelog behavior and error mapping are observations, not assumed compatibility. Any behavior change gets a superseding/new ADR and user approval before migration continues.
- Full 14-scenario regression activation against real implementations, Room snapshot/idempotency comparisons, migration/upgrade from distributed v2 and manual matrix deltas. No ignored/all-red scenarios.

**Questions requiring explicit user approval:** target 1.2.0 version/stability and testing artifact; minimum Health Connect/OS impact; behavior/permission changes and UX/copy; whether to ship or only evaluate; physical-device probe authorization; rollback to 1.1.0 if regressions appear.

**Required test plan:** dependency/API compile checks; SDK wrapper tests per changed symbol; V-01..V-06 device probes; 14 scenarios all six types; P5 error/token boundaries; P10 migration/upgrade and manual affected rows; signed artifact manifest/permission comparison. Record actual versions, commands and results; no invented API or outcome.

**Acceptance:** official evidence/API diff complete, user approves target and behavior changes, every affected file/test/device probe named, all regression results green and no SDK type escapes `:core:healthconnect`. Until the separate spec is approved, keep `connect-client` exactly 1.1.0.
