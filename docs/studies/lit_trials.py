"""Trials L1-L3 (docs/CALIBRATION.md, "Three literature trials", registered
2 December 2026): the volatility paradox in equity returns (Danielsson,
Valenzuela & Zer 2018), credit-and-price boom zones (Greenwood, Hanson,
Shleifer & Sorensen 2022), near misses as training signal (Romer & Romer).

Shared frame: the year-scale country rows of a base run (its December
origins, its outcome as the ledger scores it), the base's log odds as
offset, a logit of offset + intercept + input against offset + intercept,
rolling origin over test years with a four-year gap (the 24-month window
plus up to 18 months' catalogue lag), the gain in mean log score per row
with a year-block bootstrap interval, and the next-country placebo.

    uv run --no-project --with numpy python -I docs/studies/lit_trials.py L1 [--run t182-rel]
"""
import json
import math
import os
import sys
from collections import defaultdict

import numpy as np

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))


# --- reading ---------------------------------------------------------------------------

def year_rows(lines):
    """Rows of a run's forecasts.tsv at the year scale: countries, December
    origins, a resolved outcome, past the warm-up (a forecast of exactly
    0.5 is the node's prior before it has read an outcome)."""
    out = []
    for l in lines:
        f = l.rstrip("\n").split("\t")
        if len(f) < 5 or f[0] != "year" or len(f[1]) != 3 or f[4] not in ("true", "false"):
            continue
        o = int(f[2])
        p = float(f[3])
        if o % 12 != 11 or p == 0.5:
            continue
        p = min(max(p, 1e-6), 1 - 1e-6)
        out.append({"c": f[1], "year": o // 12, "o": math.log(p / (1 - p)), "p": p,
                    "y": 1.0 if f[4] == "true" else 0.0})
    return out


def read_rows(run, kind):
    with open(os.path.join(ROOT, "data", "runs", run, kind, "forecasts.tsv")) as f:
        return year_rows(f)


def month_key(period_end):
    return int(period_end[:4]), int(period_end[5:7])


def read_series(names, path=None):
    """{var {unit {(y, m) or y: (value, known 'YYYY-MM-DD')}}} for the
    slow table's `names`."""
    path = path or os.path.join(ROOT, "data", "slow", "series.tsv")
    out = {n: defaultdict(dict) for n in names}
    with open(path) as f:
        for l in f:
            u, v, fr, pend, known, val = l.rstrip("\n").split("\t")
            if v in out:
                k = month_key(pend) if fr in ("m", "q") else int(pend[:4])
                out[v][u][k] = (float(val), known)
    return out


def known_by(series, origin_year):
    """The values of {key (value, known)} known by the end of December of
    origin_year."""
    cut = "%04d-12-31" % origin_year
    return {k: v for k, (v, kn) in series.items() if kn <= cut}


# --- L1: volatility --------------------------------------------------------------------

def hp_last(xs, lam):
    """The last point of the Hodrick-Prescott trend of xs: solve
    (I + lam D'D) tau = x, D the second-difference matrix."""
    n = len(xs)
    x = np.asarray(xs, dtype=float)
    if n < 3 or lam == 0:
        return float(x[-1])
    D = np.zeros((n - 2, n))
    for i in range(n - 2):
        D[i, i:i + 3] = [1.0, -2.0, 1.0]
    tau = np.linalg.solve(np.eye(n) + lam * D.T @ D, x)
    return float(tau[-1])


def real_returns(prices, infl):
    """Monthly real log returns {(y, m) r}: the change in log price less a
    twelfth of log(1 + year-on-year inflation / 100) for that month."""
    out = {}
    for (y, m), p in prices.items():
        prev = (y, m - 1) if m > 1 else (y - 1, 12)
        if prev in prices and (y, m) in infl and p > 0 and prices[prev] > 0:
            out[(y, m)] = math.log(p / prices[prev]) - math.log(1 + infl[(y, m)] / 100.0) / 12.0
    return out


def annual_vol(returns, y, clip=(0.005, 0.995)):
    """sigma_y: the standard deviation of the monthly returns July y-1 to
    June y, times sqrt(12); at least 10 months. `clip` winsorizes at
    quantiles of the returns known by then (to June y)."""
    months = [(y - 1, m) for m in range(7, 13)] + [(y, m) for m in range(1, 7)]
    rs = [returns[k] for k in months if k in returns]
    if len(rs) < 10:
        return None
    if clip:
        past = sorted(v for k, v in returns.items() if k <= (y, 6))
        lo, hi = np.quantile(past, clip[0]), np.quantile(past, clip[1])
        rs = [min(max(r, lo), hi) for r in rs]
    return float(np.std(rs, ddof=1) * math.sqrt(12))


