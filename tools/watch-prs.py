#!/usr/bin/env python3
"""Watches every open PR and emits one line per state transition.

Long-lived by design: it must stay running for the whole session so that a merge is noticed
without the user having to report it. The parent agent matches on "PR <n> MERGED".
"""
import json
import subprocess
import sys
import time

POLL = 45


def gh(*args):
    r = subprocess.run(["gh", *args], capture_output=True, text=True)
    return r.stdout.strip()


def snapshot():
    raw = gh("pr", "list", "--state", "open", "--json", "number,mergeable,mergeStateStatus")
    if not raw:
        return {}
    return {p["number"]: (p["mergeable"], p["mergeStateStatus"]) for p in json.loads(raw)}


def main():
    known = snapshot()
    for n, (m, s) in sorted(known.items()):
        print(f"watching PR {n} {m}/{s}", flush=True)
    while True:
        time.sleep(POLL)
        now = snapshot()
        for n in sorted(set(known) - set(now)):
            st = gh("pr", "view", str(n), "--json", "state,mergedAt")
            try:
                d = json.loads(st)
                print(f"PR {n} {d['state']} mergedAt={d.get('mergedAt')}", flush=True)
            except Exception:
                print(f"PR {n} GONE", flush=True)
        for n, state in sorted(now.items()):
            if known.get(n) != state:
                print(f"PR {n} STATE {state[0]}/{state[1]}", flush=True)
        known = now


if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        sys.exit(0)
