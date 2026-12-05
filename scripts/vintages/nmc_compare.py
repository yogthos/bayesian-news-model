"""Compare two NMC abridged CSVs on overlapping (ccode, year): share of cells that differ, per variable.
Usage: python3 -I nmc_compare.py OLD.csv NEW.csv"""
import csv, sys
def load(p):
    out = {}
    for r in csv.DictReader(open(p, encoding="latin-1")):
        r = {k.lower(): v for k, v in r.items()}
        out[(int(r["ccode"]), int(r["year"]))] = r
    return out
a, b = load(sys.argv[1]), load(sys.argv[2])
keys = a.keys() & b.keys()
print(f"overlap {len(keys)} rows; only old {len(a.keys()-b.keys())}; only new {len(b.keys()-a.keys())}")
for v in ["milex", "milper", "irst", "pec", "tpop", "upop", "cinc"]:
    diff = 0; big = 0
    for k in keys:
        x, y = float(a[k][v]), float(b[k][v])
        if abs(x - y) > 1e-6 * max(1, abs(x)):
            diff += 1
            if x > 0 and abs(y / x - 1) > 0.1: big += 1
    print(f"{v}: {diff} differ ({100*diff/len(keys):.1f}%), {big} by >10%")
