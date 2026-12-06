"""Conflict onsets in one UCDP/PRIO Armed Conflict Dataset version: DIR/onsets.tsv
(conflict_id, first_year, last_year, location, type_of_conflict, gwno_loc) from the data file in DIR
(csv, csv inside a zip, xlsx or xls). Prints counts. Usage: python -I ucdp_tidy.py DIR"""
import sys, os, glob, zipfile, io, csv
import pandas as pd

d = sys.argv[1]
f = (glob.glob(os.path.join(d, "*-csv.zip")) + glob.glob(os.path.join(d, "*.csv")) +
     glob.glob(os.path.join(d, "*.xlsx")) + glob.glob(os.path.join(d, "*.xls")))[0]
if f.endswith(".zip"):
    z = zipfile.ZipFile(f)
    name = next(n for n in z.namelist() if n.lower().endswith(".csv") and not n.startswith("__MACOSX"))
    df = pd.read_csv(io.BytesIO(z.read(name)), encoding="latin-1")
elif f.endswith(".csv"):
    df = pd.read_csv(f, encoding="latin-1")
else:
    df = pd.read_excel(f)
cols = {c.lower(): c for c in df.columns}


def pick(*names):
    for n in names:
        if n in cols:
            return df[cols[n]]
    return pd.Series([""] * len(df))


t = pd.DataFrame({
    "conflict_id": pick("conflict_id", "id", "conflictid"),
    "year": pd.to_numeric(pick("year"), errors="coerce"),
    "location": pick("location"),
    "type_of_conflict": pick("type_of_conflict", "type"),
    "gwno_loc": pick("gwno_loc", "gwnoloc", "gwno_a", "gwnoa"),
}).dropna(subset=["year"])
g = t.groupby("conflict_id").agg(first_year=("year", "min"), last_year=("year", "max"),
                                 location=("location", "first"), type_of_conflict=("type_of_conflict", "first"),
                                 gwno_loc=("gwno_loc", "first")).reset_index().sort_values(["first_year", "conflict_id"])
g.to_csv(os.path.join(d, "onsets.tsv"), sep="\t", index=False)
print(f"{d}\tfile={os.path.basename(f)}\trows={len(t)}\tconflicts={len(g)}\tyears={int(t.year.min())}-{int(t.year.max())}"
      f"\tcolumns={list(df.columns)[:6]}")
