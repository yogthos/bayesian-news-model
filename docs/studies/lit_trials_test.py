"""Tests for docs/studies/lit_trials.py (trials L1-L3, docs/CALIBRATION.md,
"Three literature trials").
    uv run --no-project --with numpy python -I docs/studies/lit_trials_test.py
"""
import math
import os
import sys
import unittest
from collections import defaultdict

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import numpy as np  # noqa: E402
import lit_trials as lt  # noqa: E402


class HP(unittest.TestCase):
    def test_line_is_its_own_trend(self):
        xs = [1.0 + 0.5 * i for i in range(15)]
        self.assertAlmostEqual(lt.hp_last(xs, 5000.0), xs[-1], places=6)

    def test_zero_lambda_is_the_data(self):
        xs = [3.0, 1.0, 4.0, 1.0, 5.0]
        self.assertAlmostEqual(lt.hp_last(xs, 0.0), 5.0, places=9)

    def test_large_lambda_tends_to_the_ols_line(self):
        xs = [0.0, 2.0, 0.0, 2.0, 0.0, 2.0]
        t = np.arange(6.0)
        b, a = np.polyfit(t, xs, 1)
        self.assertAlmostEqual(lt.hp_last(xs, 1e9), a + b * 5, places=3)


class Vol(unittest.TestCase):
    def test_july_to_june_window(self):
        # returns 0 everywhere except +-0.1 alternating in Jul 2000 - Jun 2001
        r = {}
        for y in (1999, 2000, 2001):
            for m in range(1, 13):
                r[(y, m)] = 0.0
        months = [(2000, m) for m in range(7, 13)] + [(2001, m) for m in range(1, 7)]
        for i, k in enumerate(months):
            r[k] = 0.1 if i % 2 == 0 else -0.1
        s = lt.annual_vol(r, 2001, clip=None)
        self.assertAlmostEqual(s, np.std([0.1, -0.1] * 6, ddof=1) * math.sqrt(12), places=9)
        self.assertAlmostEqual(lt.annual_vol(r, 2000, clip=None), 0.0, places=12)

    def test_needs_ten_months(self):
        r = {(2001, m): 0.01 * m for m in range(1, 7)}
        r.update({(2000, m): 0.0 for m in range(7, 10)})  # 9 months
        self.assertIsNone(lt.annual_vol(r, 2001, clip=None))

    def test_real_returns_deflate_by_a_twelfth_of_the_yearly_rate(self):
        p = {(2000, 1): 100.0, (2000, 2): 110.0}
        pi = {(2000, 2): 12.0}
        r = lt.real_returns(p, pi)
        self.assertAlmostEqual(r[(2000, 2)], math.log(1.1) - math.log(1.12) / 12, places=12)
        self.assertNotIn((2000, 1), r)


class Deviations(unittest.TestCase):
    def test_low_and_high_parts_one_sided(self):
        sig = {y: 0.2 for y in range(1980, 2000)}
        sig[1996] = 0.1  # calm years below trend
        sig[1997] = 0.1
        sig[1999] = 0.4  # a jump above trend
        d = lt.deviations(sig, lam=5000.0, min_years=10)
        # the trend at 1996 uses data only to 1996
        self.assertAlmostEqual(d[1996]["tau"], lt.hp_last([sig[y] for y in range(1980, 1997)], 5000.0))
        self.assertLess(d[1997]["low"], 0.0)
        self.assertEqual(d[1997]["high"], 0.0)
        self.assertGreater(d[1999]["high"], 0.0)
        self.assertNotIn(1985, d)  # fewer than 10 years before it

    def test_moving_means(self):
        d = {y: {"low": -0.1 if y >= 1996 else 0.0, "high": 0.0} for y in range(1990, 2001)}
        self.assertAlmostEqual(lt.mean_part(d, 2000, "low", 5), -0.1)
        self.assertAlmostEqual(lt.mean_part(d, 1997, "low", 5), -0.04)
        self.assertIsNone(lt.mean_part({2000: {"low": -0.1}}, 2000, "low", 5))


