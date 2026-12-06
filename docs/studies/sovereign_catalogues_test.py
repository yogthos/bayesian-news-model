"""Tests for sovereign_catalogues.py (bnm-7yg.8.11 step 2a).

  python3 -I docs/studies/sovereign_catalogues_test.py
"""
import importlib.util
import os
import unittest

HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location("sovereign_catalogues", os.path.join(HERE, "sovereign_catalogues.py"))
sc = importlib.util.module_from_spec(spec)
spec.loader.exec_module(sc)

EDN = '''{:countries
 [{:iso2 "CI", :iso3 "CIV", :name "Ivory Coast", :names ["Ivory Coast" "Cote d'Ivoire"]}
  {:iso2 "BA", :iso3 "BIH", :name "Bosnia and Herzegovina", :names ["Bosnia and Herzegovina"]}
  {:iso2 "CW", :iso3 "CUW", :name "Curacao", :names ["Curacao"]}]}'''


class Names(unittest.TestCase):
    def setUp(self):
        self.table = sc.name_table(EDN)

    def test_names_match_without_accents_case_or_ampersands(self):
        self.assertEqual(sc.to_iso("Côte d'Ivoire", self.table), "CIV")
        self.assertEqual(sc.to_iso("Bosnia & Herzegovina", self.table), "BIH")
        self.assertEqual(sc.to_iso("Curaçao", self.table), "CUW")

    def test_the_databases_own_spellings(self):
        for name, iso in (("Côte d\u2019Ivoire", "CIV"), ("Dem. Rep. of Congo (Kinshasa)", "COD"),
                          ("USSR/Russian Federation", "RUS"), ("eSwatini (Swaziland)", "SWZ"), ("The Gambia", "GMB")):
            self.assertEqual(sc.to_iso(name, {}), iso, name)

    def test_an_unknown_name_is_none(self):
        self.assertIsNone(sc.to_iso("Czechoslovakia", self.table))


class Onsets(unittest.TestCase):
    def test_an_onset_starts_each_run_of_years_in_default(self):
        years = {1980: 0.0, 1981: 5.0, 1982: 3.0, 1983: 0.0, 1990: 1.0}
        self.assertEqual(sc.default_onsets(years), {1981, 1990})

    def test_runs_start(self):
        self.assertEqual(sc.runs_start({1, 2, 5}), {1, 5})

    def test_agreement_within_a_year(self):
        self.assertEqual(sc.agree({"A": {2000, 2010}}, {"A": {2001}, "B": {2005}}, 1990, 2020), (1, 2))


if __name__ == "__main__":
    unittest.main()
