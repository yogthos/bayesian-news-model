"""bnm-7yg.8.11 step 2a (registered in docs/CALIBRATION.md, "Sovereign
defaults on a consistent target"): catalogue A (the Global Macro Database's
sovereign crisis runs throughout) and C (the BoC-BoE database's
foreign-currency bank loans or bonds in default) against the current
catalogue and the established pair (Laeven & Valencia, Reinhart & Rogoff).
Writes data/derived/sovereign-gmd.csv and sovereign-boc.csv (kind,iso,month,
busy, as econ-events.csv) and their coverage files; no run.

  python3 -I docs/studies/sovereign_catalogues.py <repo> <onsets.tsv>
"""
import csv
import importlib.util
import os
import re
import sys
import unicodedata
from collections import defaultdict

HERE = os.path.dirname(os.path.abspath(__file__))


def _load(name):
    spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, name + ".py"))
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


def norm(s):
    s = unicodedata.normalize("NFKD", s).encode("ascii", "ignore").decode()
    s = s.lower().replace("&", "and")
    return re.sub(r"[^a-z]+", " ", s).strip()


def name_table(edn_text):
    """{normalized name: iso3} from countries.edn's :name and :names."""
    table = {}
    for m in re.finditer(r"\{([^{}]*)\}", edn_text):
        b = m.group(1)
        iso = re.search(r':iso3 "([A-Z]{3})"', b)
        if not iso:
            continue
        for n in re.findall(r'"([^"]+)"', b[b.find(":name"):]):
            if not re.fullmatch(r"[a-z]/[a-z-]+", n):
                table.setdefault(norm(n), iso.group(1))
    return table


OVERRIDES = {"cabo verde": "CPV", "congo dem rep": "COD", "congo rep": "COG", "korea dem people s rep": "PRK",
             "lao pdr": "LAO", "micronesia": "FSM", "sao tome and principe": "STP", "turkiye": "TUR",
             "yemen": "YEM", "gambia": "GMB", "bahamas": "BHS", "russian federation": "RUS",
             "kyrgyz republic": "KGZ", "slovak republic": "SVK", "syrian arab republic": "SYR",
             "venezuela": "VEN", "iran": "IRN", "egypt": "EGY", "viet nam": "VNM", "st lucia": "LCA",
             "st vincent and the grenadines": "VCT", "st kitts and nevis": "KNA", "macedonia": "MKD",
             "north macedonia": "MKD", "eswatini": "SWZ", "swaziland": "SWZ", "timor leste": "TLS",
             "west bank and gaza": "PSE", "burma": "MMR", "myanmar": "MMR", "korea": "KOR",
             "cote d ivoire": "CIV", "cote divoire": "CIV", "dem rep of congo kinshasa": "COD", "rep of congo brazzaville": "COG",
             "korea democratic people s republic of north": "PRK", "the gambia": "GMB",
             "ussr russian federation": "RUS", "eswatini swaziland": "SWZ"}


def to_iso(name, table):
    n = norm(name)
    return OVERRIDES.get(n) or table.get(n)


def runs_start(ys):
    return {y for y in ys if y - 1 not in ys}


def default_onsets(years):
    """{year amount in default} -> the first years of runs with an amount above 0."""
    return runs_start({y for y, v in years.items() if v > 0})


def agree(a, b, lo, hi):
    """(a's onsets in lo..hi matched by b within a year, a's onsets there)."""
    n = hit = 0
    for u, ys in a.items():
        for y in ys:
            if lo <= y <= hi:
                n += 1
                hit += any(abs(y - z) <= 1 for z in b.get(u, ()))
    return hit, n


def read_boc(path, table):
    rows = list(csv.reader(open(path, encoding="utf-8-sig")))
    i = [n for n, r in enumerate(rows) if r == ["OBSERVATIONS"]][0]
    h = rows[i + 1]
    col = {c: j for j, c in enumerate(h)}
    amounts, years, unmatched = defaultdict(dict), defaultdict(set), set()
    groups = {"World", "Advanced economies", "Emerging/frontier markets", "HIPC countries",
              "Other developing countries", "Countries with identified domestic arrears only"}
    for r in rows[i + 2:]:
        if len(r) < len(h) or r[col["DEBT_COUNTRY"]] in groups or not r[col["DEBT_YEAR"]].isdigit():
            continue
        iso = to_iso(r[col["DEBT_COUNTRY"]], table)
        if not iso:
            unmatched.add(r[col["DEBT_COUNTRY"]])
            continue
        y = int(r[col["DEBT_YEAR"]])
        v = sum(float(r[col[c]]) for c in ("DEBT_FC_BANK_LOANS_2026", "DEBT_FC_BONDS_2026") if r[col[c]] not in ("", None))
        amounts[iso][y] = v
        years[iso].add(y)
    return {u: default_onsets(a) for u, a in amounts.items()}, years, sorted(unmatched)


