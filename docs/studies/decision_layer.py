"""bnm-7yg.8.9, R4 (registered in docs/CALIBRATION.md, "R4: the decision
layer"): alert thresholds fitted on origins 2003-2012 and evaluated once on
2013-2022, on a run's year country rows at December origins (scorecard.py's
rows), every kind.

  1. country alerts: p >= 0.2 against a threshold fitted per kind and one
     pooled over kinds (equal weight), 4:1 cost, grid 0.01..0.99;
  2. origin waves: a rate >= 1.5x the kind's fit mean; alert when the mean p
     is >= c x the kind's fit mean p, c fitted on every kind's fit origins;
  3. watch lists: each origin's top 5% and 10% of countries per kind.

  python3 -I docs/studies/decision_layer.py <repo> <run> [--write <edn>]
"""
import importlib.util
import math
import os
import sys
from collections import defaultdict

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
MISS = 4
CURRENT = 0.2
GRID = [round(0.01 * i, 2) for i in range(1, 100)]
C_GRID = [round(1.0 + 0.05 * i, 2) for i in range(41)]
WAVE = 1.5
FIT, TEST = (2003, 2012), (2013, 2022)
BUDGETS = (0.05, 0.10)
DRAWS = 2000


def _load(name):
    spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, name + ".py"))
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


sc = _load("scorecard")


def kind_cost(ps, t):
    return sc.cost(ps, t, MISS)


def pooled_cost(kinds, ts):
    return sum(kind_cost(ps, t) for ps, t in zip(kinds, ts)) / len(kinds)


def fit_threshold(ps):
    return min(GRID, key=lambda t: (kind_cost(ps, t), t))


def fit_pooled(kinds):
    return min(GRID, key=lambda t: (pooled_cost(kinds, [t] * len(kinds)), t))


def pooled_diff(kinds_by_year, base_ts, new_ts, draws=DRAWS, seed=1):
    """(mean, lo, hi): the base rule's pooled cost minus the new rule's (above
    0: the new rule is cheaper), 90% interval resampling years, the same draw
    for every kind. kinds_by_year: per kind {year: [(p, y)]}."""
    years = sorted(set().union(*[set(k) for k in kinds_by_year]))

    def diff(ys):
        out = []
        for k, tb, tn in zip(kinds_by_year, base_ts, new_ts):
            ps = [r for y in ys for r in k.get(y, [])]
            if ps:
                out.append(kind_cost(ps, tb) - kind_cost(ps, tn))
        return sum(out) / len(out) if out else 0.0
    m = diff(years)
    rng = np.random.default_rng(seed)
    ds = [diff(list(rng.choice(years, len(years)))) for _ in range(draws)]
    return float(m), float(np.percentile(ds, 5)), float(np.percentile(ds, 95))


def waves(rates, fit_mean):
    return [r >= WAVE * fit_mean - 1e-12 for r in rates]


def wave_cost(obs, c):
    return sum(MISS if w and r < c else (1 if (not w and r >= c) else 0) for r, w in obs)


def fit_c(obs):
    """obs [(mean p over the kind's fit mean p, wave)]."""
    return min(C_GRID, key=lambda c: (wave_cost(obs, c), c))


def precision_at_budget(rows, share):
    by = defaultdict(list)
    for o, _, p, y in rows:
        by[o].append((p, y))
    caught = listed = 0
    for ps in by.values():
        k = max(1, round(share * len(ps)))
        top = sorted(ps, key=lambda r: -r[0])[:k]
        caught += sum(1 for _, y in top if y)
        listed += len(top)
    return caught / listed if listed else float("nan")


def in_span(o, span):
    return span[0] <= o // 12 <= span[1]


