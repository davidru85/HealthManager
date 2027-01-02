# ADR-046: The AI providers' terms are accepted for a single-user build, with the gaps tracked

- **Status:** Accepted — decided by the project owner on 2027-01-02
- **Date:** 2027-01-02
- **Deciders:** project owner
- **Context task:** P19-21, P19-37, P19-38, P19-39

## Context

P19-21 answered five external conditions with a source and a date (`docs/PLAY_RELEASE.md`, "External conditions for
production", read 2027-01-02). Three came out against the app as it would have to be for anyone but its owner:

1. The Gemini API terms describe the service as "for developers building with Google AI models for professional or
   business purposes, not for consumer use", and they only permit Paid Services when an API client is made
   available to users in the EEA, Switzerland or the UK. A key the reader brings, in a consumer app, is outside
   both, whatever billing that reader enables.
2. Play's AI-Generated Content policy requires an in-app way to report or flag offensive AI output without leaving
   the app. The app has none.
3. OpenAI's own key guidance is that an API key belongs to the keyholder and that sharing one is against its terms,
   so asking a reader to paste a key into an app is the pattern it warns about. OpenRouter, by contrast, documents
   BYOK as supported and encrypts the key at rest.

The app is not distributed. The owner is its only user and does not ship it to anyone else while these hold. P19-21
says to stop when condition (1) or (2) is negative and to let the owner decide.

## Decision

1. **Keep the three providers as implemented, for an owner-only build.** No provider is dropped, no key entry is
   removed, and no report control is added at this time. The decision rests on the app not leaving the owner's
   devices: terms addressed to apps "made available to users" are not engaged by a build nobody else receives, and
   Play's requirements bind a listing, of which there is none.
2. **This is not a licence to distribute.** The moment a build reaches anyone but the owner — a closed testing track
   included — the three gaps apply again. `docs/PLAY_RELEASE.md` states them as blockers for distribution, and P21
   cannot promote a release while any is open.
3. **The work is tracked, not forgotten.** P19-37 (the report control), P19-38 (the Gemini decision) and P19-39 (the
   OpenAI decision) stay open in `BACKLOG.md`, each with its own section and its own acceptance criteria, and P21-* 
   items depend on them. Closing them is a precondition for any build that leaves the owner.
4. **Review at the first distribution.** Whichever item next puts a build in another person's hands (the P21-03
   closed track, a test APK, a friend's phone) reopens this decision first: it supersedes ADR-046 rather than
   inheriting its permission.

## Rationale

- **The alternative costs work with no beneficiary today.** Building the report control, dropping Gemini and
  reworking OpenAI's path are all changes a single user does not need and cannot validate: nobody else is reading
  the reports.
- **The risks are of a different kind from the code's.** They are contractual and policy risks whose trigger is
  distribution, not use. Recording the decision with that trigger explicit keeps the acceptance scoped to the case
  it was judged on.
- **A tracked gap cannot silently ship.** Each has an open item with acceptance criteria, and the distribution path
  in `docs/PLAY_RELEASE.md` names the conditions a submitter must clear.

## Consequences

- **The app stays owner-only until P19-37, P19-38 and P19-39 are closed.** This constrains phase 21 more than it
  constrains the app today: the closed testing track cannot start before the report control exists, because Play's
  policy applies to what a tester can install.
- **The Gemini terms remain a consumer-use question** that only Google can answer for certain. P19-38 keeps the three
  options (drop it, restrict to a closed tester set, obtain written clarification) and requires an ADR for whichever
  the owner picks.
- **OpenRouter is the one cloud provider whose terms fit BYOK today.** If a provider is dropped, the app keeps working
  with the remaining ones and the on-device model, which needs no key and no provider terms.
- **A user-supplied key is still safer than a built-in one**, which is why P19-20 stands regardless: the artifact
  carries no secret even in an owner-only build.
- **Nothing here is legal advice.** The reading is of published terms, quoted with dates; the owner accepted the
  residual risk for a build that is not distributed.
