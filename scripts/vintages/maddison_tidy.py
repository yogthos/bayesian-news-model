"""Tidy extract of one Maddison vintage: writes <dir>/tidy.tsv (iso3, year, gdppc, pop[, cgdppc]),
<dir>/countries.tsv (iso3, name_in_file, first_year, last_year) and <dir>/unmapped.tsv (rows not mapped to a country:
aggregates and anything the name table misses).

Usage: python -I maddison_tidy.py KIND FILE OUTDIR [NAMES_FROM_MPD2020_XLSX]
  KIND: horizontal (Maddison 'Historical Statistics' horizontal files 2004-2010: sheets Population / PerCapita GDP),
        regional2003 (2003 per-region files: GDP/POP/Percap sheets, countries in columns),
        mpd2013 (PerCapitaGDPUpdate sheet, countries in columns, gdppc only),
        mpd2018 | mpd2020 | mpd2023 ('Full data' long sheet with countrycode).
Units: pop in thousands; gdppc in 1990 GK$ (<=2013) or 2011$ (2018, 2020) or 2011$ (2023). 2018: gdppc = rgdpnapc
(growth-consistent series), cgdppc kept as an extra column.
"""
import sys, os, csv, re, unicodedata, numbers
import pandas as pd

kind, path, out = sys.argv[1], sys.argv[2], sys.argv[3]
mpd_names = sys.argv[4] if len(sys.argv) > 4 else None
os.makedirs(out, exist_ok=True)


def norm(s):
    s = unicodedata.normalize("NFKD", str(s)).encode("ascii", "ignore").decode().lower()
    s = re.sub(r"\(.*?\)", " ", s)
    s = re.sub(r"[^a-z/&' ]", " ", s)
    return re.sub(r"\s+", " ", s).strip()


