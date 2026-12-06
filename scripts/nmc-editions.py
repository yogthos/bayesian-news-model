"""Tidy tables of the Correlates of War National Material Capabilities
editions held under data/raw/vintages/cow-nmc/<version>/ (bnm-7yg.8.3.6,
docs/AVAILABILITY.md), for bnm.known/read-vintages:

  data/raw/vintages/cow-nmc/<version>/tidy.tsv   iso3 year tpop upop milex milper

COW codes are mapped as scripts/political-long.py maps them (the
Gleditsch-Ward list, the Cline coup file's pairs, the same successors);
COW's missing codes (negative values) are left blank.

  python3 -I scripts/nmc-editions.py data/raw/vintages/cow-nmc
"""
import csv
import importlib.util
import os
import sys

RAW = "data/raw/slow"
spec = importlib.util.spec_from_file_location("sn", "scripts/slow-normalize.py")
sn = importlib.util.module_from_spec(spec)
spec.loader.exec_module(sn)

COLS = ["tpop", "upop", "milex", "milper"]


def iso_map():
    iso_of = {}
    for line in open(f"{RAW}/ucdp/iisystem.dat", encoding="latin-1"):
        f = line.rstrip("\n").split("\t")
        if len(f) >= 5:
            iso = sn.iso3_of_name(f[2])
            if iso:
                iso_of[int(f[0])] = iso
    for r in csv.DictReader(open(f"{RAW}/coups/Coup-data-2.2.2.csv", encoding="utf-8")):
        iso = sn.iso3_of_name(r["country"])
        if iso:
            iso_of.setdefault(int(r["cowcode"]), iso)
    iso_of.update({210: "NLD", 255: "DEU", 300: "AUT", 329: "ITA", 680: "YEM"})
    return iso_of


def nmc_csv(d):
    """The edition's main table: the CSV under `d` with ccode, year and tpop
    columns that is not a supplement."""
    for root, _, files in os.walk(d):
        for name in sorted(files):
            if name.lower().endswith(".csv") and "supplement" not in name.lower():
                p = os.path.join(root, name)
                with open(p, encoding="latin-1") as f:
                    head = f.readline().lower()
                if all(c in head for c in ("ccode", "year", "tpop")):
                    return p
    return None


def main(base):
    iso_of = iso_map()
    for v in sorted(os.listdir(base)):
        d = os.path.join(base, v)
        p = nmc_csv(d) if os.path.isdir(d) else None
        if not p:
            continue
        n = 0
        with open(p, encoding="latin-1") as f, open(os.path.join(d, "tidy.tsv"), "w") as out:
            out.write("iso3\tyear\t" + "\t".join(COLS) + "\n")
            for r in csv.DictReader(f):
                r = {k.lower(): x for k, x in r.items()}
                iso = iso_of.get(int(r["ccode"]))
                if not iso:
                    continue
                vals = []
                for c in COLS:
                    x = r.get(c, "")
                    vals.append(x if x not in ("", None) and float(x) >= 0 else "")
                out.write(f"{iso}\t{int(r['year'])}\t" + "\t".join(vals) + "\n")
                n += 1
        print(v, os.path.relpath(p, d), n, "rows", file=sys.stderr)


if __name__ == "__main__":
    main(sys.argv[1])
