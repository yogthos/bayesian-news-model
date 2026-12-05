"""bnm-7yg.8.11 step 3 (registered in docs/CALIBRATION.md, "Latest-value
baselines at currency crises and sovereign defaults"): does the base's
lattice add anything over the one reading most tied to the kind?

  currency_crisis   x = -log(fx_t / fx_{t-12}), fast/fx (US dollars per unit),
                    the latest period published by the origin
  sovereign_default x = log(1 + external debt % GNI), debt/external_gni

Each a causal one-input logit: at each December origin 2003-2022, fit on the
rows resolved by it (origin at least LAG months before, scorecard.py's rule)
from 1975 on, with at least five onsets; x standardized on those rows, ridge
1 on the slope, the intercept free. A row with no reading is not issued.

  python3 -I docs/studies/latest_value.py <repo> <run>
"""
import importlib.util
import math
import os
import sys

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
LAG = 48
FROM, TO, TRAIN_FROM = 2003, 2022, 1975
MIN_ONSETS = 5


def _load(name):
    spec = importlib.util.spec_from_file_location(name, os.path.join(HERE, name + ".py"))
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


fs = _load("food_split")
cb = _load("combination")
sc = _load("scorecard")


def fx_fall(s, t):
    """Minus the 12-month log change of the latest period published by t."""
    c = fs.change(s, t, 12)
    return None if c is None else -c


def debt(s, t):
    r = fs.latest(s, t)
    return None if r is None else math.log1p(r[1])


def causal(origin, y, x):
    """p at the December origins FROM-TO; nan elsewhere and where x is."""
    out = np.full(len(y), np.nan)
    ok = ~np.isnan(x)
    yf = y.astype(float)
    yrs = origin // 12
    for o in sorted(set(origin[(yrs >= FROM) & (yrs <= TO)])):
        tr = ok & (origin <= o - LAG) & (origin >= TRAIN_FROM * 12)
        te = ok & (origin == o)
        if yf[tr].sum() < MIN_ONSETS or not te.any():
            continue
        m, s = x[tr].mean(), x[tr].std()
        s = s if s > 0 else 1.0
        z = lambda v: np.column_stack([np.ones(len(v)), (v - m) / s])
        b = cb._ridge_logit(z(x[tr]), yf[tr], np.array([0.0, 1.0]))
        out[te] = cb.expit(z(x[te]) @ b)
    return out


def beats(log_ci, brier_gain):
    return log_ci[1] > 0 and brier_gain > 0


READINGS = {
    "currency_crisis": ("data/fast/series.tsv", "fast/fx", fx_fall),
    "sovereign_default": ("data/slow/series.tsv", "debt/external_gni", debt),
}


def rows(repo, run, kind):
    """Every resolved December year country row of the run, as arrays."""
    r = sc.read(repo, run, kind)
    keys = sorted(r, key=lambda k: (k[1], k[0]))
    return {"place": [k[0] for k in keys], "origin": np.array([k[1] for k in keys]),
            "p": np.array([r[k][0] for k in keys]), "y": np.array([r[k][1] for k in keys])}


def readings(repo, kind, place, origin):
    path, var, f = READINGS[kind]
    series = fs.read_series(os.path.join(repo, path), lambda u, v: v == var)
    x = np.full(len(place), np.nan)
    for i, (u, o) in enumerate(zip(place, origin)):
        s = series.get((u, var))
        v = f(s, int(o)) if s else None
        if v is not None:
            x[i] = v
    return x


def report(kind, d, q):
    yrs = d["origin"] // 12
    win = (yrs >= FROM) & (yrs <= TO)
    m = win & ~np.isnan(q)
    y = d["y"][m]
    places = [d["place"][i] for i in np.where(m)[0]]
    print(f"\n== {kind}: base rows {int(win.sum())}, issued by the baseline {int(m.sum())} "
          f"({m.sum() / max(win.sum(), 1):.3f}), onsets there {int(y.sum())}")
    for nm, p in (("base", d["p"][m]), ("latest value", q[m])):
        s = cb.summary(p, y, d["origin"][m], places)
        print(f"   {nm:<13} log {s['log']:+.5f}  Brier {s['brier']:.5f}  AUC {s['auc']:.3f}  "
              f"within {s['within']:.3f}  p/rate {s['p/rate']:.2f}")
    lg = cb.row_log(q[m], y) - cb.row_log(d["p"][m], y)
    br = float(((d["p"][m] - y) ** 2 - (q[m] - y) ** 2).mean())
    ci = cb.block_ci(lg, yrs[m])
    print(f"   latest value minus base: log {cb.fmt_ci(ci)}, Brier gain {br:+.5f}; "
          f"beats the base: {'yes' if beats(ci, br) else 'no'}")


def main(argv):
    repo, run = argv[0], argv[1]
    for kind in READINGS:
        d = rows(repo, run, kind)
        x = readings(repo, kind, d["place"], d["origin"])
        report(kind, d, causal(d["origin"], d["y"], x))


if __name__ == "__main__":
    main(sys.argv[1:])
