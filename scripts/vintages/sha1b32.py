"""Print base32(sha1) of files, the digest form the Wayback CDX index uses. Usage: python3 -I sha1b32.py FILE..."""
import sys, hashlib, base64
for p in sys.argv[1:]:
    print(base64.b32encode(hashlib.sha1(open(p, "rb").read()).digest()).decode(), p)