MANUAL = {
    "switzerand": "CHE", "switzerland": "CHE", "united states": "USA", "united kingdom": "GBR", "england/gb/uk": "GBR",
    "czechoslovakia": "CSK", "yugoslavia": "YUG", "ussr": "SUN", "bosnia": "BIH", "macedonia": "MKD",
    "serbia/montenegro": "SCG", "serbia/montenegro/kosovo": "SCG", "serbia montenegro kosovo": "SCG",
    "russian federation": "RUS", "russia": "RUS", "moldova": "MDA", "kyrgyzstan": "KGZ", "south korea": "KOR",
    "north korea": "PRK", "korea": "KOR", "burma": "MMR", "myanmar": "MMR", "laos": "LAO", "vietnam": "VNM",
    "iran": "IRN", "syria": "SYR", "south arabia": "SAU", "saudi arabia": "SAU", "palestine and gaza": "PSE",
    "west bank and gaza": "PSE", "west bank gaza": "PSE", "cape verde": "CPV", "comoro islands": "COM",
    "congo": "COG", "congo 'brazzaville'": "COG", "congo brazzaville": "COG", "cote d'ivoire": "CIV",
    "ivory coast": "CIV", "eritrea and ethiopia": "ETH+ERI", "eritrea & ethiopia": "ETH+ERI", "ethiopia": "ETH",
    "gambia": "GMB", "guinea bissau": "GNB", "reunion": "REU", "sao tome and principe": "STP", "swaziland": "SWZ",
    "tanzania": "TZA", "zaire": "COD", "zaire congo kinshasa": "COD", "libya": "LBY", "haiti": "HTI",
    "taiwan": "TWN", "hong kong": "HKG", "bolivia": "BOL", "venezuela": "VEN", "germany": "DEU",
    "germany centre north": "DEU", "italy": "ITA", "turkey": "TUR", "czech republic": "CZE", "slovakia": "SVK",
    "indonesia": "IDN", "indonesia including timor until": "IDN", "cambodia": "KHM", "united arab emirates": "ARE",
    "trinidad and tobago": "TTO", "trinidad & tobago": "TTO", "dominican republic": "DOM", "puerto rico": "PRI",
    "central african republic": "CAF", "egypt": "EGY", "mauritania": "MRT", "mauritius": "MUS",
    "w germany": "DEU_W", "west germany": "DEU_W", "e germany": "DDR", "east germany": "DDR",
    "f ussr": "SUN", "f yugoslavia": "YUG", "f czechoslovakia": "CSK", "holland/netherlands": "NLD",
    "s korea": "KOR", "n korea": "PRK", "uae": "ARE", "palestine": "PSE", "macedonia fyr": "MKD",
    "bosnia herzegovina": "BIH", "bosnia and herzegovina": "BIH", "serbia": "SRB", "montenegro": "MNE",
    "kosovo": "XKX", "dem rep congo": "COD", "d r of the congo": "COD", "congo dem rep": "COD", "brazzaville congo": "COG",
    "botsw": "BWA", "c african rep": "CAF", "eq guinea": "GNQ", "s tome principe": "STP", "s tome & principe": "STP",
    "antigua & barbuda": "ATG", "brunei": "BRN", "east timor": "TLS", "faeroe islands": "FRO", "micronesia": "FSM",
    "neth antilles": "ANT", "saint helena": "SHN", "st kitts nevis": "KNA", "st pierre and miquelon": "SPM",
    "st vincent": "VCT", "st lucia": "LCA", "virgin islands": "VIR", "wallis and fortuna": "WLF",
    "cape colony/ south africa": "ZAF", "centr afr rep": "CAF", "congo kinshasa": "COD", "czech rep": "CZE",
    "czecho slovakia": "CSK", "dominican rep": "DOM", "holland/ netherlands": "NLD", "n zealand": "NZL",
    "sao tome & principe": "STP", "t & tobago": "TTO", "turk menistan": "TKM", "w bank & gaza": "PSE",
    "netherlds": "NLD", "switzerl": "CHE", "uk": "GBR",
    "camer": "CMR", "c afr rep": "CAF", "comor is": "COM", "g bissau": "GNB", "seychell": "SYC", "s leone": "SLE",
    "eq guin": "GNQ", "principe": "STP", "w sahara": "ESH",
    "s africa": "ZAF", "gabon": "GAB", "mozamb": "MOZ", "madag": "MDG", "seyc": "SYC", "sierra l": "SLE",
}
AGG = re.compile(r"^(former |f czecho|f yugo|f ussr|total|world|\d|western europe|western offshoots|eastern europe|latin america|asia|africa|"
                 r"successor|yugoslav and czech|small|former usss|.*countries|.*average)", re.I)

if mpd_names:
    m = pd.read_excel(mpd_names, sheet_name="Full data", usecols=["countrycode", "country"]).drop_duplicates()
    for c, n in zip(m["countrycode"], m["country"]):
        MANUAL.setdefault(norm(n), c)


def iso(name):
    raw = str(name).split(" - ")[0].split(" : ")[0]
    if re.match(r"\s*guyana\s*\(fr", raw, re.I):
        return "GUF"
    n = norm(raw)
    if not n or AGG.match(n):
        return None
    if n in MANUAL:
        return MANUAL[n]
    try:
        import pycountry
        return pycountry.countries.lookup(n.title()).alpha_3
    except (LookupError, ImportError):
        return None


data = {}  # (iso, year) -> {gdppc, pop, cgdppc}
names, unmapped = {}, set()
srcname, conflicts = {}, set()


def put(code, name, year, var, v):
    try:
        v = float(v); year = int(float(year))
    except (TypeError, ValueError):
        return
    if v != v:
        return
    rec = data.setdefault((code, year), {})
    src = srcname.setdefault((code, year, var), str(name).strip())
    if var in rec and src != str(name).strip() and rec[var] != v:
        conflicts.add((code, src, str(name).strip()))
        return
    rec[var] = v
    names.setdefault(code, set()).add(str(name).strip())


