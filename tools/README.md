# PR tooling

Scripts that keep the stacked pull requests honest. Run them **before** asking for a review.

| Script | What it checks |
| --- | --- |
| `pr-audit.py` | Every open PR is reachable from `main` through its `baseRefName` chain, and merges onto that base without conflicts. |
| `pr-gate.py` | The stricter gate: chain integrity, each PR's base is `main` or the previous PR in the chain, no merge conflicts, `mergeStateStatus != DIRTY`, no tracked conflict markers, no tracked `.db`/`.lck` files. |

Both need `gh` authenticated and the `origin/*` refs fetched (`git fetch origin`).

The lesson behind them: a PR whose `baseRefName` points at the wrong branch still reports `MERGEABLE`, so it can be merged *outside* `main` without any warning. A green `./gradlew check` proves the code compiles, never that the pull request lands where it should.

## AI provider check

`check-ai-models.py` is run every two days during development (`docs/tasks/P19.md` section 2). No scheduler runs
it: the AI agent in use reminds the owner at the start of a session (`AGENTS.md`). It needs
the keys in `local.properties`, sends only invented text and prints no key.
