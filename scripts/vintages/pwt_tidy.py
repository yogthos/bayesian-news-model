"""Tidy extract of one PWT vintage: writes <dir>/tidy.tsv (iso3, year, variable, value),
<dir>/mapping.tsv (variable, source_column, transform, relation, note) and <dir>/countries.tsv.

Usage: python -I pwt_tidy.py VERSION DIR
Run with a venv that has pandas, xlrd, openpyxl, pycountry. Reads only; never executes the downloads.

Variable policy: modern PWT names (rgdpna, rgdpe, pop, rkna, rtfpna, labsh, csh_i, irr) are used where the
version has that column. Older versions (5.6-7.1) have no equivalent of most of them; their nearest columns are
kept under their own lower-cased names (rgdpch, rgdpl, rgdpl2, ki, kapw) and mapping.tsv says which modern
variable each approximates. Population is the one exact match; it is rescaled from thousands to millions.
"""
import sys, os, csv
import pandas as pd

version, d = sys.argv[1], sys.argv[2]
MODERN = ["rgdpna", "rgdpe", "pop", "rkna", "rtfpna", "labsh", "csh_i", "irr"]

# PWT 5.6 country names -> ISO3 (historical units get ISO 3166-3 codes)
NAMES56 = {
    "CAPE VERDE IS.": "CPV", "CENTRAL AFR.R.": "CAF", "CZECHOSLOVAKIA": "CSK", "DOMINICAN REP.": "DOM",
    "GERMANY, EAST": "DDR", "GERMANY, WEST": "DEU", "GUINEA-BISS": "GNB", "IVORY COAST": "CIV",
    "KOREA, REP.": "KOR", "PAPUA N.GUINEA": "PNG", "REUNION": "REU", "SOLOMON IS.": "SLB",
    "ST.KITTS&NEVIS": "KNA", "ST.LUCIA": "LCA", "ST.VINCENT&GRE": "VCT", "SWAZILAND": "SWZ",
    "TRINIDAD&TOBAGO": "TTO", "TURKEY": "TUR", "U.K.": "GBR", "U.S.A.": "USA", "U.S.S.R.": "SUN",
    "UNITED ARAB E.": "ARE", "WESTERN SAMOA": "WSM", "YUGOSLAVIA": "YUG", "ZAIRE": "COD",
}


def iso_of_name(n):
    import pycountry
    if n in NAMES56:
        return NAMES56[n]
    return pycountry.countries.lookup(n.title()).alpha_3


def num(x):
    try:
        v = float(x)
    except (TypeError, ValueError):
        return None
    return None if v != v else v


rows, mapping, names = [], [], {}


def emit(df, iso_col, col, var, scale=1.0, transform="as is", relation="exact", note=""):
    if col not in df.columns:
        return
    mapping.append((var, col, transform, relation, note))
    for iso, y, x in zip(df[iso_col], df["year"], df[col]):
        v = num(x)
        if v is not None and isinstance(iso, str) and iso.strip():
            rows.append((iso.strip(), int(y), var, v * scale))


major = version.split(".")[0]
if version == "5.6":
    df = pd.read_excel(os.path.join(d, "pwt56_forweb.xls"))
    df = df.rename(columns={"Year": "year"})
    df["iso3"] = [iso_of_name(n) for n in df["Country"]]
    for n, i in zip(df["Country"], df["iso3"]):
        names[i] = n
    emit(df, "iso3", "POP", "pop", 0.001, "thousands -> millions", "exact")
    emit(df, "iso3", "RGDPCH", "rgdpch", 1, "as is", "analog of rgdpe/pop",
         "real GDP per capita, chain index, 1985 international dollars")
    emit(df, "iso3", "RGDPL", "rgdpl", 1, "as is", "analog of rgdpe/pop",
         "real GDP per capita, Laspeyres, 1985 international dollars")
    emit(df, "iso3", "i", "ki", 1, "as is (percent)", "analog of csh_i",
         "real investment share of GDP, percent, 1985 international prices (csh_i is a fraction at current PPPs)")
    emit(df, "iso3", "KAPW", "kapw", 1, "as is", "analog of rkna/emp",
         "non-residential capital stock per worker, 1985 international dollars; sparse")
elif major in ("6", "7"):
    if version in ("6.1", "6.2"):
        df = pd.read_excel(os.path.join(d, f"pwt{version.replace('.', '')}_data.xlsx"), sheet_name="Data",
                           na_values=["na"])
        df = df.rename(columns={"country isocode": "isocode"})
    elif version == "6.3":
        df = pd.read_excel(os.path.join(d, "extracted", "pwt63_w_country_names.xls"))
    elif version == "7.0":
        df = pd.read_csv(os.path.join(d, "extracted", "pwt70_w_country_names.csv"), encoding="latin-1")
    elif version == "7.1":
        df = pd.read_csv(os.path.join(d, "extracted", "pwt71_wo_country_names_wo_g_vars.csv"), encoding="latin-1")
    if "country" in df.columns:
        for n, i in zip(df["country"], df["isocode"]):
            names[i] = n
    else:
        for i in df["isocode"]:
            names[i] = ""
    base = {"6.1": 1996, "6.2": 2000, "6.3": 2005, "7.0": 2005, "7.1": 2005}[version]
    emit(df, "isocode", "POP", "pop", 0.001, "thousands -> millions", "exact")
    emit(df, "isocode", "rgdpch", "rgdpch", 1, "as is", "analog of rgdpe/pop",
         f"real GDP per capita, chain series, {base} international dollars")
    emit(df, "isocode", "rgdpl", "rgdpl", 1, "as is", "analog of rgdpe/pop",
         f"real GDP per capita, Laspeyres, {base} international dollars")
    emit(df, "isocode", "rgdpl2", "rgdpl2", 1, "as is", "analog of rgdpe/pop",
         f"real GDP per capita, Laspeyres from growth of domestic absorption, {base} prices (7.x, 6.3)")
    emit(df, "isocode", "ki", "ki", 1, "as is (percent)", "analog of csh_i",
         "investment share of real GDP per capita, percent (csh_i is a fraction at current PPPs)")
else:
    fn = {"8.0": "pwt80.xlsx", "8.1": "pwt81.xlsx", "9.0": "pwt90.xlsx", "9.1": "pwt91.xlsx",
          "10.0": "pwt100.xlsx", "10.01": "pwt1001.xlsx"}[version]
    df = pd.read_excel(os.path.join(d, fn), sheet_name="Data")
    for n, i in zip(df["country"], df["countrycode"]):
        names[i] = n
    for v in MODERN:
        emit(df, "countrycode", v, v)

with open(os.path.join(d, "tidy.tsv"), "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["iso3", "year", "variable", "value"])
    for r in sorted(rows):
        w.writerow([r[0], r[1], r[2], repr(r[3]) if not float(r[3]).is_integer() else int(r[3])])
with open(os.path.join(d, "mapping.tsv"), "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["variable", "source_column", "transform", "relation", "note"])
    w.writerows(mapping)
with open(os.path.join(d, "countries.tsv"), "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["iso3", "name_in_file"])
    w.writerows(sorted((k, v) for k, v in names.items() if isinstance(k, str)))

# summary: countries and years with any GDP-type datum
gdp = {"rgdpna", "rgdpe", "rgdpch"}
g = [r for r in rows if r[2] in gdp]
ys = [r[1] for r in g]
print(f"{version}\tcountries_in_file={len(names)}\tcountries_with_gdp={len({r[0] for r in g})}\t"
      f"years={min(ys)}-{max(ys)}\trows={len(rows)}\tvars={sorted({r[2] for r in rows})}")
