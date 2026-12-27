# Prompt: execute phase 15

Paste the block below into a new session opened at the repository root.

```text
Execute phase 15 of this repository exactly as written in docs/tasks/P15.md.

Read first, completely: AGENTS.md, docs/tasks/README.md, docs/tasks/P15.md.

Rules:
- P15.md has no open design decisions. Do not make any. If the code does not match what it says, or
  something is missing, stop, show the evidence and ask me.
- Items in order, one commit per item, one branch and one pull request per sub-phase (section 0.6).
- Red first: run each new test and show it failing for the stated reason before writing production code.
- Before each pull request: ./gradlew check and tools/ci-local.sh with the twelve jobs PASS, then
  tools/pr-gate.py with FAILURES: 0. Never pipe Gradle output through tail or head.
- P15-01 needs my written acceptance of ADR-031 and ADR-032. Ask for it and wait.
- P15-10 is mine. Write the script for me and do not tick it.

Acceptance of ADR-031 and ADR-032: <the owner writes it here, or answers when asked>

Start with sub-phase 15.1. Report in the format of docs/tasks/README.md section 12.
```
