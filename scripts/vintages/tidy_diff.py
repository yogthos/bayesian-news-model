"""Compare two wide tidy.tsv files (iso3, year, cols...) on shared keys. Usage: python3 -I tidy_diff.py A B [col]"""
import csv, sys
def load(p):
    return {(r["iso3"], r["year"]): r for r in csv.DictReader(open(p), delimiter="\t")}
a, b = load(sys.argv[1]), load(sys.argv[2])
cols = sys.argv[3:] or [c for c in next(iter(a.values())) if c not in ("iso3", "year")]
print(f"keys: A {len(a)} B {len(b)} shared {len(a.keys() & b.keys())}; countries only in A {sorted({k[0] for k in a} - {k[0] for k in b})}; only in B {sorted({k[0] for k in b} - {k[0] for k in a})}")
for c in cols:
    n = d = 0; ex = []
    for k in a.keys() & b.keys():
        x, y = a[k].get(c, ""), b[k].get(c, "")
        if x and y:
            n += 1
            if abs(float(x) - float(y)) > 1e-6 * max(1, abs(float(x))):
                d += 1
                if len(ex) < 5: ex.append((k, x, y))
    print(f"{c}: compared {n}, differ {d}; e.g. {ex}")
