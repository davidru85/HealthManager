# Contributing

Thanks for looking. This is a personal project, so the workflow is stricter than a typical open
repository: `main` is protected and every change lands through a pull request with all twelve CI
checks green.

## Before you start

1. Read [`AGENTS.md`](AGENTS.md) — the working agreement that applies to humans and agents alike.
2. Read [`docs/tasks/README.md`](docs/tasks/README.md) — the task protocol, hard stops and
   definition of ready.
3. Check [`BACKLOG.md`](BACKLOG.md) — it is the only place where item status lives.

## Workflow

```bash
git switch main && git pull
git switch -c task/<short-name>        # branch BEFORE editing anything
# … write the failing test, then the code, then refactor …
tools/ci-local.sh                      # the same twelve jobs CI runs; must be 12/12
git commit                             # one commit per backlog item, no Co-Authored-By trailer
gh pr create --fill                    # the PR template asks for what a reviewer needs
```

- **One branch and one pull request per sub-phase; one commit per task.** A sub-phase is the unit of
  review. Inside it, every backlog item is its own commit and each commit must compile with its own
  tests green.
- **Never edit on `main`.** The branch comes before the first edit, not after.
- **Run the checks locally before pushing.** A red CI is a defect you could have caught yourself.

## What a good change looks like

| Expectation | Why |
| --- | --- |
| A test that fails first, for the right reason | TDD is mandatory for domain and engine code |
| Domain and sync engine at ≥ 90 % line coverage | They are the part the previous app failed at |
| No `androidx.health.connect` type outside `:core:healthconnect` | Enforced by `verifyProjectRules` |
| Injected `Clock`, `ZoneId`, dispatchers | Static reads are a bug, not a shortcut |
| Documentation updated in the same commit | A code change without its doc update is incomplete |
| Both `README.md` and `README.es.md` updated | The Spanish one is the Peninsular Spanish translation |

## Commit messages

Imperative subject, a body that says **why** rather than restating the diff. If a decision was
reversed during the work, say so: a reviewer reading the history later needs to know which
version was wrong and why.

**No attribution credit of any kind is added to any artifact of this repository**: no
`Co-Authored-By` or `Signed-off-by` trailer, no `Generated with` line, no note naming an AI agent,
assistant or tool, in commit messages, pull requests, code, comments, documentation or reports.
Commits carry only the human author. This is a standing requirement, not a per-task one
(`AGENTS.md`, working agreement).

## What will be declined

- A change that suppresses a detekt, lint or rule finding instead of fixing it.
- A `TODO`, a stub, or a placeholder that pretends to be an implementation.
- Health data in a log line, a commit message, a screenshot or a test fixture.
- A widened scope: unrelated refactors disguised as part of a task.

## Translations

Documentation and code (identifiers, comments, commit messages) stay in **English**. Only the
README has a Spanish version, `README.es.md`, written in **Peninsular Spanish**; it must be updated
whenever `README.md` changes.

## Security

Do not open a public issue for a vulnerability. See [`SECURITY.md`](SECURITY.md).

## Licence

No licence has been chosen yet, so all rights are reserved by the author. By opening a pull request
you agree that your contribution may be distributed under whatever licence is added later.
