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

def expit(z):
    """1 / (1 + e^-z) without overflow."""
    z = np.clip(np.asarray(z, dtype=float), -35.0, 35.0)
    return 1.0 / (1.0 + np.exp(-z))


RIDGE = 1.0  # a N(0, 1) prior on each standardized slope; the intercept is free


def penalized_ll(b, X, y, o, pen):
    """The penalized logistic log likelihood at b, on the unclipped log odds
    (np.logaddexp is stable at any eta), so it matches fit_logit's gradient."""
    eta = o + X @ b
    return float(np.sum(y * eta - np.logaddexp(0.0, eta)) - 0.5 * np.sum(pen * b * b))


def fit_logit(X, y, o, ridge=RIDGE, iters=100):
    """Penalized logit coefficients b of y (0-1, fractional allowed) on X
    with offset o: Newton's method with step-halving on the penalized
    log likelihood. Column 0 is the intercept and is not penalized."""
    k = X.shape[1]
    pen = np.full(k, float(ridge))
    pen[0] = 1e-6

    def ll(b):
        return penalized_ll(b, X, y, o, pen)

    b = np.zeros(k)
    cur = ll(b)
    for _ in range(iters):
        p = expit(o + X @ b)
        g = X.T @ (y - p) - pen * b
        H = X.T @ (X * (p * (1 - p))[:, None]) + np.diag(pen)
        step = np.linalg.solve(H, g)
        t = 1.0
        while t > 1e-8:
            nb = b + t * step
            nl = ll(nb)
            if nl >= cur - 1e-12:
                break
            t /= 2
        if t <= 1e-8:
            break
        b, cur = nb, nl
        if np.max(np.abs(t * step)) < 1e-10:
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


def design(rows, inputs, train, with_names=False):
    """X for `rows`: intercept, each input standardized on the training
    rows' known values (missing reads 0) with a missing indicator when any
    row lacks it."""
    cols, names = [np.ones(len(rows))], ["1"]
    for name in inputs:
        tv = [r[name] for r in train if r.get(name) is not None]
        mu, sd = (float(np.mean(tv)), float(np.std(tv)) or 1.0) if tv else (0.0, 1.0)
        cols.append(np.array([(r[name] - mu) / sd if r.get(name) is not None else 0.0 for r in rows]))
        names.append(name)
        if any(r.get(name) is None for r in train):
            cols.append(np.array([0.0 if r.get(name) is not None else 1.0 for r in rows]))
            names.append(name + "?")
    return (np.column_stack(cols), names) if with_names else np.column_stack(cols)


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
        Xc, names = design(tr, list(base_inputs) + list(inputs), tr, with_names=True)
        Xc_te = design(te, list(base_inputs) + list(inputs), tr)
        br, bc = fit_logit(Xr, ytr, otr), fit_logit(Xc, ytr, otr)
        coefs.append(bc[names.index(inputs[-1])])
        pr = expit(ote + Xr_te @ br)
        pc = expit(ote + Xc_te @ bc)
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
    b = float(np.mean(res["coefs"])) if res["coefs"] else float("nan")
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


# --- L2: boom zones ---------------------------------------------------------------------

def _latest(series, y):
    ks = known_by(series, y)
    if not ks:
        return None, None
    k = max(ks)
    if (k[0] if isinstance(k, tuple) else k) < y - 1:
        return None, None
    return k, ks


def change3(series, y, log=False):
    """The change over three years to the latest period known by December
    of y, at the same period three years before (points; log if `log`)."""
    k, ks = _latest(series, y)
    if k is None:
        return None
    k0 = (k[0] - 3,) + tuple(k[1:]) if isinstance(k, tuple) else k - 3
    if k0 not in ks:
        return None
    a, b = ks[k], ks[k0]
    if log:
        return math.log(a / b) if a > 0 and b > 0 else None
    return a - b


