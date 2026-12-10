#!/bin/sh
# Builds the open base's next GDELT edition for MONTH in a new workspace,
# from a complete snapshot of the month's daily exports, without writing to
# the previous edition's data:
#
#   tools/gdelt-month.sh MONTH SNAPSHOTS PREV-DATA PREV-BINS WORKSPACE [THROUGH]
#
#   MONTH      yyyy-mm, complete in SNAPSHOTS (bnm.gdelt-snapshot files)
#   PREV-DATA  the previous edition's data directory, only read
#   PREV-BINS  the previous bins generation, only read
#   WORKSPACE  made here; must not exist
#   THROUGH    the last day held (yyyymmdd), the month's last day by default
#
# The workspace's data links every entry of PREV-DATA except what this
# rebuilds: raw/gdelt (the month's snapshot copies), norm/gdelt (the
# previous files less the month's days and any after THROUGH, then the
# month's, ingested here), bins, raw/slow/politics/gdelt.tsv, slow and
# derived/open. Then: ingest, bins-extend, the politics port, the slow
# merge, every open builder and the overlay, at WORKSPACE/overlay.
set -eu
[ $# -ge 5 ] || { sed -n 2,18p "$0"; exit 2; }
MONTH=$1 SNAP=$2 PREV=$3 PREV_BINS=$4 W=$5
CODE=$(cd "$(dirname "$0")/.." && pwd -P)
ym=$(echo "$MONTH" | tr -d -)
cd "$CODE"
THROUGH=${6:-$(jolt -e "(require '[bnm.gdelt-snapshot :as gs]) (println (last (gs/month-days \"$MONTH\")))" 2>/dev/null)}
log() { echo "$(date '+%T') $*"; }
[ ! -e "$W" ] || { log "$W exists"; exit 2; }

# a real directory holding a link to each entry of SRC
realize() { mkdir -p "$1"; for e in "$2"/* "$2"/.[!.]*; do [ -e "$e" ] || [ -L "$e" ] || continue; ln -s "$e" "$1/$(basename "$e")"; done; }
unlink_in() { [ -L "$1" ] && rm "$1"; }

mkdir -p "$W"
jolt -M -m bnm.gdelt-snapshot files "$SNAP" "$MONTH" > "$W/days.tsv" 2> "$W/snapshot-status.edn" \
  || { log "$MONTH is not complete in $SNAP:"; cat "$W/snapshot-status.edn"; exit 3; }
log "code $(git -C "$CODE" rev-parse HEAD); $MONTH complete, $(wc -l < "$W/days.tsv" | tr -d ' ') days; through $THROUGH"
for f in deps.edn src tools resources docs .jolt; do [ -e "$CODE/$f" ] && ln -s "$CODE/$f" "$W/$f"; done

D=$W/data
realize "$D" "$PREV"
for sub in raw norm bins slow derived; do unlink_in "$D/$sub"; done
realize "$D/raw" "$PREV/raw"; unlink_in "$D/raw/gdelt"; mkdir "$D/raw/gdelt"
cut -f2 "$W/days.tsv" | while read -r p; do ln -s "$p" "$D/raw/gdelt/"; done
unlink_in "$D/raw/slow"; realize "$D/raw/slow" "$PREV/raw/slow"
unlink_in "$D/raw/slow/politics"; realize "$D/raw/slow/politics" "$PREV/raw/slow/politics"; unlink_in "$D/raw/slow/politics/gdelt.tsv"
realize "$D/norm" "$PREV/norm"; unlink_in "$D/norm/gdelt"; mkdir "$D/norm/gdelt"
for f in "$PREV/norm/gdelt"/*.tsv; do
  b=$(basename "$f"); d=$(echo "$b" | sed -n 's/^\([0-9]\{8\}\)\..*/\1/p')
  case "$b" in unknown-*) continue;; esac
  if [ -n "$d" ]; then
    case "$d" in "$ym"*) continue;; esac
    [ "$d" -le "$THROUGH" ] || continue
  fi
  ln -s "$f" "$D/norm/gdelt/$b"
done
realize "$D/bins" "$PREV/bins"; unlink_in "$D/bins/gdelt.tsv"
mkdir -p "$D/slow" "$D/tmp"
realize "$D/derived" "$PREV/derived"; unlink_in "$D/derived/open"; mkdir "$D/derived/open"

cd "$W"
run() { name=$1; shift; log "$name"; /usr/bin/time -l "$@" > "$W/logs/$name.txt" 2>&1 || { log "$name failed"; tail -5 "$W/logs/$name.txt"; exit 4; }
        grep -E "real|maximum resident" "$W/logs/$name.txt" | tr -s ' ' | tr '\n' ' '; echo; }
mkdir -p logs build gens
run ingest jolt -A:tools -M -m bnm.ingest gdelt
run bins-extend jolt -A:tools -M -m bnm.bins-extend "$PREV_BINS" data/norm/gdelt "${ym}01" gens
G=$(ls gens/*.tsv); ln "$G" data/bins/gdelt.tsv
run monthly jolt -A:tools -M -m bnm.gdelt-politics-tool monthly data/bins/gdelt.tsv build "$THROUGH"
cp build/gdelt.tsv data/raw/slow/politics/gdelt.tsv
run slow-port jolt -A:tools -M -m bnm.gdelt-politics-tool slow build/gdelt.tsv data/ref/countryInfo.txt build
run slow-merge jolt -A:tools -M -m bnm.gdelt-slow-merge "$PREV/slow" build data/slow
for f in "$PREV/slow"/*; do b=$(basename "$f"); [ -e "data/slow/$b" ] || ln -s "$f" "data/slow/$b"; done
run open-slow jolt -A:tools -M -m bnm.open-slow-tool
for m in open-econ-tool open-fast open-global open-political; do run $m jolt -A:tools -M -m bnm.$m; done
run rer-annual jolt -A:tools -M -m bnm.rer-annual data/derived/open/series.tsv data/derived/open/rer-annual.tsv
run overlay jolt -A:tools -M -m bnm.open-overlay "$W/overlay"
log "done: $W/overlay, bins $(basename "$G" .tsv)"
