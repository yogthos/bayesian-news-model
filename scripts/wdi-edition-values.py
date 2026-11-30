"""Gathers the WDI Database Archives' values fetched by scripts/vintages/
wdi_fetch.py (data/raw/vintages/wdi/<series>/<edition>.tsv.gz, iso3 year
value) into one table per series for bnm.known/read-edition-table
(bnm-7yg.8.3.7):

  data/raw/vintages/wdi/<series>/editions.tsv   edition (YYYY-MM) iso3 year value

  python3 -I scripts/wdi-edition-values.py data/raw/vintages/wdi
"""
import gzip
import os
import sys

base = sys.argv[1]
for s in sorted(os.listdir(base)):
    d = os.path.join(base, s)
    if not os.path.isdir(d):
        continue
    eds = sorted(f for f in os.listdir(d) if f.endswith(".tsv.gz"))
    if not eds:
        continue
    n = 0
    with open(os.path.join(d, "editions.tsv"), "w") as out:
        out.write("edition\tiso3\tyear\tvalue\n")
        for f in eds:
            e = f[:6]
            month = e[:4] + "-" + e[4:6]
            with gzip.open(os.path.join(d, f), "rt") as g:
                next(g)
                for line in g:
                    out.write(month + "\t" + line)
                    n += 1
    print(s, len(eds), "editions", n, "rows", file=sys.stderr)