def real_change3(prices, infl, y):
    """Three-year real log change in a monthly price: nominal log change
    less the three year-on-year inflation rates ending at that month."""
    k, ks = _latest(prices, y)
    if k is None:
        return None
    k0 = (k[0] - 3, k[1])
    if k0 not in ks or ks[k] <= 0 or ks[k0] <= 0:
        return None
    iv = known_by(infl, y)
    rates = [iv.get((k[0] - j, k[1])) for j in range(3)]
    if any(r is None for r in rates):
        return None
    return math.log(ks[k] / ks[k0]) - sum(math.log(1 + r / 100.0) for r in rates)


def zones(credit, price, q_credit=0.8, q_price=2 / 3, min_years=20):
    """{(c, y) 0/1}: both changes above the pooled quantiles of every
    country's values in the years before y, once those span min_years."""
    years = sorted({y for _, y in credit} | {y for _, y in price})
    out = {}
    for y in years:
        hc = [v for (c, z), v in credit.items() if z < y and v is not None]
        hp = [v for (c, z), v in price.items() if z < y and v is not None]
        span = len({z for (c, z) in credit if z < y})
        if span < min_years:
            continue
        cc, cp = cutoff(hc, q_credit), cutoff(hp, q_price)
        if cc is None or cp is None:
            continue
        for (c, z), v in credit.items():
            if z == y and v is not None and price.get((c, y)) is not None:
                out[(c, y)] = 1 if (v > cc and price[(c, y)] > cp) else 0
    return out


def global_share(zone_maps):
    """{year share of countries with any zone value that are in a zone}."""
    by = defaultdict(dict)
    for z in zone_maps:
        for (c, y), v in z.items():
            by[y][c] = max(by[y].get(c, 0), v)
    return {y: sum(cs.values()) / len(cs) for y, cs in by.items() if cs}


def shift(g, n):
    return {y + n: v for y, v in g.items()}


def l2_inputs(db, years=range(1960, 2021)):
    sp, inf = db["markets/share_prices"], db["economy/inflation_monthly"]
    bus_c, bus_p, hh_c, hh_p = {}, {}, {}, {}
    for c in set(db["finance/corporate_credit_gdp"]) | set(sp):
        for y in years:
            bus_c[(c, y)] = change3(db["finance/corporate_credit_gdp"].get(c, {}), y)
            bus_p[(c, y)] = real_change3(sp.get(c, {}), inf.get(c, {}), y)
    for c in set(db["finance/household_credit_gdp"]):
        for y in years:
            hh_c[(c, y)] = change3(db["finance/household_credit_gdp"].get(c, {}), y)
            hh_p[(c, y)] = change3(db["finance/real_house_prices"].get(c, {}), y, log=True)
    zb = zones({k: v for k, v in bus_c.items() if v is not None}, bus_p)
    zh = zones({k: v for k, v in hh_c.items() if v is not None}, hh_p)
    return zb, zh, global_share([zb, zh])