def deviations(sig, lam=5000.0, min_years=10):
    """{y {:tau :low :high}}: tau the one-sided HP trend of sigma through
    y only (refit at every y), after at least `min_years` years of sigma
    before y; low = min(sigma - tau, 0), high = max(sigma - tau, 0)."""
    ys = sorted(sig)
    out = {}
    for i, y in enumerate(ys):
        if i < min_years:
            continue
        t = hp_last([sig[z] for z in ys[:i + 1]], lam)
        d = sig[y] - t
        out[y] = {"tau": t, "low": min(d, 0.0), "high": max(d, 0.0)}
    return out


def mean_part(dev, y, part, n):
    """The mean of `part` over years y-n+1..y, at least n - 2 of them."""
    vs = [dev[z][part] for z in range(y - n + 1, y + 1) if z in dev and part in dev[z]]
    if len(vs) < max(1, n - 2):
        return None
    return float(np.mean(vs))


# --- the frame -------------------------------------------------------------------------

def fit_logit(X, y, o, ridge=1e-6, iters=50):
    """Logit coefficients b of y (0-1, fractional allowed) on X with offset
    o, by Newton's method with a tiny ridge."""
    b = np.zeros(X.shape[1])
    for _ in range(iters):
        eta = o + X @ b
        p = 1 / (1 + np.exp(-eta))
        w = p * (1 - p)
        g = X.T @ (y - p) - ridge * b
        H = X.T @ (X * w[:, None]) + ridge * np.eye(X.shape[1])
        step = np.linalg.solve(H, g)
        b = b + step
        if np.max(np.abs(step)) < 1e-10:
            break
    return b


def fold(rows, year, gap=4):
    """(train, test): test the rows of origin `year`; train those whose
    origin is at least `gap` years before it."""
    return [r for r in rows if r["year"] <= year - gap], [r for r in rows if r["year"] == year]


def placebo(xs):
    """{(c, y) x of the next country in ISO order with a value that year}."""
    by = defaultdict(list)
    for (c, y) in xs:
        by[y].append(c)
    out = {}
    for y, cs in by.items():
        cs = sorted(cs)
        for i, c in enumerate(cs):
            out[(c, y)] = xs[(cs[(i + 1) % len(cs)], y)]
    return out


def block_interval(gains_by_year, draws=2000, seed=1, level=0.90):
    """Mean gain per row and its year-block bootstrap interval; p the share
    of draws at or below 0 (one-sided)."""
    years = sorted(gains_by_year)
    tot = [sum(gains_by_year[y]) for y in years]
    cnt = [len(gains_by_year[y]) for y in years]
    rng = np.random.default_rng(seed)
    ms = []
    for _ in range(draws):
        idx = rng.integers(0, len(years), len(years))
        n = sum(cnt[i] for i in idx)
        ms.append(sum(tot[i] for i in idx) / n if n else 0.0)
    a = (1 - level) / 2
    return {"mean": sum(tot) / sum(cnt), "lo": float(np.quantile(ms, a)),
            "hi": float(np.quantile(ms, 1 - a)), "p": float(np.mean(np.array(ms) <= 0)),
            "rows": sum(cnt), "years": len(years)}


def logloss(p, y):
    p = min(max(p, 1e-12), 1 - 1e-12)
    return -(y * math.log(p) + (1 - y) * math.log(1 - p))


def design(rows, inputs, train):
    """X for `rows`: intercept, each input standardized on the training
    rows' known values (missing reads 0) with a missing indicator when any
    row lacks it."""
    cols = [np.ones(len(rows))]
    for name in inputs:
        tv = [r[name] for r in train if r.get(name) is not None]
        mu, sd = (float(np.mean(tv)), float(np.std(tv)) or 1.0) if tv else (0.0, 1.0)
        cols.append(np.array([(r[name] - mu) / sd if r.get(name) is not None else 0.0 for r in rows]))
        if any(r.get(name) is None for r in train):
            cols.append(np.array([0.0 if r.get(name) is not None else 1.0 for r in rows]))
    return np.column_stack(cols)


def evaluate(rows, inputs, base_inputs=(), test_years=range(1990, 2021), gap=4, label="y", alert=0.2):
    """Rolling-origin gain of offset + intercept + base_inputs + inputs over
    offset + intercept + base_inputs; per-year gains, the inputs' mean
    fold coefficients, and the alert table."""
    gains, coefs, alerts = defaultdict(list), [], {"cand": [0, 0, 0, 0], "ref": [0, 0, 0, 0]}
    for ty in test_years:
        tr, te = fold(rows, ty, gap)
        if not te or len(tr) < 50 or sum(r["y"] for r in tr) < 3:
            continue
        ytr = np.array([r[label] for r in tr])
        otr = np.array([r["o"] for r in tr])
        ote = np.array([r["o"] for r in te])
        Xr, Xr_te = design(tr, list(base_inputs), tr), design(te, list(base_inputs), tr)
        Xc, Xc_te = design(tr, list(base_inputs) + list(inputs), tr), design(te, list(base_inputs) + list(inputs), tr)
        br, bc = fit_logit(Xr, ytr, otr), fit_logit(Xc, ytr, otr)
        coefs.append(bc)
        pr = 1 / (1 + np.exp(-(ote + Xr_te @ br)))
        pc = 1 / (1 + np.exp(-(ote + Xc_te @ bc)))
        for r, a, b in zip(te, pr, pc):
            gains[ty].append(logloss(a, r["y"]) - logloss(b, r["y"]))
            for key, p in (("ref", a), ("cand", b)):
                t = alerts[key]
                if r["y"] == 1:
                    t[0 if p >= alert else 1] += 1
                else:
                    t[2 if p >= alert else 3] += 1
    return {"gain": block_interval(gains) if gains else None, "coefs": coefs, "alerts": alerts}