class Logit(unittest.TestCase):
    def test_recovers_a_slope_over_an_offset(self):
        rng = np.random.default_rng(1)
        n = 20000
        x = rng.normal(size=n)
        o = rng.normal(-2.0, 0.5, size=n)
        p = 1 / (1 + np.exp(-(o + 0.3 + 0.8 * x)))
        y = (rng.random(n) < p).astype(float)
        X = np.column_stack([np.ones(n), x])
        b = lt.fit_logit(X, y, o)
        self.assertAlmostEqual(b[0], 0.3, delta=0.06)
        self.assertAlmostEqual(b[1], 0.8, delta=0.06)

    def test_separable_data_stay_finite_and_bounded(self):
        # a perfectly separating binary input with few onsets: plain Newton diverges
        x = np.array([0.0] * 200 + [1.0] * 5)
        y = np.array([0.0] * 200 + [1.0] * 5)
        X = np.column_stack([np.ones(len(x)), x, x * x])  # collinear interaction too
        import warnings
        with warnings.catch_warnings():
            warnings.simplefilter("error")
            b = lt.fit_logit(X, y, np.full(len(x), -3.0))
            b2 = lt.fit_logit(X, y, np.full(len(x), -3.0), iters=500)
        self.assertTrue(np.all(np.isfinite(b)))
        self.assertLess(np.max(np.abs(b[1:])), 5.0)
        self.assertLess(np.max(np.abs(b - b2)), 1e-6)  # converged, not drifting

    def test_extreme_offsets_do_not_overflow(self):
        import warnings
        with warnings.catch_warnings():
            warnings.simplefilter("error")
            p = lt.expit(np.array([-1000.0, 0.0, 1000.0]))
        self.assertTrue(0.0 < p[0] < 1e-6 and p[2] > 1 - 1e-6 and p[2] < 1.0)

    def test_the_objective_is_the_log_likelihood_at_extremes(self):
        # second review: eta clipped to 35 in the objective, not in the gradient
        X = np.ones((1, 1)); pen = np.array([0.0])
        self.assertAlmostEqual(lt.penalized_ll(np.array([1000.0]), X, np.array([0.0]), np.zeros(1), pen), -1000.0, places=6)
        X = np.array([[1.0, 2.0], [1.0, -1.0]]); y = np.array([0.0, 1.0]); o = np.array([400.0, -300.0])
        pen = np.array([1e-6, 1.0]); b = np.array([0.5, -0.3]); h = 1e-5
        p = lt.expit(o + X @ b)
        g = X.T @ (y - p) - pen * b
        num = [(lt.penalized_ll(b + h * e, X, y, o, pen) - lt.penalized_ll(b - h * e, X, y, o, pen)) / (2 * h) for e in np.eye(2)]
        np.testing.assert_allclose(num, g, rtol=1e-6, atol=1e-6)

    def test_fractional_labels(self):
        X = np.ones((4, 1))
        b = lt.fit_logit(X, np.array([0.5, 0.5, 0.5, 0.5]), np.zeros(4))
        self.assertAlmostEqual(b[0], 0.0, places=6)


class Folds(unittest.TestCase):
    def test_gap_of_four_years(self):
        rows = [{"year": y} for y in range(1980, 2000)]
        tr, te = lt.fold(rows, 1995, gap=4)
        self.assertEqual(max(r["year"] for r in tr), 1991)
        self.assertEqual({r["year"] for r in te}, {1995})

    def test_placebo_is_the_next_country_with_data(self):
        xs = {("AAA", 2000): 1.0, ("BBB", 2000): 2.0, ("DDD", 2000): 4.0}
        pl = lt.placebo(xs)
        self.assertEqual(pl[("AAA", 2000)], 2.0)
        self.assertEqual(pl[("BBB", 2000)], 4.0)
        self.assertEqual(pl[("DDD", 2000)], 1.0)  # wraps

    def test_block_bootstrap_is_reproducible(self):
        g = {1990: [0.1, 0.2], 1991: [-0.1], 1992: [0.3]}
        a = lt.block_interval(g, draws=200, seed=1)
        b = lt.block_interval(g, draws=200, seed=1)
        self.assertEqual(a, b)
        self.assertLessEqual(a["lo"], a["mean"])
        self.assertLessEqual(a["mean"], a["hi"])


