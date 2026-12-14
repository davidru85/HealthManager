import json,subprocess
d=json.loads(subprocess.check_output(["gh","pr","list","--state","open","--json","number,headRefName,baseRefName","--limit","100"]))
by={}
for p in d: by.setdefault(p["baseRefName"],[]).append(p)
cur="main"; order=[]
while True:
    n=[p for p in by.get(cur,[])]
    if not n: break
    p=n[0]; order.append(p); cur=p["headRefName"]
print("chain:",len(order),"of",len(d),"open")
bad=[]
for p in order:
    base = "origin/main" if p["baseRefName"]=="main" else "origin/"+p["baseRefName"]
    head = "origin/"+p["headRefName"]
    out = subprocess.run(["git","merge-tree","--write-tree",base,head],capture_output=True,text=True)
    if "CONFLICT" in (out.stdout+out.stderr): bad.append((p["number"],p["headRefName"]))
print("conflicting:",len(bad))
for n,h in bad: print(" ",n,h)
