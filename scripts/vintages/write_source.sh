#!/bin/sh
# Usage: write_source.sh DIR  (header text on stdin; appends sha256 of every file under DIR)
# Run from the repo root.
d="$1"
{ cat; echo; echo "sha256  bytes  path (relative to this directory; extracted/ and tidy files are derived from the downloads)"; python3 -I scripts/vintages/hashes.py "$d"; } > "$d/SOURCE.txt"
