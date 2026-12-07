#!/usr/bin/env bash
# lib-fetch.sh's get: a pinned edition is fetched only when the source still
# serves it; a source that now serves another edition under the same URL
# fails the run and leaves the held file as it was.
set -uo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
T="$(mktemp -d)"; trap 'rm -rf "$T"' EXIT
export FETCH_FAILED="$T/failed"
source "$ROOT/scripts/lib-fetch.sh"
fail=0; check() { if eval "$2"; then echo "ok   $1"; else echo "FAIL $1"; fail=1; fi; }

printf 'edition 1' > "$T/src"
want=$(shasum -a 256 "$T/src" | cut -d' ' -f1)
get "file://$T/src" "$T/held" "$want" > /dev/null 2>&1
check "the pinned edition is fetched" '[[ "$(cat "$T/held")" == "edition 1" ]] && [[ ! -s "$FETCH_FAILED" ]]'

printf 'edition 2' > "$T/src"
FORCE=1 get "file://$T/src" "$T/held" "$want" > /dev/null 2>&1
check "another edition under the same URL fails the run" '[[ -s "$FETCH_FAILED" ]]'
check "and the held edition stays" '[[ "$(cat "$T/held")" == "edition 1" ]] && [[ ! -e "$T/held.part" ]]'

: > "$FETCH_FAILED"
FORCE=1 get "file://$T/src" "$T/unpinned" > /dev/null 2>&1
check "an unpinned download is fetched as before" '[[ "$(cat "$T/unpinned")" == "edition 2" ]] && [[ ! -s "$FETCH_FAILED" ]]'
exit $fail
