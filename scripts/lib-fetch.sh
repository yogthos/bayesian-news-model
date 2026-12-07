# Shared by the fetch scripts: `get` downloads one file and records a failure
# in $FETCH_FAILED instead of stopping, so one run lists every failed feed;
# `fetch_report` then fails the run if any download failed (code review,
# 2 December 2026: a failed refetch used to leave the old file and pass).
FETCH_FAILED="${FETCH_FAILED:-$(mktemp -t fetch-failed)}"
export FETCH_FAILED

get() { # url file [sha256]
  # With a sha256, the download must be that edition: a source that now
  # serves another under the same URL (EM-DAT's dated HDX link redirects to
  # the newest file) fails the run and leaves the held file as it was.
  local url="$1" out="$2" want="${3:-}"
  if [[ -s "$out" && -z "${FORCE:-}" ]]; then return 0; fi
  mkdir -p "$(dirname "$out")"
  if curl -sfL ${UA:+-A "$UA"} --retry 4 --retry-delay 5 --max-time 600 -o "$out.part" "$url"; then
    local got
    if [[ -n "$want" ]] && got=$(shasum -a 256 "$out.part" | cut -d' ' -f1) && [[ "$got" != "$want" ]]; then
      rm -f "$out.part"; echo "FAILED $url: SHA-256 $got, not the pinned edition's $want" >&2; echo "$url" >> "$FETCH_FAILED"
      return 0
    fi
    mv "$out.part" "$out"; echo "fetch $(basename "$out")"
  else
    rm -f "$out.part"; echo "FAILED $url" >&2; echo "$url" >> "$FETCH_FAILED"
  fi
  return 0
}

fetch_report() {
  if [[ -s "$FETCH_FAILED" ]]; then
    echo "$(wc -l < "$FETCH_FAILED" | tr -d ' ') downloads failed:" >&2; cat "$FETCH_FAILED" >&2
    return 1
  fi
}
