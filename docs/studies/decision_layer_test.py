"""Tests for decision_layer.py (bnm-7yg.8.9, R4).

  python3 -I docs/studies/decision_layer_test.py
"""
import importlib.util
import os
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("decision_layer", os.path.join(HERE, "decision_layer.py"))
dl = importlib.util.module_from_spec(spec)
spec.loader.exec_module(dl)


class Thresholds(unittest.TestCase):
    def test_the_fit_minimizes_the_4_to_1_cost_lowest_on_a_tie(self):
        ps = [(0.30, True), (0.10, False), (0.50, False)]
        # t <= 0.10: 2 false alarms; t in (0.10, 0.30]: 1; above 0.30 the onset is missed (4)
        self.assertAlmostEqual(dl.fit_threshold(ps), 0.11)

    def test_the_pooled_fit_weights_kinds_equally(self):
        a = [(0.30, True)] + [(0.10, False)] * 99   # large kind: wants t <= 0.30
        b = [(0.05, True), (0.04, False)]            # small kind: wants t <= 0.05
        t = dl.fit_pooled([a, b])
        # t = 0.05: a 0.99, b 0 (mean 0.495); t in (0.10, 0.30]: a 0, b 2 (mean 1.0).
        # Pooled over rows, 0.11 would win (4/102 against 99/102).
        self.assertAlmostEqual(t, 0.05)

    def test_costs_per_kind_and_pooled(self):
        a = [(0.3, True), (0.1, False)]
        b = [(0.1, True), (0.3, False)]
        self.assertEqual(dl.kind_cost(a, 0.2), 0.0)
        self.assertEqual(dl.kind_cost(b, 0.2), 2.5)
        self.assertEqual(dl.pooled_cost([a, b], [0.2, 0.2]), 1.25)


class Interval(unittest.TestCase):
    def test_the_difference_resamples_years_for_every_kind_together(self):
        a = {2013: [(0.3, True)], 2014: [(0.1, True)]}
        b = {2013: [(0.1, False)], 2014: [(0.3, False)]}
        m, lo, hi = dl.pooled_diff([a, b], [0.2, 0.2], [0.05, 0.05], draws=200)
        # 0.2: a 2.0, b 0.5 (1.25); 0.05: a 0, b 1.0 (0.5); the difference is 0.2's cost minus 0.05's
        self.assertGreater(m, 0)
        self.assertLessEqual(lo, m)
        self.assertGreaterEqual(hi, m)

    def test_no_difference_has_a_zero_interval(self):
        a = {2013: [(0.3, True)], 2014: [(0.1, False)]}
        self.assertEqual(dl.pooled_diff([a], [0.2], [0.2], draws=50), (0.0, 0.0, 0.0))


class Waves(unittest.TestCase):
    def test_a_wave_is_a_rate_at_least_1_5_times_the_fit_mean(self):
        self.assertEqual(dl.waves([0.01, 0.03, 0.015, 0.0149], 0.01), [False, True, True, False])

    def test_c_is_fitted_on_the_cost_lowest_on_a_tie(self):
        # origins: (mean p ratio, wave)
        obs = [(1.2, False), (1.6, True), (2.5, True), (1.3, False)]
        self.assertAlmostEqual(dl.fit_c(obs), 1.35)


class Watch(unittest.TestCase):
    def test_precision_counts_onsets_in_each_origins_top_share(self):
        rows = [(1, "A", 0.9, True), (1, "B", 0.5, False), (1, "C", 0.1, True), (1, "D", 0.0, False)]
        self.assertAlmostEqual(dl.precision_at_budget(rows, 0.5), 0.5)
        self.assertAlmostEqual(dl.precision_at_budget(rows, 0.1), 1.0, msg="at least one")


if __name__ == "__main__":
    unittest.main()
