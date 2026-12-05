"""Banking recognition pilot (docs/CALIBRATION.md, registered 30 November
2026): Metrick-Schmelzing interventions against the banking catalogue the
model learns from. Descriptive; no model.

  python3 -I docs/studies/ms_pilot.py . > data/runs/logs/ms-pilot.txt

Reads data/raw/vintages/metrick-schmelzing/MS database Feb 2024 v2.xlsx,
data/derived/banking-pilot/bank-onsets.tsv and bank-from.tsv (the catalogue,
dumped from bnm.lattice-banking/catalogue with its editions), data/ref/m49.csv.
"""
import collections
import csv
import importlib.util
import os
import random
import re
import sys

repo = sys.argv[1]
spec = importlib.util.spec_from_file_location("xr", os.path.join(repo, "docs/studies/xlsx_read.py"))
assert spec and spec.loader
xr = importlib.util.module_from_spec(spec)
spec.loader.exec_module(xr)

MONTHS = {m: i for i, m in enumerate(["jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec"])}
BROAD = ["BBEL_d", "BBAM_d", "BBCI_d", "BG_d"]
GROUPS = ["NOI_d", "GUARANTEES_d", "LENDING_d", "CAPITAL_INJECTIONS_d", "RESTRUCTURING_d", "ASSET_MANAGEMENT_d", "RULES_d", "OTHER_d"]
WINDOW = 36


def parse_when(w):
    """(month index y*12+m, precision) of an intervention's When; year-only
    dates at January of their first year."""
    w = w.strip()
    m = re.match(r"([A-Za-z]{3})[A-Za-z]*[- ](\d{4})$", w)
    if m and m.group(1).lower() in MONTHS:
        return int(m.group(2)) * 12 + MONTHS[m.group(1).lower()], "month"
    m = re.match(r"(\d{4})s$", w)
    if m:
        return int(m.group(1)) * 12, "decade"
    m = re.match(r"(\d{4})", w)
    if m:
        return int(m.group(1)) * 12, "year"
    return None, None


def era(y):
    return "1970-89" if y < 1990 else ("1990-2007" if y < 2008 else "2008-19")


wb = xr.read(os.path.join(repo, "data/raw/vintages/metrick-schmelzing/MS database Feb 2024 v2.xlsx"))
head, *rows = wb["Unique_Interventions"]
ix = {h: i for i, h in enumerate(head) if h}
iv = []
for r in rows:
    r = r + [""] * (len(head) - len(r))
    code = r[0].strip()
    m = re.match(r"([A-Z]{3})-(\d{4})", code)
    t, prec = parse_when(r[2])
    if not m or t is None:
        continue
    iv.append({"code": code, "iso3": m.group(1), "where": r[1], "when": r[2], "t": t, "prec": prec,
               "candidate": r[ix["Candidate"]].strip() == "1", "what": r[ix["intervention"]].strip(),
               "broad": any(r[ix[b]].strip() == "1" for b in BROAD),
               "groups": [g[:-2] for g in GROUPS if r[ix[g]].strip() == "1"]})
iv.sort(key=lambda d: d["t"])

# the narrative list: one row per intervention, its own crisis codes
# (MX-1994), When as an Excel serial date or text, and the literature
import datetime


def narrative_t(w):
    w = (w or "").strip()
    if re.fullmatch(r"\d{4,5}(\.0+)?", w) and int(float(w)) > 3000:
        d = datetime.date(1899, 12, 30) + datetime.timedelta(days=int(float(w)))
        return d.year * 12 + d.month - 1
    return parse_when(w)[0]


narr = []
for r in wb["Narrative list"][3:]:
    if len(r) > 8 and (r[3] or "").strip():
        t = narrative_t(r[2])
        if t is not None:
            narr.append({"where": r[3].strip().lower(), "t": t, "lit": (r[8] or "").strip()})
lit = collections.defaultdict(list)
for n in narr:
    lit[(n["where"], n["t"])].append(n["lit"])

onsets = [(r["iso3"], int(r["year"]), float(r["gdppc"]) if r["gdppc"] else None)
          for r in csv.DictReader(open(os.path.join(repo, "data/derived/banking-pilot/bank-onsets.tsv")), delimiter="\t")]
onsets = [o for o in onsets if 1970 <= o[1] <= 2019]
covered = {r["iso3"] for r in csv.DictReader(open(os.path.join(repo, "data/derived/banking-pilot/bank-from.tsv")), delimiter="\t")}
region = {}
with open(os.path.join(repo, "data/ref/m49.csv"), encoding="utf-8-sig") as f:
    for r in csv.DictReader(f):
        region[r.get("alpha-3") or r.get("ISO-alpha3 Code")] = r.get("region") or r.get("Region Name") or "?"

