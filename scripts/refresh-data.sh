#!/usr/bin/env bash
# The data refresh (docs/FEEDS.md, principle 14); this one for 2027-Q1 (docs/CALIBRATION.md,
# registered 2 December 2026). Phases run one at a time, all with the same REFRESH_ID
# (the refresh's first day, which names its backup and logs):
#   REFRESH_ID=2027-01-25 scripts/refresh-data.sh backup | slow | ucdp | gdelt | market | fast | normalize | derive | hashes
set -euo pipefail
: "${REFRESH_ID:?set REFRESH_ID to the first day of the refresh, YYYY-MM-DD}"
# the checkout this script belongs to, found before the frozen copy loses the path
export REFRESH_ROOT="${REFRESH_ROOT:-$(cd "$(dirname "$0")/.." && pwd)}"
# bash reads a script as it runs, so an edit mid-phase corrupts the run (2 December 2026):
# every phase runs from a frozen copy.
if [[ -z "${REFRESH_FROZEN:-}" ]]; then
  F=$(mktemp -t refresh-data); cp "$0" "$F"
  REFRESH_FROZEN=1 exec bash "$F" "$@"
fi
# a refresh changes data only: code paths the ledger pins must be untouched
code_clean() {
  local d; d=$(git status --porcelain -- src resources tools test deps.edn)
  [[ -z "$d" ]] || { echo "refresh changed code paths the ledger pins:"; echo "$d"; exit 1; }
}
cd "$REFRESH_ROOT"
B=data/backup/pre-refresh-$REFRESH_ID
LOG=data/runs/logs/refresh-$REFRESH_ID
SLOW=(fred worldbank bis oecd imf owid jodi faostat nyfed epu climate openalex market gscpi gpr)
DERIVED=(global-monthly.tsv rer-annual.tsv onset-history.tsv econ-events.csv econ-coverage.csv lattice-annual.csv lattice-quarterly.csv banking-series.tsv political-annual.csv political-long.csv political-states.csv)

case "$1" in
  backup)
    test ! -e "$B" || { echo "$B exists"; exit 1; }
    mkdir -p "$B/raw-slow" "$B/derived" "$B/raw"
    for s in "${SLOW[@]}" ucdp; do [ -e "data/raw/slow/$s" ] && cp -a "data/raw/slow/$s" "$B/raw-slow/"; done
    cp -a data/slow "$B/slow"
    cp -a data/fast "$B/fast"
    for f in "${DERIVED[@]}"; do cp -a "data/derived/$f" "$B/derived/"; done
    for d in fast-fx fast-pinksheet fast-spreads fast-portwatch; do cp -a "data/raw/$d" "$B/raw/"; done
    mkdir -p "$B/runs"   # the known runs the refresh rebuilds (the base reads r10-avail-clip)
    for r in r10-avail r10-avail-clip; do [ -e "data/runs/$r" ] && cp -a "data/runs/$r" "$B/runs/"; done
    du -sh "$B" ;;
  slow)
    # every group runs; the phase fails, naming each failed download and each
    # group that exited non-zero for any other reason (a conversion, a tool missing)
    export FETCH_FAILED; FETCH_FAILED=$(mktemp -t fetch-failed)
    GROUPS_FAILED=$(mktemp -t groups-failed)
    for s in fred worldbank bis oecd imf owid jodi faostat nyfed epu shocks climate openalex market; do
      FORCE=1 scripts/fetch-slow.sh "$s" || echo "$s" >> "$GROUPS_FAILED"
    done 2>&1 | tee "$LOG-fetch-slow.txt"
    source scripts/lib-fetch.sh
    rc=0; ( fetch_report ) || rc=1
    if [ -s "$GROUPS_FAILED" ]; then echo "fetch groups that failed: $(tr '\n' ' ' < "$GROUPS_FAILED")" >&2; rc=1; fi
    exit $rc ;;
  ucdp)
    cp data/raw/vintages/ucdp-acd/261/ucdp-prio-acd-261-csv.zip data/raw/slow/ucdp/acd.zip
    unzip -l data/raw/slow/ucdp/acd.zip ;;
  gdelt)
    # new daily files only (fetch-data.sh skips those on disk), then bins and the monthly table
    cp -a data/raw/slow/politics "$B/raw-slow/" 2>/dev/null || true
    test -e "$B/bins-gdelt.tsv" || cp -a data/bins/gdelt.tsv "$B/bins-gdelt.tsv"
    # xargs exits non-zero when any listed file fails; what matters is that no recent day is missing
    { scripts/fetch-data.sh gdelt 2>&1 || true; } | tail -3
    python3 -I -c "import datetime as d, os, sys
