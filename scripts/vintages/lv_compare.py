"""Compare LV vintage onsets.tsv files with the repo's catalogues (data/derived/lv2018.csv banking rows,
data/raw/slow/lv/lv2026.csv). Writes OUT (tsv: iso3, start_year, in_<vintage>... columns). Prints a summary.
Usage: python3 -I lv_compare.py OUT VINTAGE_DIR..."""
import csv, sys, os
out, dirs = sys.argv[1], sys.argv[2:]
sets, bl = {}, {}
for d in dirs:
    v = os.path.basename(d.rstrip("/")).split("-")[0]
    rs = list(csv.DictReader(open(os.path.join(d, "onsets.tsv")), delimiter="\t"))
    sets[v] = {(r["iso3"], int(r["start_year"])) for r in rs}
    bl[v] = {(r["iso3"], int(r["start_year"])) for r in rs if r["notes"]}
sets["repo-lv2018"] = {(r["iso"], int(r["year"])) for r in csv.DictReader(open("data/derived/lv2018.csv")) if r["kind"] == "banking"}
rs = list(csv.DictReader(open("data/raw/slow/lv/lv2026.csv")))
sets["repo-lv2026"] = {(r["iso"], int(r["start"])) for r in rs}
bl["repo-lv2026"] = {(r["iso"], int(r["start"])) for r in rs if r["borderline"] == "1"}
keys = sorted(set().union(*sets.values()))
names = list(sets)
with open(out, "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["iso3", "start_year"] + names)
    for k in keys:
        w.writerow(list(k) + [("B" if k in bl.get(n, ()) else "1") if k in sets[n] else "" for n in names])
prev = None
for n in names:
    cs = {c for c, _ in sets[n]}
    print(f"{n}: {len(sets[n])} onsets in {len(cs)} countries ({len(bl.get(n, ()))} borderline)")
    if prev:
        a, b = sets[prev], sets[n]
        ca, cb = {c for c, _ in a}, {c for c, _ in b}
        print(f"   vs {prev}: added {sorted(b - a)}")
        print(f"   vs {prev}: dropped {sorted(a - b)}")
        print(f"   countries new {sorted(cb - ca)}; countries gone {sorted(ca - cb)}")
    prev = n
