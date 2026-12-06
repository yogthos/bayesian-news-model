"""Leak-free skill step 2b (bnm-7yg.8.3.7, docs/CALIBRATION.md): why growth
collapses rank below chance in t177-avail. (1) Within-origin AUC of the year
country forecasts by origin year and by region; (2) the year country node's
averaging weights by group, means over 1990-2002 and 2003-2022.

  python3 -I docs/studies/growth_diag.py <repo> run1 run2 ...
"""
import csv
import os
import sys
from collections import defaultdict

repo, runs = sys.argv[1], sys.argv[2:]
KIND = "growth_collapse"


def rows(run):
    out = {}
    for line in open(os.path.join(repo, "data/runs", run, KIND, "forecasts.tsv")):
        s, place, o, p, y = line.rstrip("\n").split("\t")
        o = int(o)
        if s == "year" and len(place) == 3 and y in ("true", "false") and o % 12 == 11 and 2003 <= o // 12 <= 2022:
            out[(place, o)] = (float(p), y == "true")
    return out


def auc(groups):
    w = n = 0.0
    for rs in groups.values():
        pos = [p for p, y in rs if y]
        neg = [p for p, y in rs if not y]
        for a in pos:
            for b in neg:
                w += 1.0 if a > b else 0.5 if a == b else 0.0
        n += len(pos) * len(neg)
    return w / n if n else float("nan")


region = {}
with open(os.path.join(repo, "data/ref/m49.csv"), encoding="utf-8-sig") as f:
    for r in csv.DictReader(f):
        iso = r.get("alpha-3")
        reg = r.get("region")
        if iso:
            region[iso] = reg or "?"

data = {r: rows(r) for r in runs}
print("1. within-origin AUC by origin year (rows with an onset)")
print("year  " + "  ".join(f"{r:>14}" for r in runs) + "  onsets")
for y in range(2003, 2023):
    o = 12 * y + 11
    cells = []
    for r in runs:
        g = {o: [v for (u, oo), v in data[r].items() if oo == o]}
        cells.append(f"{auc(g):14.3f}")
    npos = sum(1 for (u, oo), (p, yy) in data[runs[0]].items() if oo == o and yy)
    print(f"{y}  " + "  ".join(cells) + f"  {npos:6d}")
print("\nby region (pooled over origins)")
for reg in sorted(set(region.values())):
    cells = []
    for r in runs:
        g = defaultdict(list)
        for (u, o), v in data[r].items():
            if region.get(u) == reg:
                g[o].append(v)
        cells.append(f"{auc(g):14.3f}")
    npos = sum(1 for (u, o), (p, yy) in data[runs[0]].items() if region.get(u) == reg and yy)
    print(f"{reg:<10}" + "  ".join(cells) + f"  {npos:6d}")

print("\n2. year country node weights by group: mean over origins")
for span in ((1990, 2002), (2003, 2022)):
    ws = {}
    for r in runs:
        acc = defaultdict(list)
        for line in open(os.path.join(repo, "data/runs", r, KIND, "weights.tsv")):
            s, lvl, yr, g, w = line.rstrip("\n").split("\t")
            if s == "year" and lvl == "country" and span[0] <= int(yr) <= span[1]:
                acc[g].append(float(w))
        ws[r] = {g: sum(v) / len(v) for g, v in acc.items()}
    groups = sorted(set().union(*[set(w) for w in ws.values()]), key=lambda g: -max(w.get(g, 0) for w in ws.values()))
    print(f"  {span[0]}-{span[1]}   " + "  ".join(f"{r:>14}" for r in runs))
    for g in groups:
        if max(w.get(g, 0) for w in ws.values()) >= 0.01:
            print(f"  {g:<18}" + "  ".join(f"{ws[r].get(g, 0):14.3f}" for r in runs))
