import json,subprocess,sys
def sh(*a):
    return subprocess.run(a,capture_output=True,text=True).stdout.strip()

prs=json.loads(sh("gh","pr","list","--state","open","--json","number,headRefName,baseRefName","--limit","100"))
prs=[p for p in prs]
# 1) build the intended chain from main
by={}
for p in prs: by.setdefault(p["baseRefName"],[]).append(p)
cur="main"; order=[]
while True:
    n=by.get(cur,[])
    if not n: break
    p=n[0]; order.append(p); cur=p["headRefName"]

fails=[]
# 2) every PR's base must be main or the previous PR's head  (ordering + base correctness)
prev="main"
for p in order:
    if p["baseRefName"] not in ("main", prev) and not (p["baseRefName"]=="main" and prev=="main"):
        fails.append(f'#{p["number"]} {p["headRefName"]}: base={p["baseRefName"]} expected {prev}')
    if p["headRefName"] not in by.get("main",[]) and p["baseRefName"]!=prev:
        pass
    prev=p["headRefName"]

# 3) any open PR whose base is not main and is not reachable from main chain => orphan
inchain={p["headRefName"] for p in order}
for p in prs:
    if p["headRefName"] not in inchain:
        fails.append(f'#{p["number"]} {p["headRefName"]}: not reachable from main (base={p["baseRefName"]})')

# 4) merge conflicts against the declared base
for p in prs:
    base="origin/main" if p["baseRefName"]=="main" else "origin/"+p["baseRefName"]
    out=subprocess.run(["git","merge-tree","--write-tree",base,"origin/"+p["headRefName"]],capture_output=True,text=True)
    if "CONFLICT" in out.stdout+out.stderr:
        fails.append(f'#{p["number"]} {p["headRefName"]}: merge conflict with {p["baseRefName"]}')

# 5) every open PR must actually target main once its predecessors are merged
for p in prs:
    m=json.loads(sh("gh","pr","view",str(p["number"]),"--json","mergeStateStatus"))
    if m.get("mergeStateStatus")=="DIRTY":
        fails.append(f'#{p["number"]} {p["headRefName"]}: DIRTY')

# 6) conflict markers / junk tracked
# Every tracked text file, not just Kotlin: a marker in ci.yml silently broke the whole pipeline.
mk=subprocess.run(["git","grep","-n","^<<<<<<< \\|^>>>>>>> \\|^=======$"],capture_output=True,text=True)
if mk.stdout.strip(): fails.append("tracked conflict markers: "+mk.stdout.strip()[:100])
junk=[f for f in sh("git","ls-files").split("\n") if f.endswith((".db",".lck"))]
if junk: fails.append(f"tracked test artifacts: {junk[:3]}")

# 7) CI must have actually run, and passed, on the exact head SHA being reviewed.
#    A PR with no check-runs is not reviewable: a green local build proves nothing about the
#    merge target, and a chain of merges can otherwise reach main without CI ever running.
for p in prs:
    head = sh("gh","pr","view",str(p["number"]),"--json","headRefOid","--jq",".headRefOid")
    if not head:
        fails.append(f'#{p["number"]} {p["headRefName"]}: cannot read headRefOid')
        continue
    runs = sh("gh","api",f"repos/{{owner}}/{{repo}}/commits/{head}/check-runs","--jq",".total_count")
    if runs in ("", "0"):
        fails.append(f'#{p["number"]} {p["headRefName"]}: no CI run on {head[:8]}')
        continue
    conc = sh("gh","api",f"repos/{{owner}}/{{repo}}/commits/{head}/check-runs",
              "--jq","[.check_runs[]|select(.status!=\"completed\" or .conclusion!=\"success\")|.name]|join(\",\")")
    if conc:
        fails.append(f'#{p["number"]} {p["headRefName"]}: CI not green on {head[:8]} ({conc})')

# 6b) no AI credit anywhere: not in a commit message of the PR, not in its title or body.
#     AGENTS.md makes this a standing rule, so it is a gate and not a review note.
import re as _re
CREDIT = _re.compile(r"co-authored-by:|signed-off-by:|generated with|written by (an? )?(ai|claude|assistant|model|tool)", _re.I)
for p in prs:
    msgs = sh("gh","api",f"repos/{{owner}}/{{repo}}/pulls/{p['number']}/commits","--jq",".[].commit.message")
    body = json.loads(sh("gh","pr","view",str(p["number"]),"--json","title,body"))
    text = (msgs or "") + "\n" + body.get("title","") + "\n" + (body.get("body") or "")
    hit = CREDIT.search(text)
    if hit:
        fails.append(f'#{p["number"]} {p["headRefName"]}: AI credit "{hit.group(0)}" (AGENTS.md forbids attribution)')

# 7) local CI proof: every job must have passed locally for the current HEAD
import os
stamp = "/tmp/ci-local.result"
if not os.path.exists(stamp):
    fails.append("tools/ci-local.sh not run for this HEAD (no /tmp/ci-local.result)")
else:
    if open(stamp).read().strip() != sh("git","rev-parse","HEAD"):
        fails.append("tools/ci-local.sh result is stale (ran on a different commit)")

# 8) branch hygiene: local main must match origin/main, and work must be on a task branch
branch = sh("git","rev-parse","--abbrev-ref","HEAD")
if branch in ("main","master"):
    fails.append(f"working tree is on {branch}: create task/<name> before editing")
ahead = sh("git","rev-list","--count","origin/main..main")
if ahead not in ("0",""):
    fails.append(f"local main is {ahead} commit(s) ahead of origin/main: move them to a branch")

print(f"open PRs={len(prs)} chain={len(order)}")
print("FAILURES:",len(fails))
for f in fails: print("  -",f)
sys.exit(1 if fails else 0)
