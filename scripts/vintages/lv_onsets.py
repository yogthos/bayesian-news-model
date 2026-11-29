"""Systemic banking crisis start years from one Laeven-Valencia vintage -> OUT/onsets.tsv
(iso3, start_year, notes) plus OUT/unmatched.tsv for names the repo's name table does not know.

Usage: python -I lv_onsets.py VINTAGE FILE OUT
  2008: FILE = wp08224.pdf  (Table 1 "Timing of Systemic Banking Crises", one row per crisis; no borderline class)
  2010: FILE = wp10146.pdf  (Table 2 "Banking Crisis Start and End Dates"; "3/" marks borderline cases)
  2012: FILE = the xlsx in wp12163.zip ("Crisis Resolution and Outcomes" sheet; "12/" marks borderline)
  2018: FILE = the xlsx in the WP/18/206 dataset zip (same sheet; "8/" marks borderline)
Names are matched with the repo's tables (scripts/slow-normalize.py NAMES, scripts/lv-crises.py ALIASES), read
as code from the repo, not from the downloads. Needs pdfplumber and pandas for the PDF/xlsx vintages.
"""
import csv, os, re, sys, subprocess, importlib.util

vintage, path, out = sys.argv[1], sys.argv[2], sys.argv[3]
here = os.path.dirname(os.path.abspath(__file__))
scripts = os.path.dirname(here)


def load(name, file):
    spec = importlib.util.spec_from_file_location(name, os.path.join(scripts, file))
    m = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(m)
    return m


norm = load("norm", "slow-normalize.py")
src = open(os.path.join(scripts, "lv-crises.py")).read()
ALIASES = eval(re.search(r"ALIASES = (\{.*?\n\})", src, re.S).group(1))
ALIASES.update({
    "china, mainland": "CHN", "china, p.r.": "CHN", "congo, dem rep": "COD", "congo, dem. rep. of": "COD",
    "congo, rep": "COG", "congo, rep. of": "COG", "central african rep": "CAF", "central african rep.": "CAF",
    "kyrgyz rep": "KGZ", "macedonia, fyr": "MKD", "macedonia": "MKD", "côte d'ivoire": "CIV", "côte d’ivoire": "CIV",
    "cote d’ivoire": "CIV", "guinea-bissau": "GNB", "iran, i.r. of": "IRN", "korea, rep. of": "KOR",
    "lao, p.d.r.": "LAO", "lao people's democratic republic": "LAO", "yugoslavia, rep. of": "YUG", "yemen, rep. of": "YEM",
    "gambia, the": "GMB", "swaziland": "SWZ", "venezuela, rep. bolivariana de": "VEN", "venezuela": "VEN",
    "sao tome and principe": "STP", "são tomé and príncipe": "STP", "slovak rep": "SVK", "slovak republic": "SVK",
    "dominican rep": "DOM", "czech rep": "CZE", "estonia": "EST", "taiwan province of china": "TWN",
    "bosnia and": "BIH", "são tomé and principe": "STP", "são tomé & príncipe": "STP", "sao tome & principe": "STP",
    "bosnia and herzegovina": "BIH", "kyrgyz republic": "KGZ", "egypt": "EGY", "russia": "RUS",
})


def iso(name):
    k = re.sub(r"\s+", " ", name.strip()).lower()
    return ALIASES.get(k) or norm.NAMES.get(k) or norm.NAMES.get(k.replace("’", "'"))


rows, unmatched = [], []


def add(name, year, note=""):
    c = iso(name)
    if not c:
        unmatched.append((name, year)); return
    rows.append((c, int(year), note, name))


if vintage == "2008":
    txt = subprocess.run(["pdftotext", "-layout", path, "-"], capture_output=True, text=True, check=True).stdout
    lines = txt.split("\n")
    a = next(i for i, l in enumerate(lines) if "Table 1. Timing of Systemic Banking Crises" in l and "...." not in l)
    b = next(i for i, l in enumerate(lines) if "Table 2. Timing of Financial Crises" in l and "...." not in l)
    for l in lines[a:b]:
        m = re.match(r"^(\S.*?)\s{2,}((?:19|20)\d\d)\b", l)
        if m and not m.group(1).startswith(("Country", "Table")):
            add(m.group(1), m.group(2))
elif vintage == "2010":
    import pdfplumber
    with pdfplumber.open(path) as pdf:
        page = next(p for p in pdf.pages if "Table 2. Banking Crisis Start and End Dates" in (p.extract_text() or ""))
        words = page.extract_words(keep_blank_chars=False, use_text_flow=False)
        hdr = [w for w in words if w["text"] == "Country"]
        xs = sorted(w["x0"] for w in hdr)  # four column bands
        top0 = max(w["bottom"] for w in hdr)
        bands = list(zip(xs, xs[1:] + [page.width + 1]))
        lines = {}
        for w in words:
            if w["top"] <= top0:
                continue
            key = round(w["top"] / 3)
            for i, (lo, hi) in enumerate(bands):
                if lo - 2 <= w["x0"] < hi - 2:
                    lines.setdefault((key, i), []).append(w)
        for (key, i), ws in sorted(lines.items()):
            t = " ".join(w["text"] for w in sorted(ws, key=lambda w: w["x0"]))
            m = re.match(r"^(.+?)(?:\s+((?:\d/|/\d)(?:\s*(?:\d/|/\d))*))?\s+((?:19|20)\d\d)\s+((?:19|20)\d\d|…|\.\.\.)", t)
            if m:
                marks = m.group(2) or ""
                add(m.group(1), m.group(3), "borderline" if "3/" in marks else "")
elif vintage in ("2012", "2018"):
    import pandas as pd
    mark = {"2012": "12/", "2018": "8/"}[vintage]
    d = pd.read_excel(path, sheet_name="Crisis Resolution and Outcomes", header=None)
    for name, start in zip(d.iloc[:, 0], d.iloc[:, 1]):
        if not isinstance(name, str) or name.strip()[:1].isdigit() or name.strip() == "Country":
            continue
        try:
            y = int(float(str(start).split()[0]))
        except (ValueError, IndexError):
            continue
        base = re.sub(r"(\s*\d+/)+\s*$", "", name).strip()
        add(base, y, "borderline" if mark in name else "")
    # cross-check against the 'Crisis Years' sheet (column 1: comma-separated start years)
    cy = pd.read_excel(path, sheet_name="Crisis Years", header=None)
    listed = set()
    for name, ys in zip(cy.iloc[:, 0], cy.iloc[:, 1]):
        if isinstance(name, str) and pd.notna(ys) and iso(name):
            for y in re.findall(r"(?:19|20)\d\d", str(ys)):
                listed.add((iso(name), int(y)))
    mine = {(c, y) for c, y, _, _ in rows}
    print("crisis-years sheet minus outcomes sheet:", sorted(listed - mine))
    print("outcomes sheet minus crisis-years sheet:", sorted(mine - listed))

os.makedirs(out, exist_ok=True)
with open(os.path.join(out, "onsets.tsv"), "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["iso3", "start_year", "notes", "name_in_source"])
    for r in sorted(set(rows)):
        w.writerow(r)
with open(os.path.join(out, "unmatched.tsv"), "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["name_in_source", "start_year"])
    w.writerows(unmatched)
print(f"{vintage}: {len(set(rows))} onsets, {len({r[0] for r in rows})} countries, "
      f"{sum(1 for r in set(rows) if r[2])} borderline, unmatched {unmatched}")
