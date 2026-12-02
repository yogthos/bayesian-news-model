#!/usr/bin/env python3
"""Every source the production model reads has a feed (docs/FEEDS.md,
principle 14): each path in bnm.ledger/inputs, each fetch group in
scripts/fetch-slow.sh and each fast-layer directory must appear there.
  python3 -I scripts/check-feeds.py      exit 1 and list what is missing
"""
import re
import sys

feeds = open("docs/FEEDS.md", encoding="utf-8").read()
ledger = open("tools/bnm/ledger.clj", encoding="utf-8").read()
block = ledger[ledger.index("(def inputs\n"):]
block = block[:block.index("\n(def ", 1)]
inputs = re.findall(r'"(data/[^"]+)"', block)
groups = re.search(r"^ALL=\(([^)]*)\)", open("scripts/fetch-slow.sh", encoding="utf-8").read(), re.M).group(1).split()
fast = ["fast-pinksheet", "fast-fx", "fast-spreads", "fast-portwatch"]


def named(path):
    """A ledger input is covered when the table names its file, its
    directory (data/slow/*, vintages) or its stem."""
    base = path.split("/")[-1]
    stem = re.sub(r"\.(csv|tsv)$", "", base)
    if path.startswith("data/slow/"):
        return "data/slow/" in feeds
    if path.startswith("data/raw/vintages/"):
        return "vintages/" + path.split("/")[3] in feeds or base == "MANIFEST.tsv" and "MANIFEST.tsv" in feeds
    if path.startswith("data/runs/"):
        return path.split("/")[2] in feeds
    return base in feeds or stem in feeds


missing = [f"ledger input {p}" for p in inputs if not named(p)]
missing += [f"fetch group {g}" for g in groups if f"fetch-slow.sh {g}" not in feeds and f"`{g}`" not in feeds and f"data/raw/slow/{g}" not in feeds]
missing += [f"fast feed {d}" for d in fast if f"data/raw/{d}" not in feeds]
if not inputs:
    missing.append("no ledger inputs read from tools/bnm/ledger.clj")
for m in missing:
    print("no feed:", m)
print(f"{len(inputs)} ledger inputs, {len(groups)} fetch groups, {len(fast)} fast feeds; {len(missing)} without a feed")
sys.exit(1 if missing else 0)
