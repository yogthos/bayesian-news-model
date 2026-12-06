#!/usr/bin/env bash
# Normalize one source's raw files on N processes: scripts/ingest.sh gdelt 3
# Fails when any worker fails (a bare `wait` returns 0 whatever they did).
set -uo pipefail
cd "$(dirname "$0")/.."
n="${2:-3}"
cmd="${INGEST_CMD:-jolt -A:tools -M -m bnm.ingest}"
pids=()
for ((i = 0; i < n; i++)); do
  nohup bash -c "$cmd \"\$@\"" x "$1" "$i" "$n" >> "data/ingest-$1-$i.log" 2>&1 &
  pids+=($!)
done
bad=0
for p in "${pids[@]}"; do wait "$p" || bad=$((bad + 1)); done
if ((bad)); then echo "ingest $1: $bad of $n workers failed" | tee -a "data/ingest-$1-0.log" >&2; exit 1; fi
echo "ingest $1 done" >> "data/ingest-$1-0.log"