def main(argv):
    repo, run = argv[0], argv[1]
    out_edn = argv[argv.index("--write") + 1] if "--write" in argv else None
    data = {}
    for k in sc.KINDS:
        rows = sc.read(repo, run, k)
        clim, own = sc.baselines(rows)
        data[k] = {"rows": {key: v for key, v in rows.items() if key in clim}, "own": own, "clim": clim}

    def ps(k, span):
        return [v for (u, o), v in data[k]["rows"].items() if in_span(o, span)]

    def by_year(k, span):
        d = defaultdict(list)
        for (u, o), v in data[k]["rows"].items():
            if in_span(o, span):
                d[o // 12].append(v)
        return d

    print(f"R4 decision layer on {run}: fit origins {FIT[0]}-{FIT[1]}, test {TEST[0]}-{TEST[1]}; "
          f"cost {MISS} per missed onset row, 1 per false alarm")
    # 1. country alerts
    per = {k: fit_threshold(ps(k, FIT)) for k in sc.KINDS}
    pooled = fit_pooled([ps(k, FIT) for k in sc.KINDS])
    print(f"\n1. Country alerts. Pooled fitted threshold {pooled:.2f}")
    print(f"   {'kind':<22} {'fit t':>6} {'rows':>5} {'pos':>4}  {'0.2':>6} {'per kind':>8} {'pooled':>7} {'never/always':>12}")
    test = [ps(k, TEST) for k in sc.KINDS]
    for k, t in zip(sc.KINDS, test):
        const = min(MISS * sum(y for _, y in t), sum(1 for _, y in t if not y)) / len(t)
        print(f"   {k:<22} {per[k]:6.2f} {len(t):5d} {sum(y for _, y in t):4d}  {kind_cost(t, CURRENT):6.3f} "
              f"{kind_cost(t, per[k]):8.3f} {kind_cost(t, pooled):7.3f} {const:12.3f}")
    n = len(sc.KINDS)
    const_mean = sum(min(MISS * sum(y for _, y in t), sum(1 for _, y in t if not y)) / len(t) for t in test) / n
    print(f"   {'mean (kinds equal)':<22} {'':6} {'':5} {'':4}  {pooled_cost(test, [CURRENT] * n):6.3f} "
          f"{pooled_cost(test, [per[k] for k in sc.KINDS]):8.3f} {pooled_cost(test, [pooled] * n):7.3f} {const_mean:12.3f}")
    tby = [by_year(k, TEST) for k in sc.KINDS]
    verdicts = {}
    for nm, ts in (("per kind", [per[k] for k in sc.KINDS]), ("pooled", [pooled] * n)):
        m, lo, hi = pooled_diff(tby, [CURRENT] * n, ts)
        verdicts[nm] = (m, lo > 0)
        print(f"   0.2's cost minus {nm}'s: {m:+.4f} [{lo:+.4f}, {hi:+.4f}]; replaces 0.2: {'yes' if lo > 0 else 'no'}")
    passed = [nm for nm, (m, ok) in verdicts.items() if ok]
    winner = min(passed, key=lambda nm: -verdicts[nm][0]) if passed else None
    print(f"   Verdict under the rule: {'the ' + winner + ' rule replaces p >= 0.2' if winner else 'p >= 0.2 stays'}")
    # 2. waves
    obs_fit, obs_test = [], []
    for k in sc.KINDS:
        by_o = defaultdict(list)
        for (u, o), v in data[k]["rows"].items():
            by_o[o].append(v)
        fit_os = [o for o in by_o if in_span(o, FIT)]
        mean_rate = sum(sum(y for _, y in by_o[o]) / len(by_o[o]) for o in fit_os) / len(fit_os)
        mean_p = sum(sum(p for p, _ in by_o[o]) / len(by_o[o]) for o in fit_os) / len(fit_os)
        for o in sorted(by_o):
            rate = sum(y for _, y in by_o[o]) / len(by_o[o])
            ratio = (sum(p for p, _ in by_o[o]) / len(by_o[o])) / mean_p
            w = waves([rate], mean_rate)[0]
            (obs_fit if in_span(o, FIT) else obs_test if in_span(o, TEST) else []).append((ratio, w, k, o))
    c = fit_c([(r, w) for r, w, _, _ in obs_fit])
    print(f"\n2. Origin waves (rate >= {WAVE}x the kind's fit mean). Fitted c {c:.2f}; fit origins {len(obs_fit)}, "
          f"waves {sum(w for _, w, _, _ in obs_fit)}")
    tw = [(r, w) for r, w, _, _ in obs_test]
    for nm, cc in (("fitted", c), ("1.5", WAVE)):
        caught = sum(1 for r, w in tw if w and r >= cc)
        fa = sum(1 for r, w in tw if not w and r >= cc)
        print(f"   test, c {nm} ({cc:.2f}): origins {len(tw)}, waves {sum(w for _, w in tw)}, caught {caught}, "
              f"false wave alerts {fa}, cost {wave_cost(tw, cc)}")
    print("   test waves caught by the fitted c: " + ", ".join(f"{k} {o // 12}" for r, w, k, o in obs_test if w and r >= c))
    print("   test waves missed: " + ", ".join(f"{k} {o // 12}" for r, w, k, o in obs_test if w and r < c))
    # 3. watch lists
    print("\n3. Watch lists (each origin's top share of countries per kind): recall / precision, kinds equal")
    for span_nm, span in (("fit", FIT), ("test", TEST)):
        for b in BUDGETS:
            cells = []
            for src in ("base", "own", "clim"):
                rec, pre = [], []
                for k in sc.KINDS:
                    ref = data[k]["rows"] if src == "base" else data[k][src]
                    rows = [(o, u, ref[(u, o)][0], v[1]) for (u, o), v in sorted(data[k]["rows"].items()) if in_span(o, span)]
                    rv, pv = sc.recall_at_budget(rows, b), precision_at_budget(rows, b)
                    if not math.isnan(rv):
                        rec.append(rv)
                    pre.append(pv)
                cells.append(f"{src} {sum(rec) / len(rec):.3f} / {sum(pre) / len(pre):.3f}")
            print(f"   {span_nm} {int(b * 100):>2}%: " + "   ".join(cells))
    if out_edn:
        with open(out_edn, "w") as fh:
            fh.write(";; R4 (bnm-7yg.8.9): fitted on " + run + f"'s origins {FIT[0]}-{FIT[1]}, frozen\n")
            fh.write("{:per-kind {" + " ".join(f'"{k}" {per[k]}' for k in sc.KINDS) + "}\n")
            verdict = '"' + winner + '"' if winner else "nil"
            fh.write(f" :pooled {pooled}\n :wave-c {c}\n :verdict {verdict}}}\n")


if __name__ == "__main__":
    main(sys.argv[1:])