def run_l2(run="t182-rel"):
    db = read_series(["markets/share_prices", "economy/inflation_monthly", "finance/corporate_credit_gdp",
                      "finance/household_credit_gdp", "finance/real_house_prices"])
    zb, zh, g = l2_inputs(db)
    rows = read_rows(run, "banking_crisis")
    for r in rows:
        k = (r["c"], r["year"])
        r["zb"], r["zh"] = zb.get(k), zh.get(k)
        r["zz"] = (r["zb"] * r["zh"]) if r["zb"] is not None and r["zh"] is not None else None
        r["g"] = g.get(r["year"])
    out = {"zone_rows": {"bus": len(zb), "hh": len(zh), "bus_on": sum(zb.values()), "hh_on": sum(zh.values())}}

    def one(key, base=(), place=None):
        cand = summary(evaluate([dict(r) for r in rows], [key], base), "+")
        if place == "country":
            xs = {(r["c"], r["year"]): {key: r[key]} for r in rows if r[key] is not None}
            plac = summary(evaluate(attach([dict(r) for r in rows], xs, key, key, place=True), [key], base), "+")
        else:
            gs = shift(g, 10)
            pr = [dict(r, g=gs.get(r["year"])) for r in rows]
            plac = summary(evaluate(pr, [key], base), "+")
        cand["placebo"] = plac["gain"]
        cand["pass"] = bool(cand["gain"] and cand["gain"]["lo"] > 0 and cand["sign_ok"]
                            and plac["gain"]["mean"] < cand["gain"]["mean"])
        return cand

    out["primary Z_bus"] = one("zb", place="country")
    sec = {"Z_hh": one("zh", place="country"), "G": one("g", place="time"),
           "Z_bus x Z_hh": one("zz", base=("zb", "zh"), place="country")}
    adj = holm([v["gain"]["p"] for v in sec.values()])
    for (k, v), a in zip(sec.items(), adj):
        v["holm_p"] = a
        out[k] = v
    cells = defaultdict(lambda: [0, 0])
    for r in rows:
        if r["zb"] is not None:
            cells["bus %d" % r["zb"]][0] += r["y"]
            cells["bus %d" % r["zb"]][1] += 1
        if r["zh"] is not None:
            cells["hh %d" % r["zh"]][0] += r["y"]
            cells["hh %d" % r["zh"]][1] += 1
    out["onset rate in the base window by zone (descriptive)"] = {k: (a / n if n else None, n) for k, (a, n) in cells.items()}
    return out


# --- L3: near misses -------------------------------------------------------------------

ROMER_ISO = {"Australia": "AUS", "Austria": "AUT", "Belgium": "BEL", "Canada": "CAN", "CzechRepublic": "CZE",
             "Denmark": "DNK", "Finland": "FIN", "France": "FRA", "Germany": "DEU", "Greece": "GRC",
             "Hungary": "HUN", "Iceland": "ISL", "Ireland": "IRL", "Italy": "ITA", "Japan": "JPN",
             "Korea": "KOR", "Luxembourg": "LUX", "Mexico": "MEX", "Netherlands": "NLD", "NewZealand": "NZL",
             "Norway": "NOR", "Poland": "POL", "Portugal": "PRT", "SlovakRepublic": "SVK", "Spain": "ESP",
             "Sweden": "SWE", "Switzerland": "CHE", "Turkey": "TUR", "UnitedKingdom": "GBR", "UnitedStates": "USA"}


def read_romer(path=None):
    """{(iso3, 'YYYY:h') distress 0-15} from the BPEA 2019 workbook."""
    import openpyxl
    path = path or os.path.join(ROOT, "data", "raw", "slow", "romer", "BPEA2019", "Romer-Romer_data.xlsx")
    ws = openpyxl.load_workbook(path, read_only=True, data_only=True)["Measure of Financial Distress"]
    it = ws.iter_rows(values_only=True)
    head = next(it)
    out = {}
    for row in it:
        if not row[0]:
            continue
        for name, v in zip(head[1:], row[1:]):
            if v is not None and name in ROMER_ISO:
                out[(ROMER_ISO[name], str(row[0]))] = float(v)
    return out


def window_peak(d, c, t):
    """The highest distress in the years t+1 and t+2 (the window (t, t+2])."""
    vs = [d[(c, "%d:%d" % (y, h))] for y in (t + 1, t + 2) for h in (1, 2) if (c, "%d:%d" % (y, h)) in d]
    return max(vs) if vs else None


def near_miss(peak):
    return 1 if peak is not None and 4 <= peak <= 6 else 0


def soft_label(y, nm, w=0.5):
    return max(y, w * nm)


def drawdown_in_window(prices, infl, t, fall=0.2):
    """1 when real share prices fall `fall` below their high of the 12
    months before, at some month of the window (t, t+2]; 0 otherwise or
    without the window's months."""
    months = sorted(k for k in prices if k in infl and prices[k] > 0)
    lev, acc = {}, 0.0
    prev = None
    for k in months:
        if prev is not None:
            acc += math.log(prices[k] / prices[prev]) - math.log(1 + infl[k] / 100.0) / 12.0
        lev[k] = acc
        prev = k
    win = [(y, m) for y in (t + 1, t + 2) for m in range(1, 13)]
    if any(k not in lev for k in win):
        return 0
    for (y, m) in win:
        hist = []
        for j in range(1, 13):
            yy, mm = (y, m - j) if m - j >= 1 else (y - 1, m - j + 12)
            if (yy, mm) in lev:
                hist.append(lev[(yy, mm)])
        if hist and 1 - math.exp(lev[(y, m)] - max(hist)) >= fall:
            return 1
    return 0


