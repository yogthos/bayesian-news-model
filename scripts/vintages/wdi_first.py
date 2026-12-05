"""First WDI edition holding each (country, indicator, year) value, from the per-edition files written by
wdi_fetch.py. Writes OUT/first-published.tsv (iso3, indicator, year, first_edition, edition_month = later of the edition id's and label's month) and prints
per-series counts. left_censored=1 marks values already in the series' first edition with any values (the
archive's floor, 2002 for most series): their true first publication is that edition or earlier. Editions with no values for a series are skipped (an empty edition is not evidence).
Usage: python3 -I wdi_first.py OUT SERIES..."""
import csv, gzip, glob, json, os, sys

out, series = sys.argv[1], sys.argv[2:]
MONTHS = {m: i + 1 for i, m in enumerate(["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"])}
# an edition's month: the later of its id's month and its label's (the archive lists 201703 as "2017 Apr")
label = {}
for v in json.load(open(os.path.join(out, "versions.json")))["source"][0]["concept"][0]["variable"]:
    y, m = v["value"].split()
    a, b = (int(v["id"][:4]), int(v["id"][4:6])), (int(y), MONTHS[m[:3]])
    label[v["id"]] = "%04d-%02d" % max(a, b)
rows = []
for s in series:
    first = {}
    eds = sorted(os.path.basename(p)[:6] for p in glob.glob(os.path.join(out, s, "*.tsv.gz")))
    nonempty = 0
    for e in eds:
        with gzip.open(os.path.join(out, s, e + ".tsv.gz"), "rt") as f:
            r = list(csv.DictReader(f, delimiter="\t"))
        if r:
            nonempty += 1
        for x in r:
            first.setdefault((x["iso3"], int(x["year"])), e)
    floor = min(first.values()) if first else None
    for (c, y), e in first.items():
        rows.append((c, s, y, e, label[e], int(e == floor)))
    print(f"{s}: {len(eds)} editions fetched, {nonempty} with values, {len(first)} country-years, "
          f"first edition with values {min(first.values()) if first else '-'}")
rows.sort()
with open(os.path.join(out, "first-published.tsv"), "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["iso3", "indicator", "year", "first_edition", "edition_month", "left_censored"])
    w.writerows(rows)
