(ns bnm.economic-events-test
  (:require [bnm.economic-events :as ee]
            [bnm.named :as nm]
            [bnm.political-gauges :as pg]
            [bnm.releases]
            [bnm.slow-train :as st]
            [clojure.java.io :as io]
            [clojure.test :refer [deftest is testing]]))

(deftest inflation-crises
  ;; consumer prices up 40% or more in the year; a run of such years is one
  ;; crisis, from its first year
  (is (= #{1990 1999} (ee/inflation-crises {1988 10.0 1989 25.0 1990 45.0 1991 300.0 1992 60.0 1993 12.0 1999 41.0})))
  (is (= #{} (ee/inflation-crises {2000 39.9}))))

(deftest bnm-96j-inflation-barred-months
  ;; a run's later years and the year after it cannot start a run: their
  ;; Januaries are barred, every year after one of 40% or more
  (let [infl {1988 10.0 1989 25.0 1990 45.0 1991 300.0 1992 60.0 1993 12.0 1994 41.0}]
    (is (= #{(* 12 1991) (* 12 1992) (* 12 1993) (* 12 1995)} (ee/inflation-barred infl)))
    (is (empty? (filter (ee/inflation-barred infl) (map #(* 12 %) (ee/inflation-crises infl))))
        "no onset of the rule falls on a barred month")))

(deftest growth-collapses
  ;; growth of output per head more than two standard deviations below the
  ;; country's own previous twenty years (at least fifteen of them), and
  ;; negative; once in five years
  (let [steady (into {} (for [y (range 1960 1981)] [y (* 100.0 (Math/exp (* 0.02 (- y 1960))) (if (odd? y) 1.003 0.997))]))
        hit (assoc steady 1981 (* (steady 1980) 0.95) 1982 (* (steady 1980) 0.93))]
    (is (= #{1981} (ee/growth-collapses hit)) "a fall of 5% after steady 2% growth; 1982 is the same episode")
    (is (= #{} (ee/growth-collapses steady)))
    (is (= #{} (ee/growth-collapses (select-keys hit (range 1975 1983)))) "too short a past to judge")))

(deftest sovereign-crises-joined
  ;; Laeven-Valencia's and Reinhart-Rogoff's dates, the same default dated a
  ;; year apart counted once
  (is (= #{1982 2001} (ee/join #{1982 2001} #{1983 2002})))
  (is (= #{1982 1990} (ee/join #{1982} #{1990}))))

(deftest food-price-shocks
  ;; twelve-month food inflation of 15% or more and 10 points above its
  ;; own previous five years' mean, by quarter; once a year
  (let [calm (into {} (for [q (range 8000 8020)] [q 3.0]))
        shock (assoc calm 8020 20.0 8021 22.0)]
    (is (= #{8020} (ee/food-shocks shock)))
    (is (= #{} (ee/food-shocks calm)))
    (is (= #{} (ee/food-shocks (assoc (into {} (for [q (range 8000 8020)] [q 12.0])) 8020 18.0)))
        "only 6 points above its own mean")))

(deftest a-catalogue-in-the-lattice-s-form
  ;; annual onsets at the year's first month, busy that year, covered from
  ;; the first year the rule can judge to the last with data, known 18
  ;; months on
  (let [cat (ee/catalogue {"AAA" {:onsets #{1990} :from 1975 :through 2020}})]
    (is (= [(* 12 1990)] (vec (get-in cat [:onsets "AAA"]))))
    (is (= (* 12 1975) (get-in cat [:from "AAA"])))
    (is (= (+ 11 (* 12 2020)) (get-in cat [:through "AAA"])))
    (is (contains? (get-in cat [:busy "AAA"]) (+ 5 (* 12 1990))))
    (is (= 18 (:known-lag cat)))))

(deftest spending-led-consolidations
  ;; the balance improves by 1.5 points of GDP or more and spending falls by
  ;; a point or more: the spending cuts that drive unrest (Ponticelli &
  ;; Voth), at Alesina & Ardagna's threshold; once in three years
  (let [bal {2009 -15.4 2010 -11.4 2011 -10.5 2012 -9.3 2013 -13.6 2014 -3.8}
        exp {2009 54.8 2010 53.1 2011 55.1 2012 57.9 2013 63.9 2014 51.5}]
    (is (= #{2010 2014} (ee/consolidations bal exp)) "Greece: 2010 (+4.0, -1.7) and 2014 (+9.8, -12.4)")
    (is (= #{} (ee/consolidations {2000 -5.0 2001 -3.0} {2000 40.0 2001 40.5})) "a tax-led one is not")))

(deftest runs-start-a-crisis
  (is (= #{1982 1990} (ee/onsets-of-runs #{1982 1983 1984 1990}))))

(deftest quarterly-food-onsets-not-before-their-data
  ;; bnm-56c.32: the quarterly rule reads each quarter's last month with
  ;; data, so the onset is dated at that month, never the quarter's first
  (let [calm (into {} (for [m (range 24000 24060)] [m 3.0]))
        shock (assoc calm 24060 3.0 24061 3.0 24062 20.0)]
    (is (= #{24062} (ee/quarterly-food-onsets shock)) "the quarter 8020's value is March's: dated March")
    (is (= #{24060} (ee/quarterly-food-onsets (assoc calm 24060 20.0))) "a quarter with one month: that month")
    (is (every? (fn [o] (contains? shock o)) (ee/quarterly-food-onsets shock)))
    (is (= (set (map #(+ 2 (* 3 %)) (ee/food-shocks (into {} (for [[m x] (sort shock)] [(quot m 3) x])))))
           (ee/quarterly-food-onsets shock))
        "the same quarters as the rule by quarter")))

(deftest no-food-outcome-before-it-is-published
  ;; FAOSTAT publishes its monthly food CPIs quarterly (releases in
  ;; resources/bnm/releases.tsv). A month is read no earlier than the
  ;; release that carries it, and a month a release did not carry is not
  ;; read at that release's date.
  (let [rs (get (bnm.releases/read-releases) "faostat_cp")]
    (is (seq rs) "the table dates FAOSTAT's consumer price releases")
    (doseq [{:keys [published last-month release]} rs]
      (is (some? last-month) release)
      (is (>= (ee/food-known-at last-month) published) (str release ": its newest month not before it came out"))
      (is (> (ee/food-known-at (inc last-month)) published) (str release ": the next month not out at its date")))
    (is (= (+ 24000 ee/food-publication-lag) (ee/food-known-at 24000)))))

;; On the data (skipped without data/derived/econ-events.csv).

(def ^:private annual-data
  (delay (when (and (.exists (io/file "data/derived/econ-events.csv")) (.exists (io/file "data/slow/series.tsv")))
           (let [db (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv"))
                 annual (pg/read-annual)
                 cats (ee/read-catalogues)
                 units (sort (keys (get-in cats ["growth_collapse" :from])))
                 levels (into {} (for [u units] [u (ee/per-head-levels (get-in annual ["mad_gdppc" u] {}) db u)]))]
             {:cats cats :levels levels}))))

(deftest the-annual-rebuild-matches-the-catalogue
  ;; the per-head levels the quarterly rule's line reads are the annual
  ;; catalogue's: rebuilt, the rule gives its onsets exactly
  (when-let [{:keys [cats levels]} @annual-data]
    (let [{:keys [onsets from through]} (cats "growth_collapse")]
      (is (= 171 (count from)))
      (doseq [[u ms] onsets]
        (is (= (set (map #(quot % 12) ms))
               (set (filter #(<= (quot (from u) 12) % (quot (through u) 12)) (ee/growth-collapses (levels u)))))
            u)))))

(deftest catalogues-read-from-other-files
  ;; bnm-7yg.8.11: read-catalogues takes an events and a coverage file
  (let [dir (str (System/getProperty "java.io.tmpdir") "/bnm-ee-" (System/currentTimeMillis))
        ev (str dir "-ev.csv") cov (str dir "-cov.csv")]
    (spit ev "kind,iso,month,busy\nsovereign_default,AAA,24000,12\n")
    (spit cov "kind,iso,from,through\nsovereign_default,AAA,23640,24299\nsovereign_default,BBB,23640,24299\n")
    (let [c (get (ee/read-catalogues ev cov) "sovereign_default")]
      (is (= (sorted-set 24000) (get-in c [:onsets "AAA"])))
      (is (= (sorted-set) (get-in c [:onsets "BBB"])) "a covered place with no onset")
      (is (= 23640 (get-in c [:from "BBB"])))
      (is (= 18 (:known-lag c))))))

(deftest wdi-growth-chains-on-past-2025
  ;; 2 December 2026: the chain stopped at 2025 whatever WDI held
  (let [db {["AAA" "economy/gdp_per_capita"] {:period [(* 12 2024) (* 12 2025) (* 12 2026) (* 12 2027)]
                                              :value (mapv #(Math/log %) [100.0 110.0 121.0 133.1])}}
        lv (ee/per-head-levels {2024 50.0} db "AAA")]
    (is (< (Math/abs (- 66.55 (double (lv 2027)))) 1e-9))
    (is (nil? (lv 2028)))))

(deftest years-a-rule-cannot-read
  ;; inside a series' span, a year whose rule needs a missing year (its own
  ;; or the `lead` before it) is unknown, not calm (OPEN-BASELINE)
  (is (= #{} (ee/unknown-years #{2000 2001 2002 2003} 2)))
  (is (= #{2003 2004 2005 2006 2007} (ee/unknown-years #{2000 2001 2002 2004 2006 2007 2008} 2)))
  (is (= #{2003 2004} (ee/unknown-years #{2000 2001 2002 2004 2005} 1)))
  (is (= #{} (ee/unknown-years #{} 1))))

(deftest catalogues-read-their-gaps
  (let [dir (str (System/getProperty "java.io.tmpdir") "/bnm-ee-gaps-" (System/currentTimeMillis))
        ev (str dir "-ev.csv") cov (str dir "-cov.csv") gaps (str dir "-gaps.csv")]
    (spit ev "kind,iso,month,busy\ncurrency_crisis,AAA,24000,12\n")
    (spit cov "kind,iso,from,through\ncurrency_crisis,AAA,23640,24299\n")
    (spit gaps "kind,iso,from,through\ncurrency_crisis,AAA,24120,24143\n")
    (let [c (get (ee/read-catalogues ev cov gaps) "currency_crisis")]
      (is (= (into (sorted-set) (range 24120 24144)) (get-in c [:gaps "AAA"])))
      (is (nil? (get-in (get (ee/read-catalogues ev cov) "currency_crisis") [:gaps "AAA"]))))
    (is (= [["currency_crisis" "AAA" 24120 24143] ["currency_crisis" "AAA" 24168 24179]]
           (ee/gap-rows "currency_crisis" "AAA" #{2010 2011 2014})))))

(deftest growth-years-the-rule-cannot-read
  ;; the held builder writes these as econ-gaps rows too: a year whose level
  ;; or the year before's is missing, or with fewer than fifteen growth
  ;; years in the twenty before, is unknown, never calm
  (let [levels (set (remove #{1978} (range 1950 1980)))]
    (is (= #{1978 1979} (ee/growth-unknown levels 1966)))
    (is (= (set (range 1929 1966)) (ee/growth-unknown (set (concat [1913] (range 1950 1970))) 1929))
        "Maddison's benchmark years: unknown until fifteen growth years have built up, 1966")))

(deftest growth-gaps-of-a-unit
  ;; the years before the sixteenth after a unit's first level are span
  ;; lead, not gaps; a unit without levels has none
  (is (= #{} (ee/growth-gaps {})))
  (is (= #{1978 1979} (ee/growth-gaps (zipmap (remove #{1978} (range 1950 1980)) (repeat 1.0))))))
