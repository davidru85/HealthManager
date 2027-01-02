# AI analysis: decisions to review, consequences and provider risks

Companion to phase 19 ([P19](tasks/P19.md)). It explains, point by point, what was decided without an explicit
answer from the owner, what follows from building the AI before the Play release, and what can go wrong with the
providers. External facts were read on 2026-12-31; providers change them, so check them again before relying on them.

This document explains; it does not decide. ADR-037..040 are **Accepted** (merge of PR #206). Changing one of
their decisions needs a new ADR that supersedes it, not an edit of the old one.

---

## Part 1. Choices made while writing the specification

The owner decided the providers, the key strategy, the number of entry points and the scope. The four points
below were chosen by the author of the specification.

### 1.1 Exercise titles and notes are not sent

**What it means.** An exercise session in Health Connect can carry a free-text title and notes. Phase 19 sends the
date, start time, type, duration and heart-rate figures, never those two texts (ADR-040, decision 1;
`P19.md` section 3.2). The previous app sent both, and its prompt asked the model to reflect them back.

**Why.** They are the only free text in the data. Free text can hold anything: names of people, places, routes,
injuries, medication, moods. Every other field is a number, a date or a value from a closed list, so what leaves
the phone can be listed exactly in the consent text and in the privacy policy.

| Pros | Cons |
| --- | --- |
| The data sent is closed and predictable | The report loses context: "intervals", "knee hurt", "race day" |
| The consent text and Data safety answers stay short and true | Weaker coaching on a single session than the previous app |
| No third party's name can leak through a note | A session called "Exercise" stays generic |
| A note cannot act as an instruction to the model (prompt injection) | |

**Other details.** Titles are often written automatically by the source app (for example "Morning run"), so in
practice they may add little; notes are where the useful and the sensitive content is.

**Options if you want them back.** (a) Send both, naming free text in the consent. (b) Send the title only.
(c) A separate switch in Settings, off by default. (d) Send them only to the on-device model, which keeps them on
the phone. Option (d) costs the least privacy. Any of them raises the consent version, supersedes ADR-040 and
changes P19-07 and its test.

### 1.2 Reports are not stored

**What it means.** A report lives in memory while its screen is open. It survives a rotation, not leaving the
screen or the system killing the app. Asking again generates a new report (ADR-040, decision 4).

| Pros | Cons |
| --- | --- |
| No new table and no schema migration | No history: you cannot compare this month's report with last month's |
| Nothing new to encrypt, wipe, back up or explain | Reopening costs another request: time, quota and money on paid tiers |
| A report never goes stale against newer data | Two requests on the same data can read differently |
| Smaller privacy surface | A report is lost by pressing back by mistake; it cannot be read offline later |

**Options.** (a) Keep the last report per scope until the data changes. (b) Full history with deletion.
(c) Only an explicit "Share" or "Copy" action, with no storage. Options (a) and (b) need a schema change with its
migration and test, plus wipe and per-type delete behaviour; a report built from several types must be deleted
when any of them is. Option (c) is cheap, but the text then leaves the app's protection.

### 1.3 The AI compares you only with your own history

**What it means.** The prompts forbid diagnosis, health scores and medical advice, and ask the model to compare
with the person's earlier data only (ADR-040, decision 5). The previous app's prompts used fixed targets such as
8,000 to 10,000 steps a day and 7 to 9 hours of sleep, and compared "with widely accepted healthy ranges".

**Why.** It follows ADR-017, already decided for the product: personal baseline, no scores, no medical advice.
Gemini's terms also forbid using the service to give medical advice, and a health score or a judgement of a heart
rate can bring an app close to medical-device rules.

| Pros | Cons |
| --- | --- |
| Consistent with ADR-017 | Less "coaching": no "you are below the recommended sleep" |
| Lower legal and store-review risk | Someone who always sleeps 5 hours may be told their sleep is stable |
| No invented or badly applied population norms | With little history there is little to compare against |
| Fits any age or condition without pretending to know it | Reports may feel cautious |

**Other details.** A prompt is a request, not a guarantee: a model can still say something that sounds like
advice. The fixed closing line states it is not medical advice. Nothing in the app filters the output.

**Options.** Allow general, sourced public guidance (sleep hours, activity minutes) worded as information and not
as a verdict. It supersedes ADR-040 and should be checked against the Gemini terms and Play health policy.

### 1.4 Sub-phase 19.3 has two pull requests

**What it means.** The backlog allows at most three sub-phases per phase, and each sub-phase is normally one pull
request. 19.3 holds the activation (P19-17 to P19-19) and the production work (P19-20, user keys, and P19-21,
compliance). The last two wait until you decide to publish, so 19.3 is delivered in two pull requests.

| Pros | Cons |
| --- | --- |
| The AI becomes usable without waiting for production | An exception to the one-pull-request rule |
| The phase keeps all the AI work together | Phase 19 stays open for a long time, maybe after phase 21 starts |
| | P19-20 and P19-21 must not be forgotten: they gate production |

**Options.** Move P19-20 and P19-21 into phase 21 (Play release), where production is decided. It needs a new
renumbering record, but it is arguably tidier.

---

## Part 2. Consequences of building the AI before the Play release

### 2.1 The closed-testing build can carry your API keys

**What it refers to.** ADR-038: while you are the only user, the three keys are read from `local.properties` when
the app is built and end up inside the app. With the new order, the closed test with contacts (P21-03) happens
after phase 19, so that build contains the AI.

**Implication.** An APK or AAB is an archive. A string compiled into it can be read with ordinary tools;
minification renames code, it does not hide strings. Anyone with the file, including any tester who installs it,
can extract the keys and use them **on your account**: spending money on paid tiers, exhausting your quota, or
getting the key suspended for what they do with it. Google Play distributing the file does not protect it.

| Option | Pros | Cons |
| --- | --- | --- |
| A. Build the test version with the three entries empty (**no extra work**) | No key leaves your machine | Testers get AI only where the phone supports the on-device model |
| B. Ship your keys to a few trusted contacts | Testers try everything | Extractable; any cost is yours; you must rotate afterwards |
| C. Ship separate, low-limit keys made only for testing | Damage is bounded and easy to revoke | Setup work; a spending cap is not available or immediate on every provider |
| D. Do P19-20 (each user's own key) before the closed test | No shared key at all | Testers must create accounts and keys, most will not; brings P19-20 forward and supersedes the order in ADR-038 |

**Other details.** Whatever you choose, rotate any key that has been inside a distributed file. With option A, the
report screen offers only what is available, so nothing breaks. P21-03 is already blocked on the upload keystore
and your console actions, so there is time to choose.

### 2.2 The Health declaration and the Data safety form must be revisited

**What it refers to.** Both were prepared for an app that never sends data off the phone and has no `INTERNET`
permission. Data safety was submitted on 2026-12-23 (P21-06, Google review pending); the Health apps declaration
is drafted and its submission is not confirmed (P21-05). From P19-09 the app declares `INTERNET`, and with consent
it sends health data to Google, OpenAI or OpenRouter.

**Implications.** Publishing a build whose behaviour contradicts the form or the privacy policy can get the
release rejected or the app removed. Three things must change before distributing: the privacy policy (what,
to whom, why, how to revoke), the Data safety answers, and possibly the health declaration. Play requires explicit,
informed consent before health data goes to a third party; P19-14 provides it. `tools/inspect-release-aab.rb`
currently rejects `INTERNET` and is changed in P19-09.

| Pros of the new order | Cons |
| --- | --- |
| One review of the final behaviour, not two | Work already done on both forms is partly repeated |
| Testers try the real product, AI included | The first distribution is later |
| No update that suddenly adds `INTERNET` to installed testers | Review of health data plus AI is likely to be stricter and slower (a judgement, not a documented rule) |

**Open question for P19-18.** Whether Play's form counts a transfer you trigger yourself, after a clear
disclosure, as "sharing" has not been checked. Do not answer it from memory.

---

## Part 3. Provider risks

### 3.1 `gemini-2.5-flash` has been shut down

**What it refers to.** The previous app used it. Google's deprecation page gives 2026-12-01 as its shutdown date,
after which requests are routed to `gemini-3.5-flash-lite`. Phase 19 names `gemini-3.8-flash`, listed as stable.

**Implications.** Copying the old configuration would silently use a different model, or fail once routing ends.
More generally, **model names expire**, on any provider, usually every few months to a year.

| Choice | Pros | Cons |
| --- | --- | --- |
| Fixed model name in configuration (**chosen**) | Predictable quality, cost and behaviour | Breaks when retired; needs an app update |
| "Latest" alias | No update needed | Behaviour and price can change without notice |
| Name chosen in Settings | No update needed | More interface; the user can pick a bad one |

**Other details.** The same deprecation page also listed `gemini-3.8-flash` in a table of deprecated models with
no shutdown date. The two pages do not clearly agree, so P19-02 confirms it with a real call. With a fixed name, a
retired model shows as a generic failure and Automatic mode moves on to the next provider.

### 3.2 Gemini in the European Economic Area

**What it refers to.** The [Gemini API Additional Terms](https://ai.google.dev/gemini-api/terms) (effective
2026-03-23) say two different things:

1. **Data use:** in the EEA, Switzerland and the UK, the paid-service data rules apply even to the free quota, so
   your content is not used to improve Google's products.
2. **Use restriction:** when you make an app **available to users** there, you may use **only paid services**. A
   request is paid only if the key's project has billing enabled.

They also state that the API is for developers building for professional or business purposes and not for
consumer use, require users to be 18 or older, and forbid use for medical advice.

**Implications.** While you only test your own app, the practical exposure is small, but the text does not give an
explicit "personal testing" exception, so this is your reading to make. Giving the app to contacts in Spain is
making it available to users: the key used then should belong to a project with billing. For production with
each user's own key, it is unclear whether a consumer may supply their own, and each would need billing enabled,
which most people will not do. P19-21 must answer this before production.

| Option | Pros | Cons |
| --- | --- | --- |
| Enable billing on your project | Meets the paid-only clause; better limits | Costs money; a leaked key can spend it |
| Keep Gemini for your own testing only | No cost | Must be removed or changed before distributing |
| Drop Gemini from distributed builds | Removes the clause | Loses a provider |
| Require users' keys with billing | Each pays their own | High friction; consumer-use wording still open |

This is not legal advice; for a public release it is worth a proper legal reading.

### 3.3 The on-device model has a small context

**What it refers to.** ML Kit's [Prompt API](https://developers.google.com/ml-kit/genai/prompt/android) (Gemini
Nano) works with about 4,000 tokens (roughly 3,000 English words) for **input and answer together**; the exact
limit depends on the device and is read at run time. The app reserves 1,024 tokens for the answer.

**Implications.** Ninety days of six data types cannot fit. The specification gives the on-device model a
`COMPACT` payload: 14 days for the dashboard, 30 for a type, the last 10 weight entries, no sleep stage list and 6
heart-rate segments instead of 12. If it still does not fit, the request fails as too large and Automatic mode
tries the cloud, only if you consented.

| On-device | Cloud |
| --- | --- |
| Data never leaves the phone | Data is sent to a company |
| No key, no bill, works offline | Needs key, network, maybe payment |
| Short history, simpler answers | Long history, usually better reasoning |
| Only compatible phones; not with an unlocked bootloader | Any phone |
| Foreground only; busy and battery quotas | Provider quotas and outages |

**Other details.** Two reports on the same screen can differ a lot depending on which model answered, so the
report shows the provider's name. The sizes above are design estimates; nothing has been measured yet.

### 3.4 Nothing has been tried yet, and the OpenAI model is not chosen

**What it refers to.** Every provider detail comes from documentation. No real request has been made, and no
OpenAI model was checked (the previous app used `gpt-4o-mini`).

**Implications.** A request shape, header or model name may be wrong. OpenRouter is the most uncertain: the app
requires no data collection and zero data retention, which may leave **no free model** available, so it could
need payment or be dropped. P19-02 verifies all of it and blocks only P19-09 onwards.

**What P19-02 needs from you.** The three keys, permission to make one call to each with invented data, and your
phone to check whether the on-device model is available. Decide beforehand whether you accept paying, and set a
spending limit where the provider offers one.

---

**Update, 2026-12-31.** The calls of P19-02 are recorded in `VERIFICATION_LOG.md` and the owner's choices in
`P19.md` section 2: cheap or free models only, `gpt-6-luna`, `gemini-3.5-flash-lite` instead of
`gemini-3.8-flash`, and OpenRouter left out until a free private model answers. Sections 3.1 and 3.4 above
describe the situation before those calls.

---

## Summary of what you may want to decide

| # | Question | Default today | Decide before |
| --- | --- | --- | --- |
| 1.1 | Send exercise titles and notes? | No | P19-07 |
| 1.2 | Store reports? | No | P19-15 |
| 1.3 | Allow general health guidance? | No | P19-10 |
| 1.4 | Move production items to phase 21? | No | before 19.3 |
| 2.1 | Keys in the closed-test build? | Whatever is in `local.properties` | P21-03 |
| 2.2 | Data safety and declaration answers | To be redone | P19-18 |
| 3.1 | Which model names | Decided 2026-12-31: `gemini-3.5-flash-lite`, `gpt-6-luna` | review every two days |
| 3.2 | Gemini billing and distribution | Undecided | P21-03 and P19-21 |
| 3.3 | On-device windows | 14 and 30 days | P19-06 |
| 3.4 | Pay for OpenAI or OpenRouter? | Decided 2026-12-31: cheap OpenAI model; OpenRouter added 2027-01-01 with a cheap paid model (V-25) | recurring check |