def write(repo, name, onsets, cover):
    with open(os.path.join(repo, f"data/derived/sovereign-{name}.csv"), "w") as fh:
        fh.write("kind,iso,month,busy\n")
        for u in sorted(onsets):
            if u not in cover:
                continue  # a place outside the catalogue's coverage (e.g. ANT)
            a, b = cover[u]
            for y in sorted(onsets[u]):
                if a <= y <= b:
                    fh.write(f"sovereign_default,{u},{12 * y},12\n")
    with open(os.path.join(repo, f"data/derived/sovereign-{name}-coverage.csv"), "w") as fh:
        fh.write("kind,iso,from,through\n")
        for u in sorted(cover):
            a, b = cover[u]
            fh.write(f"sovereign_default,{u},{12 * a},{12 * b + 11}\n")


def main(argv):
    repo, onsets_path = argv[0], argv[1]
    ta = _load("target_audit")
    lv, rr, gmd = ta.sovereign_sources(repo)
    est = {u: lv.get(u, set()) | rr.get(u, set()) for u in set(lv) | set(rr)}
    table = name_table(open(os.path.join(repo, "resources/bnm/countries.edn"), encoding="utf-8").read())
    boc, boc_years, unmatched = read_boc(os.path.join(repo, "data/raw/slow/boc-boe-2026/DEBT_2026.csv"), table)
    cur = defaultdict(set)
    for l in open(onsets_path):
        k, u, m = l.rstrip("\n").split("\t")
        if k == "sovereign_default":
            cur[u].add(int(m) // 12)
    print("BoC-BoE names not matched to an ISO code:", unmatched)
    cats = {"current": cur, "A (GMD)": gmd, "C (BoC-BoE)": boc}
    print("\nonsets per year 1975-2025 (current / A / C):")
    for y in range(1975, 2026):
        print(f"   {y}: " + " / ".join(str(sum(1 for u in c if y in c[u])) for c in cats.values()))
    print("\nonsets 2004-2017 and 2018-2025 (per year):")
    for nm, c in cats.items():
        a = sum(1 for u in c for y in c[u] if 2004 <= y <= 2017)
        b = sum(1 for u in c for y in c[u] if 2018 <= y <= 2025)
        print(f"   {nm:<12} {a} ({a / 14:.2f}/yr)  {b} ({b / 8:.2f}/yr)  ratio {(b / 8) / max(a / 14, 1e-9):.2f}")
    print("\nagreement within a year, 1975-2016 (matched / onsets):")
    for nm, c in (("A (GMD)", gmd), ("C (BoC-BoE)", boc)):
        h1, n1 = agree(c, est, 1975, 2016)
        h2, n2 = agree(est, c, 1975, 2016)
        print(f"   {nm:<12} its onsets found in LV/RR {h1}/{n1} ({h1 / max(n1, 1):.2f}); LV/RR onsets found in it {h2}/{n2} ({h2 / max(n2, 1):.2f})")
    h, n = agree(gmd, boc, 2018, 2023)
    h2, n2 = agree(boc, gmd, 2018, 2023)
    print(f"\n2018-2023: A's onsets found in C {h}/{n}; C's onsets found in A {h2}/{n2}")
    # A covers every country the current sovereign catalogue covers, 1970-2023
    cov = {}
    for r in csv.DictReader(open(os.path.join(repo, "data/derived/econ-coverage.csv"))):
        if r["kind"] == "sovereign_default":
            cov[r["iso"]] = (max(1970, int(r["from"]) // 12), min(2023, int(r["through"]) // 12))
    write(repo, "gmd", gmd, cov)
    write(repo, "boc", boc, {u: (max(1960, min(ys)), min(2025, max(ys))) for u, ys in boc_years.items()})
    print("\nwrote data/derived/sovereign-gmd.csv, sovereign-boc.csv and their coverage files")


if __name__ == "__main__":
    main(sys.argv[1:])
