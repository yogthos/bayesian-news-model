#!/usr/bin/env bash
# Tests for the refresh's failure handling (code review of 2 December 2026):
#   bash scripts/refresh-test.sh
# Each test builds a small fake checkout in a temporary directory; nothing touches
# the real data and nothing goes to the network (file:// URLs only).
set -uo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
T=$(mktemp -d -t refresh-test)
trap 'rm -rf "$T"' EXIT
fails=0
ok() { echo "ok   $1"; }
no() { echo "FAIL $1"; fails=$((fails + 1)); }

fake_root() { # dir: a checkout with the scripts and a minimal data tree
  local r="$1"
  mkdir -p "$r/scripts" "$r/data/slow" "$r/data/fast" "$r/data/derived" "$r/data/runs/r10-avail" "$r/data/runs/r10-avail-clip" "$r/data/runs/logs"
  cp "$HERE"/refresh-data.sh "$HERE"/ingest.sh "$HERE"/lib-fetch.sh "$r/scripts/"
  echo x > "$r/data/slow/series.tsv"; echo x > "$r/data/fast/series.tsv"
  echo x > "$r/data/runs/r10-avail/preds.tsv"; echo x > "$r/data/runs/r10-avail-clip/preds.tsv"
  for f in global-monthly.tsv rer-annual.tsv onset-history.tsv econ-events.csv econ-coverage.csv lattice-annual.csv \
           lattice-quarterly.csv banking-series.tsv political-annual.csv political-long.csv political-states.csv; do
    echo x > "$r/data/derived/$f"
  done
  for d in fast-fx fast-pinksheet fast-spreads fast-portwatch; do mkdir -p "$r/data/raw/$d"; done
  mkdir -p "$r/data/raw/slow/fred"; echo x > "$r/data/raw/slow/fred/a.csv"
}

# 1. a failed download fails `get`'s caller once the group ends, and names the URL
source "$HERE/lib-fetch.sh"
FETCH_FAILED=$(mktemp "$T/failed.XXXX")
get "file://$T/nowhere.csv" "$T/out/a.csv" 2>/dev/null
if [[ $? -eq 0 && -s "$FETCH_FAILED" ]] && grep -q nowhere "$FETCH_FAILED"; then ok "get records a failed download"; else no "get records a failed download"; fi
echo hi > "$T/there.csv"; : > "$FETCH_FAILED"
get "file://$T/there.csv" "$T/out/b.csv" >/dev/null 2>&1
if [[ -s "$T/out/b.csv" && ! -s "$FETCH_FAILED" ]]; then ok "get fetches"; else no "get fetches"; fi
( fetch_report ) >/dev/null 2>&1 && ok "fetch_report passes with no failure" || no "fetch_report passes with no failure"
echo "file://x" > "$FETCH_FAILED"
( fetch_report ) >/dev/null 2>&1 && no "fetch_report fails on a failure" || ok "fetch_report fails on a failure"

# 2. backups: named by REFRESH_ID, a second refresh gets its own, the known run included,
#    and the script works on the checkout it lives in, whatever the working directory
R="$T/root"; fake_root "$R"
(cd "$T" && REFRESH_ID=2026-12-02 bash "$R/scripts/refresh-data.sh" backup >/dev/null 2>&1) \
  && [[ -e "$R/data/backup/pre-refresh-2026-12-02/runs/r10-avail/preds.tsv" ]] \
  && [[ -e "$R/data/backup/pre-refresh-2026-12-02/runs/r10-avail-clip/preds.tsv" ]] \
  && ok "backup in its own checkout, with the known runs" || no "backup in its own checkout, with the known runs"
(cd "$T" && REFRESH_ID=2027-01-25 bash "$R/scripts/refresh-data.sh" backup >/dev/null 2>&1) \
  && [[ -d "$R/data/backup/pre-refresh-2027-01-25" ]] && ok "a repeat refresh backs up again" || no "a repeat refresh backs up again"
(cd "$T" && REFRESH_ID=2027-01-25 bash "$R/scripts/refresh-data.sh" backup >/dev/null 2>&1) \
  && no "the same refresh does not overwrite its backup" || ok "the same refresh does not overwrite its backup"
(cd "$T" && env -u REFRESH_ID bash "$R/scripts/refresh-data.sh" backup >/dev/null 2>&1) \
  && no "a phase needs REFRESH_ID" || ok "a phase needs REFRESH_ID"

# 3. ingest fails when any worker fails
R2="$T/root2"; fake_root "$R2"
(INGEST_CMD="bash -c 'exit \$((\$2 == 1))' x" bash "$R2/scripts/ingest.sh" gdelt 3 2>/dev/null) \
  && no "ingest fails when a worker fails" || ok "ingest fails when a worker fails"
