# Executor prompt for phase 14

Copy the block below into a new agent session opened at the repository root. **Owner:** replace
`<write here>` with `I accept ADR-030` if you accept
[ADR-030](../adr/030-two-tier-history-sync.md); without that sentence the agent stops at the first item.

```text
You are implementing phase 14 of this Android repository. Answer me in Peninsular Spanish. Code, comments,
documents and commit messages are in English.

My statement on ADR-030: <write here>

READ FIRST, completely, in this order, before changing anything:
1. AGENTS.md
2. docs/tasks/README.md sections 1-4, 6-8, 10 and 12
3. docs/adr/030-two-tier-history-sync.md
4. docs/tasks/P14.md

WHAT YOU ARE BUILDING
- After the permission grant the app imports only the last 30 days of each of the six data types.
- Data appears 7 days at a time, newest first.
- Opening a list (steps, heart rate, weight, calories, sleep, exercise) shows the stored data at once and
  imports that type's 365 days in the background.
- Every list is sorted newest first.

HOW TO WORK
- Do items P14-01 to P14-09 from docs/tasks/P14.md, strictly in that order, one commit per item.
- Before the first edit: git checkout main && git pull --ff-only && git checkout -b task/15.1-two-tier-history
- For each item: set it to [~] in BACKLOG.md; read its section and the files it names; follow its numbered
  Steps exactly; write the test first and show me the failure output; write the code; run its Verify command;
  set it to [x]; commit only the files you edited, by name, with the message "P14-NN: <summary>".
- No AI credit of any kind: no Co-Authored-By or Signed-off-by trailer, no "Generated with" line, no agent or tool named in the message, the code or the docs (AGENTS.md, standing rule).
- After P14-09: run ./gradlew check, then tools/ci-local.sh (all twelve jobs must say PASS), then push the
  branch, open ONE pull request listing each commit and its item, run tools/pr-gate.py, and watch the pull
  request until it is merged, as AGENTS.md "Mandatory delivery workflow" describes. Never approve or merge it.
- P14-10 needs my phone. Do not do it; remind me about it.

RULES THAT ARE EASY TO BREAK
- Do not invent names, signatures or files. Use the ones written in P14.md.
- Do not change the Room schema, DAO queries, permissions, Gradle files or module dependencies.
- Do not add a parameter to any syncer. Only P14-06 edits syncers.
- Never start a sync from a ViewModel init block. Never launch the history request in viewModelScope.
- Never suppress a lint or detekt finding. Never loosen or delete a test to make it pass.
- Never pipe Gradle output through tail or head. Success is "BUILD SUCCESSFUL" in the output.
- Never log health values.

WHEN TO STOP AND ASK ME
- The statement on ADR-030 above is not an acceptance.
- A file, class, signature or line that P14.md describes is not there or looks different.
- A test fails for a reason you cannot explain in one sentence.
- A step would need something listed under "Do not".
Report what you found (file and line, full error text) and wait. Do not work around it.

REPORT
After each item, one short report with the template of docs/tasks/README.md section 12.
```
