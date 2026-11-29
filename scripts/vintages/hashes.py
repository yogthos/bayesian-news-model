"""Print 'sha256  bytes  relpath' for every file under DIR except SOURCE.txt.
Usage: python3 -I hashes.py DIR"""
import sys, os, hashlib
d = sys.argv[1]
for root, _, fs in sorted(os.walk(d)):
    for f in sorted(fs):
        if f == "SOURCE.txt":
            continue
        p = os.path.join(root, f)
        h = hashlib.sha256()
        with open(p, "rb") as r:
            while b := r.read(1 << 20):
                h.update(b)
        print(f"{h.hexdigest()}  {os.path.getsize(p)}  {os.path.relpath(p, d)}")
