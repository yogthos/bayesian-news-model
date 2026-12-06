"""Extract a zip into DEST, refusing absolute paths, '..' and symlinks; skips __MACOSX.
Usage: python3 -I safe_unzip.py ARCHIVE DEST"""
import sys, zipfile, os, stat
src, dest = sys.argv[1], sys.argv[2]
os.makedirs(dest, exist_ok=True)
root = os.path.realpath(dest)
with zipfile.ZipFile(src) as z:
    for i in z.infolist():
        n = i.filename
        if n.startswith("__MACOSX") or os.path.basename(n).startswith("._"):
            continue
        if stat.S_ISLNK(i.external_attr >> 16):
            sys.exit(f"symlink refused: {n}")
        out = os.path.realpath(os.path.join(dest, n))
        if not out.startswith(root + os.sep) and out != root:
            sys.exit(f"path escapes dest: {n}")
        if n.endswith("/"):
            os.makedirs(out, exist_ok=True); continue
        os.makedirs(os.path.dirname(out), exist_ok=True)
        with z.open(i) as r, open(out, "wb") as w:
            while b := r.read(1 << 20):
                w.write(b)
        print(n, i.file_size)
