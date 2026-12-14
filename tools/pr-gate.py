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
mk=subprocess.run(["git","grep","-c","^<<<<<<< ","--","*.kt","*.kts","*.md"],capture_output=True,text=True)
if mk.stdout.strip(): fails.append("tracked conflict markers: "+mk.stdout.strip()[:100])
junk=[f for f in sh("git","ls-files").split("\n") if f.endswith((".db",".lck"))]
if junk: fails.append(f"tracked test artifacts: {junk[:3]}")

print(f"open PRs={len(prs)} chain={len(order)}")
print("FAILURES:",len(fails))
for f in fails: print("  -",f)
sys.exit(1 if fails else 0)
