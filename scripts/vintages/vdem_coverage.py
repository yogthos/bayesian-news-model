"""Coverage of a V-Dem vdem.RData (vdemdata package format): countries, year range, columns, last-year coverage.
Writes DIR/coverage.tsv (country_text_id, first_year, last_year, n_years). Parses with the 'rdata' package
(a pure-Python reader; nothing in the file is executed). Usage: python -I vdem_coverage.py DIR"""
import sys, os, csv, rdata
d = sys.argv[1]
parsed = rdata.parser.parse_file(os.path.join(d, "vdem.RData"))
obj = rdata.conversion.convert(parsed)
df = obj["vdem"] if "vdem" in obj else next(iter(obj.values()))
cc, yy = df["country_text_id"], df["year"].astype(int)
g = df.assign(year=yy).groupby("country_text_id")["year"].agg(["min", "max", "count"])
with open(os.path.join(d, "coverage.tsv"), "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["country_text_id", "first_year", "last_year", "n_years"])
    for c, r in g.iterrows():
        w.writerow([c, r["min"], r["max"], r["count"]])
last = yy.max()
print(f"{d}\trows={len(df)}\tcols={df.shape[1]}\tcountries={cc.nunique()}\tyears={yy.min()}-{last}\t"
      f"countries_in_{last}={df.loc[yy == last, 'country_text_id'].nunique()}\t"
      f"v2x_polyarchy_nonnull_{last}={df.loc[yy == last, 'v2x_polyarchy'].notna().sum() if 'v2x_polyarchy' in df else 'NA'}")