t = d.date.today(); m = [str(t - d.timedelta(k)) for k in range(2, 60) if not os.path.exists('data/raw/gdelt/%s.export.CSV.zip' % (t - d.timedelta(k)).strftime('%Y%m%d'))]
sys.exit('missing GDELT days: ' + ' '.join(m)) if m else print('GDELT: no day missing in the last 60')"
    scripts/ingest.sh gdelt 3
    jolt -A:tools -M -m bnm.bins gdelt 2>&1 | grep -v WARNING | tail -3
    python3 -I scripts/politics-monthly.py gdelt
    tail -1 data/raw/slow/politics/gdelt.tsv ;;
  market)
    # the market layer's daily series (scripts/market-daily-series.txt) into a new dated directory
    M=data/raw/fetch-$(date +%Y-%m-%d)/market-daily/fred
    test ! -e "$M" || { echo "$M exists"; exit 1; }
    mkdir -p "$M"; bad=""
    while read -r i; do
      [[ -z "$i" || "$i" == \#* ]] && continue
      curl -sfL --max-time 60 -o "$M/$i.csv" "${MARKET_URL:-https://fred.stlouisfed.org/graph/fredgraph.csv?id=}$i" \
        && head -1 "$M/$i.csv" | grep -q "observation_date,$i" || { rm -f "$M/$i.csv"; bad="$bad $i"; }
      sleep "${MARKET_SLEEP:-0.4}"
    done < scripts/market-daily-series.txt
    { echo "FRED daily equity series for the market layer (bnm-cfx); ids in scripts/market-daily-series.txt"
      echo "URL: https://fred.stlouisfed.org/graph/fredgraph.csv?id=<series>"
      echo "Downloaded: $(date +%Y-%m-%d)"; echo "Missing:$bad"
      echo "Untrusted download: read as data only (python3 -I)."; echo "sha256:"
      (cd "$M" && shasum -a 256 *.csv); } > "$M/SOURCE.txt"
    echo "$(ls "$M" | grep -c csv) series; missing:$bad"
    [[ -z "$bad" ]] || { echo "market: missing series, refresh incomplete:$bad" >&2; exit 1; } ;;
  fast)
    # the fast layer's feeds (docs/FEEDS.md): each into a new dated directory with a SOURCE.txt;
    # put in place of data/raw/fast-* (the old copies are in the backup) only when every file came
    D=data/raw/fetch-$(date +%Y-%m-%d)
    for f in fast-pinksheet fast-fx fast-spreads; do test ! -e "$D/$f" || { echo "$D/$f exists"; exit 1; }; done
    mkdir -p "$D/fast-pinksheet" "$D/fast-fx" "$D/fast-spreads"; bad=""
    PINK="${PINK_URL:-https://thedocs.worldbank.org/en/doc/74e8be41ceb20fa0da750cda2f6b9e4e-0050012026/related/CMO-Historical-Data-Monthly.xlsx}"
    XRU="${XRU_URL:-https://data.bis.org/static/bulk/WS_XRU_csv_flat.zip}"
    curl -sfL --max-time 300 -o "$D/fast-pinksheet/CMO-Historical-Data-Monthly.xlsx" "$PINK" || bad="$bad pinksheet"
    curl -sfL --max-time 600 -o "$D/fast-fx/WS_XRU_csv_flat.zip" "$XRU" || bad="$bad xru"
    while read -r i; do
      [[ -z "$i" || "$i" == \#* ]] && continue
      curl -sfL --max-time 60 -o "$D/fast-spreads/$i.csv" "${SPREADS_URL:-https://fred.stlouisfed.org/graph/fredgraph.csv?id=}$i" \
        && head -1 "$D/fast-spreads/$i.csv" | grep -q "observation_date,$i" || { rm -f "$D/fast-spreads/$i.csv"; bad="$bad $i"; }
      sleep "${MARKET_SLEEP:-0.4}"
    done < scripts/fast-spreads-series.txt
    for f in fast-pinksheet fast-fx fast-spreads; do
      { echo "Fast layer feed $f (docs/FEEDS.md); refresh $REFRESH_ID"
        case $f in fast-pinksheet) echo "URL: $PINK";; fast-fx) echo "URL: $XRU";;
          *) echo "URL: https://fred.stlouisfed.org/graph/fredgraph.csv?id=<series> (scripts/fast-spreads-series.txt)";; esac
        echo "Downloaded: $(date +%Y-%m-%d)"; echo "Missing:$bad"
        echo "Untrusted download: read as data only (python3 -I)."; echo "sha256:"
        (cd "$D/$f" && shasum -a 256 $(ls | grep -v SOURCE.txt)); } > "$D/$f/SOURCE.txt"
    done
    [[ -z "$bad" ]] || { echo "fast: missing, nothing replaced:$bad" >&2; exit 1; }
    for f in fast-pinksheet fast-fx fast-spreads; do cp -a "$D/$f/." "data/raw/$f/"; done
    ${PORTWATCH_CMD:-python3 -I scripts/fast-data.py portwatch} 2>&1 | tail -3 ;;
  normalize)
    python3 -I scripts/slow-normalize.py 2>&1 | tail -30
    uv run --no-project --with openpyxl python -I scripts/fast-data.py build 2>&1 | tail -10 ;;
  derive)
    python3 -I scripts/global-monthly.py > data/derived/global-monthly.tsv
    python3 -I scripts/rer-annual.py data/slow/series.tsv > data/derived/rer-annual.tsv
    python3 -I scripts/onset-history.py > data/derived/onset-history.tsv
    jolt -A:tools -M -m bnm.economic-events
    PY="uv run --no-project --with pandas --with openpyxl --with pyreadstat --with xlrd python -I"
    $PY scripts/episodes.py data/derived/episodes-refresh-$REFRESH_ID   # not resources/: a code path the ledger pins
    $PY scripts/lattice-data.py
    python3 -I scripts/banking-series.py data/raw/slow/worldbank-banks data/raw/wdi-archives-banks > data/derived/banking-series.tsv
    $PY scripts/political-long.py
    python3 -I scripts/check-feeds.py
    code_clean ;;
  hashes)
    code_clean
    jolt -A:tools -M -e "(require '[bnm.ledger :as lg]) (let [m (lg/read-manifest \"2026-Q4-r5\") now (lg/hashes lg/inputs)] (doseq [[f h] (sort now) :when (not= h (get (:inputs m) f))] (println \"changed\" f)) (println (count (remove (fn [[f h]] (= h (get (:inputs m) f))) now)) \"of\" (count now) \"inputs changed\"))" ;;
  *) echo "unknown phase $1"; exit 1 ;;
esac
