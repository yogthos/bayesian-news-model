"""Fetch WDI Database Archives (World Bank API source 57): every edition, all data years, for the given series.
Each response is reduced to OUT/<series>/<edition>.tsv.gz (iso3, year, value: non-null values only) and the raw
response's sha256 and row counts are logged to OUT/fetch-log.tsv; the raw JSON is not kept (about 3 MB a call).
Resumable: editions already written are skipped. Sleeps between calls.

Usage: python3 -I wdi_fetch.py OUT SERIES...   (standard library only; needs OUT/versions.json)
"""
import gzip, hashlib, json, os, sys, time, urllib.request

out, series = sys.argv[1], sys.argv[2:]
vs = [v["id"] for v in json.load(open(os.path.join(out, "versions.json")))["source"][0]["concept"][0]["variable"]]
log = os.path.join(out, "fetch-log.tsv")
if not os.path.exists(log):
    open(log, "w").write("series\tedition\turl\tsha256_raw\trows_total\trows_nonnull\tretrieved_utc\n")
UA = {"User-Agent": "research-data-retrieval (python urllib)"}

for s in series:
    os.makedirs(os.path.join(out, s), exist_ok=True)
    for v in vs:
        path = os.path.join(out, s, v + ".tsv.gz")
        if os.path.exists(path):
            continue
        url = f"https://api.worldbank.org/v2/sources/57/country/all/series/{s}/version/{v}/time/all?format=json&per_page=30000"
        body = None
        for attempt in range(4):
            try:
                with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=180) as r:
                    body = r.read()
                d = json.loads(body)
                break
            except Exception as e:
                print("retry", s, v, attempt, e, file=sys.stderr, flush=True)
                body = None
                time.sleep(10 * (attempt + 1))
        if body is None:
            print("FAILED", s, v, flush=True)
            continue
        rows = []
        total = 0
        if isinstance(d, dict) and "source" in d:
            data, total = d["source"]["data"], d.get("total", 0)
            if d.get("pages", 1) > 1:
                print("WARNING more than one page", s, v, flush=True)
        elif isinstance(d, list) and d and isinstance(d[0], dict) and "source" in d[0]:
            data, total = d[0]["source"]["data"], d[0].get("total", 0)
            if d[0].get("pages", 1) > 1:
                print("WARNING more than one page", s, v, flush=True)
        else:
            data = []
        for r in data:
            var = {x["concept"]: x["id"] for x in r["variable"]}
            if r.get("value") is None:
                continue
            rows.append((var["Country"], var["Time"].replace("YR", ""), r["value"]))
        with gzip.open(path, "wt") as f:
            f.write("iso3\tyear\tvalue\n")
            for c, y, x in rows:
                f.write(f"{c}\t{y}\t{x!r}\n")
        with open(log, "a") as f:
            f.write(f"{s}\t{v}\t{url}\t{hashlib.sha256(body).hexdigest()}\t{total}\t{len(rows)}\t"
                    f"{time.strftime('%Y-%m-%dT%H:%M:%SZ', time.gmtime())}\n")
        print(s, v, total, len(rows), flush=True)
        time.sleep(1.0)