class Rows(unittest.TestCase):
    def test_year_rows_keep_december_countries_with_outcomes(self):
        lines = ["year\tUSA\t23999\t0.1\ttrue",       # 1999-12
                 "year\tUSA\t23998\t0.1\tfalse",      # not December
                 "year\tr/asia\t23999\t0.1\tfalse",   # not a country
                 "year\tFRA\t23999\t0.2\t",           # no outcome yet
                 "year\tDEU\t23999\t0.5\tfalse",      # the warm-up prior
                 "quarter-lead\tUSA\t23999\t0.1\ttrue"]
        rows = lt.year_rows(lines)
        self.assertEqual([(r["c"], r["year"], r["y"]) for r in rows], [("USA", 1999, 1.0)])
        self.assertAlmostEqual(rows[0]["o"], math.log(0.1 / 0.9))


class Zones(unittest.TestCase):
    def test_real_time_cutoff_uses_only_known_years(self):
        hist = [float(i) for i in range(100)]
        self.assertAlmostEqual(lt.cutoff(hist, 0.8), np.quantile(hist, 0.8))
        self.assertIsNone(lt.cutoff(hist[:10], 0.8, min_n=20))


class Drivers(unittest.TestCase):
    def test_holm(self):
        self.assertEqual(lt.holm([0.01, 0.04]), [0.02, 0.04])
        self.assertEqual(lt.holm([0.04, 0.01]), [0.04, 0.02])

    def test_l1_inputs_read_only_what_was_known(self):
        sp, inf = defaultdict(dict), defaultdict(dict)
        for y in range(1960, 2001):
            for m in range(1, 13):
                pend = "%04d-%02d-28" % (y, m)
                known = "%04d-%02d-28" % (y + (m == 12), m % 12 + 1)
                v = 100.0 * (1.01 ** (12 * (y - 1960) + m)) * (1.05 if m % 2 else 0.95)
                sp["AAA"][(y, m)] = (v, known)
                inf["AAA"][(y, m)] = (2.0, known)
        db = {"markets/share_prices": sp, "economy/inflation_monthly": inf}
        xs = lt.l1_inputs(db)
        self.assertIn(("AAA", 2000), xs)
        # December 2000's own month is known only in January 2001: the 2000 value
        # cannot depend on it, so changing it leaves the input as it was
        sp["AAA"][(2000, 12)] = (1.0, "2001-01-28")
        self.assertEqual(lt.l1_inputs(db)[("AAA", 2000)], xs[("AAA", 2000)])


class Coef(unittest.TestCase):
    def test_the_reported_coefficient_is_the_inputs_not_its_missing_flag(self):
        rng = np.random.default_rng(2)
        rows = []
        for y in range(1970, 2001):
            for i in range(60):
                x = float(rng.normal())
                p = 1 / (1 + np.exp(-(-2.0 + 1.0 * x)))
                rows.append({"c": "C%02d" % i, "year": y, "o": -2.0, "y": float(rng.random() < p),
                             "x": x if i % 3 else None})
        res = lt.evaluate(rows, ["x"], test_years=range(1990, 2001))
        b = lt.summary(res, "+")["coef_mean"]
        self.assertAlmostEqual(b, 1.0, delta=0.25)


class DriverStability(unittest.TestCase):
    def test_rare_interaction_beside_its_parts_stays_bounded(self):
        import warnings
        rng = np.random.default_rng(4)
        rows = []
        for y in range(1970, 2016):
            for i in range(50):
                zb = int(rng.random() < 0.15)
                zh = int(rng.random() < 0.15)
                yy = float(rng.random() < (0.6 if zb and zh else 0.03))
                rows.append({"c": "C%02d" % i, "year": y, "o": -3.0 + 6.0 * rng.random(), "y": yy,
                             "zb": zb, "zh": zh, "zz": zb * zh if i % 4 else None})
        with warnings.catch_warnings():
            warnings.simplefilter("error")
            res = lt.evaluate(rows, ["zz"], ("zb", "zh"))
            soft = lt.compare_soft([dict(r, nm=int(r["zb"])) for r in rows], ["zb", "zh"])
        self.assertTrue(np.all(np.abs(res["coefs"]) < 10))
        self.assertTrue(abs(res["gain"]["mean"]) < 0.5)
        self.assertTrue(abs(soft["gain"]["mean"]) < 0.5)


