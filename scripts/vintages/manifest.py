"""Write data/raw/vintages/MANIFEST.tsv: one row per downloaded vintage directory.
Columns: source, version, published (YYYY-MM; '?' unknown; '~' approximate), path, countries, years, files, notes.
Run from the repo root: python3 -I scripts/vintages/manifest.py"""
import csv, os

R = "data/raw/vintages"
E = [
    # source, version, published, path, countries, years, notes
    ("cow-nmc", "4.0", "2010-06", "cow-nmc/4.0", "215 (193 in 2007)", "1816-2007", "update concluded June 2010 per NMC docs; posting month unverified"),
    ("cow-nmc", "5.0", "2017-02", "cow-nmc/5.0", "217 (195 in 2012)", "1816-2012", "docs dated 2017-02-01"),
    ("cow-nmc", "7.0", "2026-06", "cow-nmc/7.0", "217 (195 in 2022)", "1816-2022", "COW news 2026-06-03; same layout as NMC-60-abridged.csv; revises pec 1990-2016"),
    ("pwt", "5.6", "~1995-01", "pwt/5.6", "152", "1950-1992", "appendix dated Dec 1994; month unverified; tidy uses rgdpch/rgdpl/ki/kapw analogs"),
    ("pwt", "6.1", "2002-10", "pwt/6.1", "168", "1950-2000", "GGDC citation Oct 2002"),
    ("pwt", "6.2", "2006-09", "pwt/6.2", "188", "1950-2004", "GGDC citation Sep 2006"),
    ("pwt", "6.3", "2009-08", "pwt/6.3", "189 (190 codes)", "1950-2007", "file is the 18 Nov 2009 revision"),
    ("pwt", "7.0", "2011-06", "pwt/7.0", "189 (190 codes)", "1950-2009", "file is the 3 Jun 2011 version"),
    ("pwt", "7.1", "2012-11", "pwt/7.1", "189 (190 codes)", "1950-2010", "file is the 30 Nov 2012 revision; released 3 Nov 2012"),
    ("pwt", "8.0", "2013-07", "pwt/8.0", "167", "1950-2011", "released 2 Jul 2013; file modified 17 Jul 2013"),
    ("pwt", "8.1", "2015-04", "pwt/8.1", "167", "1950-2011", "released 13 Apr 2015"),
    ("pwt", "9.0", "2016-06", "pwt/9.0", "182", "1950-2014", "no irr column (releases.tsv says 9.0 added irr; it was 9.1)"),
    ("pwt", "9.1", "2019-04", "pwt/9.1", "182", "1950-2017", "first version with irr"),
    ("pwt", "10.0", "2021-01", "pwt/10.0", "183", "1950-2019", "file is the June 2021 update (capital stocks recalculated); Jan 2021 original not offered"),
    ("pwt", "10.01", "2023-01", "pwt/10.01", "183", "1950-2019", "Dataverse doi:10.34894/QT5BCC; 11.0 already in data/raw/slow/pwt"),
    ("maddison", "HS 2003 regional (partial)", "~2003-08", "maddison/hs2003-regional", "57 Africa + 21 W.Eur/Offshoots/Japan", "1820/1950-2001", "Wayback; only 2 of the region files archived"),
    ("maddison", "HS horizontal 2004", "~2004-04", "maddison/hs2004-04", "163", "1-2002", "Wayback first capture 2004-04-20 (upper bound)"),
    ("maddison", "HS horizontal 2005 revision", "~2005-03", "maddison/hs2005", "163", "1-2002", "posted between 2004-05 and 2005-03; USA 1870s-80s revised"),
    ("maddison", "HS 1-2003 AD (2006)", "~2006-09", "maddison/hs2006-09", "162", "1-2003", "Wayback first capture 2006-09-23"),
    ("maddison", "HS 10-2006", "2006-10", "maddison/hs2006-10", "162", "1-2003", "month from file name; captured 2007-02"),
    ("maddison", "HS 03-2007", "2007-03", "maddison/hs2007-03", "162", "1-2003", "month from file name; captured 2007-09"),
    ("maddison", "HS 09-2008", "2008-09", "maddison/hs2008-09", "162", "1-2006", "month from file name; captured 2009-01"),
    ("maddison", "HS 03-2009", "2009-03", "maddison/hs2009-03", "161", "1-2006", "month from file name; captured 2009-10"),
    ("maddison", "HS 03-2009 silent revision", "?", "maddison/hs2009-03-rev", "161", "1-2006", "same name, Sweden revised; between 2009-10 and 2011-07"),
    ("maddison", "HS 02-2010 (final Maddison)", "2010-02", "maddison/hs2010-02", "161", "1-2008", "identical values to md2010; releases.tsv says 2010-12"),
    ("maddison", "Maddison Database 2010 (GGDC re-post)", "2010-02", "maddison/md2010", "161", "1-2008", "same content as hs2010-02"),
    ("maddison", "MPD 2013 launch", "2013-01", "maddison/mpd2013-first", "162", "1-2010", "Wayback 2013-02-24; gdppc only; releases.tsv says 2013-12"),
    ("maddison", "MPD 2013 current file", "~2013-11", "maddison/mpd2013", "162", "1-2010", "revised file (modified 2013-11-12); PRK and SGP early benchmarks changed"),
    ("maddison", "MPD 2018", "2018-01", "maddison/mpd2018", "169", "1-2016", "releases.tsv says 2018-12; gdppc=rgdpnapc, cgdppc extra"),
    ("maddison", "MPD 2020", "2020-11", "maddison/mpd2020", "169", "1-2018", "releases.tsv says 2020-12"),
    ("maddison", "MPD 2023", "2024-04", "../slow/maddison/mpd2023_web.xlsx", "169", "1-2022", "NOT downloaded (in repo); Dataverse release 2024-04-26; releases.tsv says 2024-12"),
    ("maddison", "coverage lists", "-", "maddison/coverage-lists", "16 (Maddison 1982)", "-", "1982 list via De Long NBER w2419 p.18; 1989 and 1995 lists not found"),
    ("maddison", "Update_K_tables (archived)", "~2004-04", "maddison/monitoring1995", "3", "1820-1998", "growth accounts USA/UK/JPN; not the 1995 dataset"),
    ("laeven-valencia", "WP/08/224", "2008-10", "laeven-valencia/2008-wp08224", "101", "1970-2007", "124 onsets; no borderline class"),
    ("laeven-valencia", "WP/10/146", "2010-06", "laeven-valencia/2010-wp10146", "114", "1970-2009", "144 onsets, 15 borderline"),
    ("laeven-valencia", "WP/12/163", "2012-06", "laeven-valencia/2012-wp12163", "116", "1970-2011", "147 onsets, 13 borderline; xlsx"),
    ("laeven-valencia", "IMF Economic Review 2013", "-", "-", "-", "-", "SKIPPED: journal article, not open"),
    ("laeven-valencia", "WP/18/206", "2018-09", "laeven-valencia/2018-wp18206", "118", "1970-2017", "151 onsets, 10 borderline; xlsx; matches repo lv2018 except repo has no borderline flag"),
    ("vdem", "v6-v8", "-", "-", "-", "-", "SKIPPED: v-dem.net archive requires email form; not in vdemdata git history"),
    ("vdem", "v9 (inferred)", "~2019", "vdem/v9-2019upload", "202 (179 in 2018)", "1789-2018", "vdemdata first commit 2019-11-28; version inferred from coverage"),
    ("vdem", "v10", "2020-03", "vdem/v10", "202 (179 in 2019)", "1789-2019", "vdemdata tag V10 commit date"),
    ("vdem", "v11", "2021-03", "vdem/v11", "202 (179 in 2020)", "1789-2020", "commit date"),
    ("vdem", "v11.1", "2021-04", "vdem/v11.1", "202 (179 in 2020)", "1789-2020", "commit date"),
    ("vdem", "v12", "2022-03", "vdem/v12", "202 (179 in 2021)", "1789-2021", "commit date"),
    ("vdem", "v13", "2023-03", "vdem/v13", "202 (179 in 2022)", "1789-2022", "commit date"),
    ("vdem", "v14", "2024-03", "vdem/v14", "202 (179 in 2023)", "1789-2023", "commit date"),
    ("vdem", "v15", "2025-03", "vdem/v15", "202 (179 in 2024)", "1789-2024", "commit date; v16 in repo"),
]
ucdp = {"3-2005": "~2005-09", "4-2006": "~2006-09", "4-2007": "~2007-09", "4-2008": "~2008-08", "4-2009": "~2009-06",
        "4-2010": "~2010-07", "4-2011": "~2011-06", "4-2012": "~2012-06", "4-2013": "~2013-06", "4a-2014": "~2014-12",
        "4-2015": "?", "4-2016": "~2016-09", "171": "~2017-06", "172": "~2018-01", "181": "~2018-04", "191": "~2019-10",
        "201": "~2020-06", "211": "~2021-05", "221": "~2022-06", "231": "~2023-05", "241": "~2024-05", "251": "~2025-06",
        "261": "~2026-06"}