def compare_soft(rows, inputs, test_years=range(1990, 2016), gap=4, w=0.5):
    """Gain of model B (fitted on max(y, w x near miss)) over model A
    (fitted on y), both with offset + intercept + inputs, scored on y."""
    gains = defaultdict(list)
    for ty in test_years:
        tr, te = fold(rows, ty, gap)
        if not te or len(tr) < 50 or sum(r["y"] for r in tr) < 3:
            continue
        X, Xte = design(tr, inputs, tr), design(te, inputs, tr)
        o, ote = np.array([r["o"] for r in tr]), np.array([r["o"] for r in te])
        ba = fit_logit(X, np.array([r["y"] for r in tr]), o)
        bb = fit_logit(X, np.array([soft_label(r["y"], r["nm"], w) for r in tr]), o)
        pa = expit(ote + Xte @ ba)
        pb = expit(ote + Xte @ bb)
        for r, a, b in zip(te, pa, pb):
            gains[ty].append(logloss(a, r["y"]) - logloss(b, r["y"]))
    return {"gain": block_interval(gains) if gains else {"mean": None, "rows": 0}}


def run_l3(run="t182-rel"):
    d = read_romer()
    db = read_series(["markets/share_prices", "economy/inflation_monthly", "finance/credit_gap",
                      "finance/dsr_private", "finance/real_house_prices"])
    xs = l1_inputs(db)
    sp, inf = db["markets/share_prices"], db["economy/inflation_monthly"]
    rows = []
    for r in read_rows(run, "banking_crisis"):
        c, t = r["c"], r["year"]
        if c not in ROMER_ISO.values() or t > 2015:
            continue
        pk = window_peak(d, c, t)
        if pk is None:
            continue
        r = dict(r, peak=pk, nm=near_miss(pk) if r["y"] == 0 else 0,
                 gap=last_known(db["finance/credit_gap"].get(c, {}), t),
                 dsr=last_known(db["finance/dsr_private"].get(c, {}), t),
                 house=change3(db["finance/real_house_prices"].get(c, {}), t, log=True),
                 xlow=(xs.get((c, t)) or {}).get("x_low"))
        prices = {k: v for k, (v, _) in sp.get(c, {}).items()}
        infl = {k: v for k, (v, _) in inf.get(c, {}).items()}
        r["nm_live"] = drawdown_in_window(prices, infl, t) if r["y"] == 0 else 0
        rows.append(r)
    inputs = ["gap", "dsr", "house", "xlow"]
    out = {"rows": len(rows), "onsets": int(sum(r["y"] for r in rows)),
           "near_misses_romer": sum(r["nm"] for r in rows), "near_misses_live": sum(r["nm_live"] for r in rows)}
    prim = compare_soft(rows, inputs)
    prim["pass"] = bool(prim["gain"].get("lo") is not None and prim["gain"]["lo"] > 0)
    out["primary (Romer near misses)"] = prim
    live = compare_soft([dict(r, nm=r["nm_live"]) for r in rows], inputs)
    live["pass"] = bool(live["gain"].get("lo") is not None and live["gain"]["lo"] > 0)
    out["secondary (live drawdown near misses)"] = live
    return out


if __name__ == "__main__":
    trial = sys.argv[1] if len(sys.argv) > 1 else "L1"
    run = sys.argv[sys.argv.index("--run") + 1] if "--run" in sys.argv else "t182-rel"
    res = {"L1": run_l1, "L2": run_l2, "L3": run_l3}[trial](run)
    print(json.dumps(res, indent=1, default=float))