class L2(unittest.TestCase):
    def test_three_year_change_at_the_same_period(self):
        ser = {(1997, 6): (10.0, "1997-09-30"), (2000, 6): (19.0, "2000-09-30"),
               (2000, 9): (25.0, "2001-01-15")}  # September 2000 not known by December
        self.assertAlmostEqual(lt.change3(ser, 2000), 9.0)
        self.assertIsNone(lt.change3(ser, 1999))

    def test_zones_use_cutoffs_from_years_before(self):
        # 30 countries x 25 years of growth; country Z is far above in 2000 only
        credit, price = {}, {}
        for i in range(30):
            c = "C%02d" % i
            for y in range(1975, 2001):
                credit[(c, y)] = float(i % 10)
                price[(c, y)] = float((i * 7) % 10)
        credit[("C05", 2000)] = 100.0
        price[("C05", 2000)] = 100.0
        z = lt.zones(credit, price, q_credit=0.8, q_price=2 / 3, min_years=20)
        self.assertEqual(z[("C05", 2000)], 1)
        self.assertNotIn(("C05", 1980), z)  # fewer than 20 years known
        self.assertEqual(z[("C01", 2000)], 0)

    def test_global_share(self):
        z = {("A", 2000): 1, ("B", 2000): 0, ("C", 2000): 0, ("D", 2000): 1}
        zz = {("A", 2000): 0, ("B", 2000): 1}
        g = lt.global_share([z, zz])
        self.assertAlmostEqual(g[2000], 3 / 4)

    def test_time_shift_placebo(self):
        g = {1990: 0.1, 2000: 0.5}
        self.assertEqual(lt.shift(g, 10), {2000: 0.1, 2010: 0.5})


class L3(unittest.TestCase):
    def test_peak_in_the_window_and_near_miss_bands(self):
        d = {("FRA", "1995:1"): 2, ("FRA", "1996:2"): 5, ("FRA", "1997:1"): 6, ("FRA", "1998:1"): 9}
        self.assertEqual(lt.window_peak(d, "FRA", 1994), 5)   # years 1995-1996
        self.assertEqual(lt.window_peak(d, "FRA", 1995), 6)   # 1996-1997
        self.assertEqual(lt.window_peak(d, "FRA", 1996), 9)   # 1997-1998
        self.assertIsNone(lt.window_peak(d, "DEU", 1996))
        self.assertEqual(lt.near_miss(5), 1)
        self.assertEqual(lt.near_miss(3), 0)
        self.assertEqual(lt.near_miss(7), 0)

    def test_fractional_target(self):
        self.assertEqual(lt.soft_label(1.0, 1), 1.0)
        self.assertEqual(lt.soft_label(0.0, 1), 0.5)
        self.assertEqual(lt.soft_label(0.0, 0), 0.0)

    def test_live_near_miss_is_a_20pct_real_fall_without_onset(self):
        p = {(1999, m): 100.0 for m in range(1, 13)}
        p.update({(2000, m): 100.0 for m in range(1, 13)})
        p.update({(2001, m): 100.0 for m in range(1, 13)})
        p[(2001, 5)] = 75.0
        infl = {k: 0.0 for k in p}
        self.assertEqual(lt.drawdown_in_window(p, infl, 1999), 1)  # window 2000-2001
        self.assertEqual(lt.drawdown_in_window(p, infl, 2001), 0)  # no data for 2002-2003
        p[(2001, 5)] = 85.0
        self.assertEqual(lt.drawdown_in_window(p, infl, 1999), 0)

    def test_compare_scores_both_on_the_binary_label(self):
        rng = np.random.default_rng(3)
        rows = []
        for y in range(1970, 2001):
            for i in range(40):
                x = float(rng.normal())
                rows.append({"c": "C%02d" % i, "year": y, "o": -2.5, "x": x,
                             "y": float(rng.random() < 1 / (1 + np.exp(2.5 - x))), "nm": int(rng.random() < 0.1)})
        res = lt.compare_soft(rows, ["x"], test_years=range(1990, 2001))
        self.assertIn("mean", res["gain"])
        self.assertGreater(res["gain"]["rows"], 0)


if __name__ == "__main__":
    unittest.main()