for v, p in ucdp.items():
    d = os.path.join(R, "ucdp-acd", v)
    rows = list(csv.DictReader(open(os.path.join(d, "onsets.tsv")), delimiter="\t"))
    ys = [int(float(r["first_year"])) for r in rows] + [int(float(r["last_year"])) for r in rows]
    E.append(("ucdp-acd", v, p, f"ucdp-acd/{v}", f"{len(rows)} conflicts", f"{min(ys)}-{max(ys)}",
              "month = codebook PDF creation date (approximate)" if p != "?" else "codebook PDF 404; date unknown"))
wd = os.path.join(R, "wdi")
if os.path.exists(os.path.join(wd, "fetch-log.tsv")):
    log = list(csv.DictReader(open(os.path.join(wd, "fetch-log.tsv")), delimiter="\t"))
    ser = sorted({r["series"] for r in log})
    E.append(("wdi-archives", f"{len({r['edition'] for r in log})} editions 1989-04..2026-11", "per edition", "wdi",
              "286 codes (economies + aggregates)", "1960-2025", f"series {', '.join(ser)}; first-published.tsv; values before the 2002 editions are left-censored"))

with open(os.path.join(R, "MANIFEST.tsv"), "w", newline="") as f:
    w = csv.writer(f, delimiter="\t", lineterminator="\n")
    w.writerow(["source", "version", "published", "path", "countries", "years", "files", "notes"])
    for s, v, p, path, c, y, n in E:
        full = os.path.normpath(os.path.join(R, path)) if path != "-" else None
        if full and os.path.isdir(full):
            files = ";".join(sorted(x for x in os.listdir(full) if not x.startswith(".")))
            if len(files) > 300:
                files = f"{sum(len(fs) for _, _, fs in os.walk(full))} files (see SOURCE.txt)"
        elif full and os.path.exists(full):
            files = os.path.basename(full)
        else:
            files = "-"
        w.writerow([s, v, p, path, c, y, files, n])
print(len(E), "rows")
