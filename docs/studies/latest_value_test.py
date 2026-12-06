"""Tests for latest_value.py (bnm-7yg.8.11 step 3).

  python3 -I docs/studies/latest_value_test.py
"""
import importlib.util
import math
import os
import unittest

import numpy as np

HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("latest_value", os.path.join(HERE, "latest_value.py"))
lv = importlib.util.module_from_spec(spec)
spec.loader.exec_module(lv)


class Readings(unittest.TestCase):
    def test_the_fall_is_minus_the_log_change_over_12_months_as_published(self):
        s = [(100, 101, 1.0), (112, 113, 0.5), (113, 130, 0.25)]
        self.assertAlmostEqual(lv.fx_fall(s, 120), math.log(2.0))
        self.assertIsNone(lv.fx_fall(s, 130), "the latest period, 113, has no period 101")
        self.assertIsNone(lv.fx_fall(s, 112), "the later period is not published yet")

    def test_a_fall_needs_the_period_a_year_before(self):
        self.assertIsNone(lv.fx_fall([(112, 113, 0.5)], 120))

    def test_debt_is_log1p_of_the_latest_published(self):
        s = [(100, 109, 30.0), (112, 121, 60.0)]
        self.assertAlmostEqual(lv.debt(s, 115), math.log1p(30.0))
        self.assertAlmostEqual(lv.debt(s, 121), math.log1p(60.0))
        self.assertIsNone(lv.debt(s, 105))


def world(n_origins=40, per=30, seed=3):
    rng = np.random.default_rng(seed)
    place, origin, y, x = [], [], [], []
    for k in range(n_origins):
        o = (1980 + k) * 12 + 11
        for u in range(per):
            v = rng.normal()
            place.append(f"U{u:02d}")
            origin.append(o)
            x.append(v)
            y.append(rng.random() < 1 / (1 + math.exp(-(-2.5 + 1.5 * v))))
    return {"place": place, "origin": np.array(origin), "y": np.array(y), "x": np.array(x)}


class Causal(unittest.TestCase):
    def test_p_rises_with_the_reading_and_is_issued_only_in_the_window(self):
        d = world()
        p = lv.causal(d["origin"], d["y"], d["x"])
        yrs = d["origin"] // 12
        self.assertTrue(np.isnan(p[yrs < 2003]).all())
        m = ~np.isnan(p)
        self.assertTrue(m.any())
        for o in set(d["origin"][m]):
            te = d["origin"] == o
            order = np.argsort(d["x"][te])
            self.assertTrue((np.diff(p[te][order]) > 0).all(), "p rises with x within each origin")

    def test_rows_not_resolved_by_the_origin_are_not_read(self):
        d = world()
        p = lv.causal(d["origin"], d["y"], d["x"])
        o = 2010 * 12 + 11
        late = d["origin"] > o - lv.LAG
        y2 = d["y"].copy()
        y2[late] = ~y2[late]
        p2 = lv.causal(d["origin"], y2, d["x"])
        te = d["origin"] == o
        self.assertTrue(np.allclose(p[te], p2[te]))

    def test_the_input_scale_does_not_matter(self):
        d = world()
        p = lv.causal(d["origin"], d["y"], d["x"])
        p2 = lv.causal(d["origin"], d["y"], 7.0 * d["x"] + 3.0)
        m = ~np.isnan(p)
        self.assertTrue(np.allclose(p[m], p2[m], atol=1e-9))

    def test_a_row_without_a_reading_is_not_issued_or_trained_on(self):
        d = world()
        x = d["x"].copy()
        x[::7] = np.nan
        p = lv.causal(d["origin"], d["y"], x)
        self.assertTrue(np.isnan(p[::7]).all())

    def test_fewer_than_five_onsets_known_issues_nothing(self):
        d = world()
        y = np.zeros_like(d["y"])
        self.assertTrue(np.isnan(lv.causal(d["origin"], y, d["x"])).all())


class Verdict(unittest.TestCase):
    def test_beats_needs_the_interval_above_zero_and_a_brier_gain(self):
        self.assertTrue(lv.beats((0.01, 0.001, 0.02), 0.001))
        self.assertFalse(lv.beats((0.01, -0.001, 0.02), 0.001))
        self.assertFalse(lv.beats((0.01, 0.001, 0.02), -0.001))


if __name__ == "__main__":
    unittest.main()
