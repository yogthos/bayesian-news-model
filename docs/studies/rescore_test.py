"""Tests for rescore.py (sovereign step 2b).

  python3 -I docs/studies/rescore_test.py
"""
import importlib.util
import os
import tempfile
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("rescore", os.path.join(HERE, "rescore.py"))
rs = importlib.util.module_from_spec(spec)
spec.loader.exec_module(rs)


def write(repo, run, kind, lines):
    d = os.path.join(repo, "data/runs", run, kind)
    os.makedirs(d)
    with open(os.path.join(d, "forecasts.tsv"), "w") as fh:
        fh.write("".join("\t".join(l) + "\n" for l in lines))


class Rescore(unittest.TestCase):
    def test_a_runs_p_takes_b_runs_outcome_on_shared_rows_only(self):
        with tempfile.TemporaryDirectory() as t:
            repo, out = os.path.join(t, "repo"), os.path.join(t, "out")
            write(repo, "a", "k", [("year", "FRA", "35", "0.1", "false"),
                                   ("year", "DEU", "35", "0.2", "true")])
            write(repo, "b", "k", [("year", "FRA", "35", "0.9", "true"),
                                   ("year", "ITA", "35", "0.5", "false")])
            rs.main(repo, "a", "b", "k", out, "a-on-b")
            got = open(os.path.join(out, "data/runs/a-on-b/k/forecasts.tsv")).read()
            self.assertEqual(got, "year\tFRA\t35\t0.1\ttrue\n")
            self.assertTrue(os.path.exists(os.path.join(out, "data/runs/b/k/forecasts.tsv")))


if __name__ == "__main__":
    unittest.main()