(INGEST_CMD="true" bash "$R2/scripts/ingest.sh" gdelt 3 2>/dev/null) \
  && ok "ingest passes when every worker passes" || no "ingest passes when every worker passes"

# 4. the market phase fails on a missing series, after writing its SOURCE.txt
R3="$T/root3"; fake_root "$R3"
mkdir -p "$T/fred"; printf 'observation_date,AAA\n2026-01-02,1\n' > "$T/fred/AAA"
printf 'AAA\nBBB\n' > "$R3/scripts/market-daily-series.txt"
(cd "$T" && REFRESH_ID=t MARKET_URL="file://$T/fred/" MARKET_SLEEP=0 bash "$R3/scripts/refresh-data.sh" market >/dev/null 2>&1) \
  && no "market fails on a missing series" || ok "market fails on a missing series"
grep -q 'Missing: BBB' "$R3"/data/raw/fetch-*/market-daily/fred/SOURCE.txt 2>/dev/null \
  && ok "market names the missing series" || no "market names the missing series"

# 5. the slow phase fails when a fetch group aborts without recording a URL
#    (second review: a conversion failure after the download passed)
R4="$T/root4"; fake_root "$R4"
printf '#!/usr/bin/env bash\n[ "$1" = oecd ] && exit 1; exit 0\n' > "$R4/scripts/fetch-slow.sh"; chmod +x "$R4/scripts/fetch-slow.sh"
out=$(cd "$T" && REFRESH_ID=s bash "$R4/scripts/refresh-data.sh" slow 2>&1)
[[ $? -ne 0 ]] && ok "slow fails when a group aborts" || no "slow fails when a group aborts"
grep -q 'oecd' <<<"$out" && ok "slow names the group that aborted" || no "slow names the group that aborted"
printf '#!/usr/bin/env bash\nexit 0\n' > "$R4/scripts/fetch-slow.sh"
(cd "$T" && REFRESH_ID=s2 bash "$R4/scripts/refresh-data.sh" slow >/dev/null 2>&1) \
  && ok "slow passes when every group passes" || no "slow passes when every group passes"

# 6. the fast phase fetches each fast feed into a dated directory with a SOURCE.txt,
#    and puts it in place only when every file came
R5="$T/root5"; fake_root "$R5"; mkdir -p "$T/fast"
printf 'GS10\nIRLTLT01USM156N\n' > "$R5/scripts/fast-spreads-series.txt"
for i in GS10 IRLTLT01USM156N; do printf "observation_date,$i\n2026-10-01,4\n" > "$T/fast/$i"; done
echo xlsx > "$T/fast/pink.xlsx"; echo zip > "$T/fast/xru.zip"
fenv() { echo "REFRESH_ID=f PINK_URL=file://$T/fast/pink.xlsx XRU_URL=file://$T/fast/xru.zip SPREADS_URL=file://$T/fast/ MARKET_SLEEP=0 PORTWATCH_CMD=true"; }
(cd "$T" && env $(fenv) bash "$R5/scripts/refresh-data.sh" fast >/dev/null 2>&1) \
  && ok "fast passes when every file comes" || no "fast passes when every file comes"
grep -q xlsx "$R5/data/raw/fast-pinksheet/CMO-Historical-Data-Monthly.xlsx" 2>/dev/null && [[ -s "$R5/data/raw/fast-spreads/GS10.csv" ]] \
  && grep -q sha256 "$R5"/data/raw/fetch-*/fast-fx/SOURCE.txt 2>/dev/null \
  && ok "fast puts the files in place, with SOURCE.txt" || no "fast puts the files in place, with SOURCE.txt"
R6="$T/root6"; fake_root "$R6"; printf 'GS10\nIRLTLT01XXM156N\n' > "$R6/scripts/fast-spreads-series.txt"
echo old > "$R6/data/raw/fast-spreads/GS10.csv"
(cd "$T" && env $(fenv) bash "$R6/scripts/refresh-data.sh" fast >/dev/null 2>&1) \
  && no "fast fails on a missing series" || ok "fast fails on a missing series"
grep -q old "$R6/data/raw/fast-spreads/GS10.csv" && ok "a failed fast phase replaces nothing" || no "a failed fast phase replaces nothing"

# 7. the real yield list holds FRED ids only (3 December: a SOURCE.txt line failed the phase)
grep -qvE '^[A-Z0-9]+$' "$HERE/fast-spreads-series.txt" && no "the yield list holds ids only" || ok "the yield list holds ids only"

echo "$fails failed"
exit $((fails > 0))