def horizontal(sheet, var):
    d = pd.read_excel(path, sheet_name=sheet, header=None)
    yr_row = next(i for i in range(10) if sum(isinstance(x, numbers.Real) and x == x and 1 <= x <= 2100
                                             for x in d.iloc[i, 1:]) > 20)
    years = d.iloc[yr_row]
    for i in range(yr_row + 1, len(d)):
        name = d.iloc[i, 0]
        if not isinstance(name, str):
            continue
        vals = [(years[j], d.iloc[i, j]) for j in range(1, d.shape[1])
                if isinstance(years[j], numbers.Real) and years[j] == years[j]]
        if not any(pd.notna(v) and not isinstance(v, str) for _, v in vals):
            continue
        code = iso(name)
        if code is None:
            unmapped.add((sheet, name.strip())); continue
        for y, v in vals:
            if not isinstance(v, str):
                put(code, name, y, var, v)


def wide_cols(sheet, var, header_row_hint=None):
    d = pd.read_excel(path, sheet_name=sheet, header=None)
    hdr = header_row_hint if header_row_hint is not None else max(
        range(12), key=lambda i: sum(isinstance(x, str) for x in d.iloc[i, 1:]))
    for j in range(1, d.shape[1]):
        name = d.iloc[hdr, j]
        if not isinstance(name, str):
            continue
        code = iso(name)
        if code is None:
            unmapped.add((sheet, name.strip())); continue
        for i in range(hdr + 1, len(d)):
            y = d.iloc[i, 0]
            if isinstance(y, numbers.Real) and y == y and 1 <= y <= 2100 and not isinstance(d.iloc[i, j], str):
                put(code, name, y, var, d.iloc[i, j])


if kind == "horizontal":
    horizontal("Population", "pop")
    horizontal("PerCapita GDP", "gdppc")
elif kind == "regional2003":
    x = pd.ExcelFile(path).sheet_names
    wide_cols([s for s in x if s.upper().startswith("POP")][0], "pop")
    wide_cols([s for s in x if "CAP" in s.upper()][0], "gdppc")
elif kind == "mpd2013":
    wide_cols("PerCapitaGDPUpdate", "gdppc", 2)
else:
    d = pd.read_excel(path, sheet_name="Full data")
    g = "rgdpnapc" if kind == "mpd2018" else "gdppc"
    for r in d.itertuples(index=False):
        r = r._asdict()
        put(r["countrycode"], r["country"], r["year"], "gdppc", r.get(g))
        put(r["countrycode"], r["country"], r["year"], "pop", r.get("pop"))
        if kind == "mpd2018":
            put(r["countrycode"], r["country"], r["year"], "cgdppc", r.get("cgdppc"))

cols = ["gdppc", "pop"] + (["cgdppc"] if kind == "mpd2018" else [])


def fmt(v):
    return "" if v is None else (str(int(v)) if float(v).is_integer() else repr(v))


with open(os.path.join(out, "tidy.tsv"), "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["iso3", "year"] + cols)
    for (c, y), r in sorted(data.items()):
        w.writerow([c, y] + [fmt(r.get(k)) for k in cols])
span = {}
for (c, y), r in data.items():
    if "gdppc" in r:
        a, b = span.get(c, (y, y)); span[c] = (min(a, y), max(b, y))
with open(os.path.join(out, "countries.tsv"), "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["iso3", "name_in_file", "first_gdppc_year", "last_gdppc_year"])
    for c in sorted(names):
        a, b = span.get(c, ("", ""))
        w.writerow([c, " | ".join(sorted(names[c])), a, b])
with open(os.path.join(out, "unmapped.tsv"), "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["sheet", "row_or_column_label"])
    w.writerows(sorted(unmapped))
for c in sorted(conflicts):
    print("CONFLICT (first label kept):", c)
ys = [y for (c, y), r in data.items() if "gdppc" in r] or [0]
yrs_1950 = {c for (c, y), r in data.items() if "gdppc" in r and y == 1950}
print(f"{out}\tcountries_gdppc={len(span)}\tyears={min(ys)}-{max(ys)}\tcountries_gdppc_1950={len(yrs_1950)}\t"
      f"rows={len(data)}\tunmapped={len(unmapped)}")