def cutoff(history, q, min_n=20):
    """The q quantile of the pooled values known so far, or None before
    min_n of them."""
    if len(history) < min_n:
        return None
    return float(np.quantile(history, q))


# --- drivers ---------------------------------------------------------------------------

def last_known(series, year):
    """The latest value of {key (value, known)} known by December of year."""
    ks = known_by(series, year)
    return ks[max(ks)] if ks else None


def l1_inputs(db):
    """{(country, year) {:x_low :x_high}} from OECD share prices and BIS
    year-on-year inflation, each month as known by December of `year`
    (computed once per year from what was known then)."""
    out = {}
    sp, inf = db["markets/share_prices"], db["economy/inflation_monthly"]
    for c in sp:
        years = sorted({k[0] for k in sp[c]})
        for y in years:
            prices = known_by(sp[c], y)
            infl = known_by(inf.get(c, {}), y)
            rets = real_returns(prices, infl)
            if not rets:
                continue
            sig = {}
            for z in range(min(k[0] for k in rets) + 1, y + 1):
                v = annual_vol(rets, z)
                if v is not None:
                    sig[z] = v
            dev = deviations(sig)
            lo, hi = mean_part(dev, y, "low", 5), mean_part(dev, y, "high", 2)
            if lo is not None or hi is not None:
                out[(c, y)] = {"x_low": lo, "x_high": hi}
    return out


def attach(rows, xs, name, key, place=False):
    pl = placebo({k: v[key] for k, v in xs.items() if v.get(key) is not None}) if place else None
    for r in rows:
        k = (r["c"], r["year"])
        r[name] = (pl.get(k) if pl is not None else (xs.get(k) or {}).get(key))
    return rows


def holm(ps):
    """Holm-adjusted p values, in the input order."""
    order = sorted(range(len(ps)), key=lambda i: ps[i])
    adj, run = [0.0] * len(ps), 0.0
    for rank, i in enumerate(order):
        run = max(run, min(1.0, (len(ps) - rank) * ps[i]))
        adj[i] = run
    return adj


def summary(res, sign):
    g = res["gain"]
    cs = np.array(res["coefs"])
    b = float(np.mean(cs[:, -1])) if len(cs) else float("nan")
    return {"gain": g, "coef_mean": b, "sign_ok": (b < 0) if sign == "-" else (b > 0),
            "alerts": res["alerts"]}


def run_l1(run="t182-rel"):
    db = read_series(["markets/share_prices", "economy/inflation_monthly", "finance/credit_gap"])
    xs = l1_inputs(db)
    gap_x = {(c, y): {"gap": last_known(db["finance/credit_gap"][c], y)}
             for c in db["finance/credit_gap"] for y in range(1960, 2027)}
    out = {"inputs": len(xs), "countries": len({c for c, _ in xs})}
    tests = [("banking_crisis", "x_low", "-", ()),
             ("market_crash", "x_low", "-", ()),
             ("market_crash", "x_high", "+", ()),
             ("currency_crisis", "x_low", "-", ()),
             ("banking_crisis", "x_low", "-", ("gap",))]
    for kind, key, sign, base in tests:
        rows = read_rows(run, kind)
        attach(rows, gap_x, "gap", "gap")
        cand = summary(evaluate(attach([dict(r) for r in rows], xs, "x", key), ["x"], base), sign)
        plac = summary(evaluate(attach([dict(r) for r in rows], xs, "x", key, place=True), ["x"], base), sign)
        cand["placebo"] = plac["gain"]
        cand["pass"] = bool(cand["gain"] and cand["gain"]["lo"] > 0 and cand["sign_ok"]
                            and plac["gain"]["mean"] < cand["gain"]["mean"])
        out["%s %s%s" % (kind, key, " beside gap" if base else "")] = cand
    mc = [out["market_crash x_low"]["gain"]["p"], out["market_crash x_high"]["gain"]["p"]]
    out["market_crash holm"] = holm(mc)
    return out


if __name__ == "__main__":
    trial = sys.argv[1] if len(sys.argv) > 1 else "L1"
    run = sys.argv[sys.argv.index("--run") + 1] if "--run" in sys.argv else "t182-rel"
    res = {"L1": run_l1}[trial](run)
    print(json.dumps(res, indent=1, default=float))