gd = sorted(g for _, _, g in onsets if g is not None)
cut = [gd[len(gd) // 3], gd[2 * len(gd) // 3]]


def income(g):
    if g is None:
        return "unknown"
    return "low third" if g < cut[0] else ("middle third" if g < cut[1] else "top third")


by_iso = collections.defaultdict(list)
for d in iv:
    by_iso[d["iso3"]].append(d)


def window(iso, y):
    lo, hi = y * 12 - WINDOW, y * 12 + 11 + WINDOW
    return [d for d in by_iso.get(iso, []) if lo <= d["t"] <= hi]


print("Banking recognition pilot: Metrick-Schmelzing (Feb 2024 v2) against the banking catalogue, 1970-2019")
print(f"interventions parsed: {len(iv)} (of {len(rows)}); 1970-2019: {sum(1970 <= d['t'] // 12 <= 2019 for d in iv)}")
print(f"catalogue onsets 1970-2019: {len(onsets)}, year precision (stored at January); window: an intervention dated within {WINDOW} months of the onset year")
print(f"income thirds by Maddison GDP per head at the onset year (no income-group table on disk): cuts {cut[0]:.0f}, {cut[1]:.0f}")

print("\n1. Coverage of the catalogue's onsets")
match = []
for iso, y, g in onsets:
    w = window(iso, y)
    first = w[0] if w else None
    match.append((iso, y, g, first, w))


def share(sel, label):
    n = len(sel)
    k = sum(1 for m in sel if m[3])
    print(f"  {label:<26} {k:>4}/{n:<4} {k / n if n else 0:.0%}")
    return n, k


share(match, "all")
gate = []
for e in ["1970-89", "1990-2007", "2008-19"]:
    n, k = share([m for m in match if era(m[1]) == e], "era " + e)
    if e != "1970-89":
        gate.append(("era " + e, n, k))
for rg in sorted({region.get(m[0], "?") for m in match}):
    share([m for m in match if region.get(m[0], "?") == rg], "region " + rg)
for inc in ["low third", "middle third", "top third", "unknown"]:
    n, k = share([m for m in match if income(m[2]) == inc], "income " + inc)
    if n >= 10 and inc != "unknown":
        gate.append(("income " + inc, n, k))

# added after the first output (disclosed): NO/I rows, which by their code
# and their literature (the chronologies alone) look like crises with no
# intervention identified; not defined in Appendices A-B
real = [m for m in match if any(d["what"] != "NO/I" for d in m[4])]
print(f"  matched by an intervention other than NO/I: {len(real)}/{len(match)} {len(real) / len(match):.0%}")
for e in ["1970-89", "1990-2007", "2008-19"]:
    sel = [m for m in match if era(m[1]) == e]
    k = sum(1 for m in sel if any(d["what"] != "NO/I" for d in m[4]))
    print(f"    era {e}: {k}/{len(sel)} {k / len(sel):.0%}")
fr = [next(d for d in m[4] if d["what"] != "NO/I") for m in real]
print(f"  month precision of the first non-NO/I intervention: {sum(f['prec'] == 'month' for f in fr) / len(fr):.0%}")

# added after the first output (disclosed): the match rate at chance, each
# onset moved 10 years earlier and 10 years later within 1970-2019 where
# that year has no onset of the country within the window
pl = []
for iso, y, _ in onsets:
    for d in (-10, 10):
        yy = y + d
        if 1970 <= yy <= 2019 and not any(abs(yy - o) <= 3 for o in [o for i, o, _ in onsets if i == iso]):
            pl.append(bool(window(iso, yy)))
print(f"  placebo (added after the first output): onsets moved 10 years, {sum(pl)}/{len(pl)} {sum(pl) / len(pl):.0%} matched")

firsts = [m[3] for m in match if m[3]]
leads = [(m[3]["t"] - m[1] * 12) for m in match if m[3]]
print("\n  the first matched intervention")
print("  precision:", dict(collections.Counter(f["prec"] for f in firsts)))
mp = sum(f["prec"] == "month" for f in firsts) / len(firsts)
print(f"  month precision: {mp:.0%}")
q = sorted(leads)
print(f"  months from January of the onset year: min {q[0]}, quartiles {q[len(q) // 4]} / {q[len(q) // 2]} / {q[3 * len(q) // 4]}, max {q[-1]}")
print(f"  before the onset year: {sum(x < 0 for x in leads)}; in it: {sum(0 <= x < 12 for x in leads)}; after it: {sum(x >= 12 for x in leads)}")
ml = sorted(m[3]["t"] - m[1] * 12 for m in match if m[3] and m[3]["prec"] == "month")
print(f"  month-dated first interventions only ({len(ml)}): quartiles {ml[len(ml) // 4]} / {ml[len(ml) // 2]} / {ml[3 * len(ml) // 4]} months from January of the onset year")
print("  broad-based:", sum(f["broad"] for f in firsts), " ad hoc or other:", sum(not f["broad"] for f in firsts))
print("  by category:", dict(collections.Counter(g for f in firsts for g in f["groups"]).most_common()))
print("  by code:", dict(collections.Counter(f["what"] for f in firsts).most_common(12)))
print("  marked candidate by M-S (outside the canonical chronologies):", sum(f["candidate"] for f in firsts))
first_broad = [next((d for d in m[4] if d["broad"]), None) for m in match if m[3]]
print(f"  onsets with a broad-based intervention in the window: {sum(1 for x in first_broad if x)} of {len(firsts)}")

print("\n2. Interventions 1970-2019 outside the catalogue")
mod = [d for d in iv if 1970 <= d["t"] // 12 <= 2019]
ons = collections.defaultdict(list)
for iso, y, _ in onsets:
    ons[iso].append(y)
ons_all = collections.defaultdict(list)
for r in csv.DictReader(open(os.path.join(repo, "data/derived/banking-pilot/bank-onsets.tsv")), delimiter="\t"):
    ons_all[r["iso3"]].append(int(r["year"]))
outside = [d for d in mod if d["iso3"] in covered and not any(y * 12 - WINDOW <= d["t"] <= y * 12 + 11 + WINDOW for y in ons_all[d["iso3"]])]
uncovered = [d for d in mod if d["iso3"] not in covered]
print(f"  in countries the catalogue covers: {len(mod) - len(uncovered)}; of them outside every onset's window: {len(outside)} interventions, {len({d['code'] for d in outside})} crisis codes")
print(f"  in countries the catalogue does not cover: {len(uncovered)} ({len({d['iso3'] for d in uncovered})} codes: {' '.join(sorted({d['iso3'] for d in uncovered}))})")
print("  outside, by era:", dict(collections.Counter(era(d["t"] // 12) for d in outside)))
print("  outside, by region:", dict(collections.Counter(region.get(d["iso3"], "?") for d in outside)))
print("  outside, broad-based:", sum(d["broad"] for d in outside), "of", len(outside))
print("  outside, by category:", dict(collections.Counter(g for d in outside for g in d["groups"]).most_common()))
print("  outside, marked candidate by M-S:", sum(d["candidate"] for d in outside))
ob = {d["code"] for d in outside if d["broad"]}
print(f"  outside crisis codes with a broad-based intervention: {len(ob)}")

print("\n3. Negatives: see Appendix A; no claim of completeness, so no country-month negatives from absence")
years = collections.Counter(d["t"] // 12 for d in mod)
print("  interventions per decade:", {f"{d}s": sum(v for y, v in years.items() if y // 10 * 10 == d) for d in range(1970, 2020, 10)})
print(f"  countries with any intervention 1970-2019: {len({d['iso3'] for d in mod})}; catalogue countries: {len(covered)}")

print("\n4. Provenance")
nm = [n for n in narr if 1970 <= n["t"] // 12 <= 2019]
print(f"  narrative rows 1970-2019: {len(nm)}; with a literature entry: {sum(1 for n in nm if n['lit'])}")
found = [d for d in mod if (d["where"].strip().lower(), d["t"]) in lit]
print(f"  interventions 1970-2019 found in the narrative list by country name and month: {len(found)} of {len(mod)}")
strata = collections.defaultdict(list)
for m in match:
    if m[3]:
        strata[(era(m[1]), region.get(m[0], "?"))].append(m)
rnd = random.Random(1)
sample = []
keys = sorted(strata)
while len(sample) < 20 and any(strata[k] for k in keys):
    for k in keys:
        if strata[k] and len(sample) < 20:
            sample.append(strata[k].pop(rnd.randrange(len(strata[k]))))
print("  hand-check sample (20, stratified by era and region, seed 1): onset, first intervention, literature")
for iso, y, _, f, _ in sample:
    ref = "; ".join(sorted(set(lit.get((f["where"].strip().lower(), f["t"]), ["-"]))))
    print(f"  {iso} {y} | {f['when']} ({f['prec']}) {f['what']} {'broad' if f['broad'] else 'ad hoc/other'} | {ref[:110]}")

print("\nGate (registered): at least half of onsets matched in each era from 1990 and each income third with ten or more onsets; month precision >= 80%")
ok = True
for label, n, k in gate:
    p = k / n
    ok &= p >= 0.5
    print(f"  {label:<24} {p:.0%} {'meets' if p >= 0.5 else 'FAILS'}")
print(f"  month precision           {mp:.0%} {'meets' if mp >= 0.8 else 'FAILS'}")
ok &= mp >= 0.8
print("  quantitative conditions:", "met" if ok else "not met")
