"""Write <out>/data/runs/<name>/<kind>/forecasts.tsv: run A's p with run B's
outcome, on the year country December rows both have (step 2b's t162
rescored on a new sovereign target). Also symlinks B's run beside it.

  python3 -I rescore.py <repo> <runA> <runB> <kind> <out> <name>
"""
import os
import sys


def rows(path):
    out = {}
    for line in open(path):
        s, place, o, p, y = line.rstrip("\n").split("\t")
        out[(s, place, o)] = (p, y)
    return out


def main(repo, a, b, kind, out, name):
    ra = rows(os.path.join(repo, "data/runs", a, kind, "forecasts.tsv"))
    rb = rows(os.path.join(repo, "data/runs", b, kind, "forecasts.tsv"))
    d = os.path.join(out, "data/runs", name, kind)
    os.makedirs(d, exist_ok=True)
    n = 0
    with open(os.path.join(d, "forecasts.tsv"), "w") as fh:
        for k, (p, _) in ra.items():
            if k in rb:
                fh.write("\t".join([*k, p, rb[k][1]]) + "\n")
                n += 1
    link = os.path.join(out, "data/runs", b)
    if not os.path.exists(link):
        os.symlink(os.path.join(os.path.realpath(os.path.join(repo, "data/runs")), b), link)
    print(name, kind, "rows", n, "of", len(ra), len(rb))


if __name__ == "__main__":
    main(*sys.argv[1:])
