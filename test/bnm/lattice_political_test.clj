(ns bnm.lattice-political-test
  (:require [bnm.lattice-political :as lp]
            [bnm.political-gauges]
            [bnm.named :as nm]
            [bnm.known]
            [bnm.stocks :as sk]
            [clojure.test :refer [deftest is testing]]))

(deftest bnm-h8d-the-lattice-reads-the-penn-world-table-at-its-publication-lag
  ;; the quarters' political economy (PWT profit rate, labour share) went
  ;; missing at every September origin under the default 30 months'
  ;; staleness; the lattice reads bnm.named/publication-stale (36)
  (let [pwt (sk/series (for [y (range 2000 2024)] [(+ 11 (* 12 y)) (+ 11 (* 12 (+ y 2))) 0.1]))
        db {["X" "economy/profit_rate"] pwt ["X" "economy/labor_share"] pwt}
        sep (+ 8 (* 12 2024))
        [_ pe] (lp/political-economy-of db ["X"] [sep])]
    (is (= 0.1 (first (pe "X" sep))))))

(deftest bnm-pjg-6-the-delay-test-reads-the-year-row-a-year-later
  ;; the year gauges' annual rows are current revised downloads with an
  ;; assumed one-year lag; the delay test reads them `delay` years later
  (let [dec2010 (+ 11 (* 12 2010))]
    (is (= 2009 (lp/year-row-year dec2010 0)) "the base: the year before the one ended")
    (is (= 2008 (lp/year-row-year dec2010 1)))))

(deftest bnm-56c-23-the-year-row-reads-by-release
  ;; the year row gets the release table (per unit) and the origin's year
  (let [dec2014 (+ 11 (* 12 2014))
        o (lp/year-row-opts dec2014)]
    (is (= 2014 (:origin-year o)))
    (is (= 2010 (bnm.known/published (:releases o) "maddison" "USA" dec2014)))
    (is (= 1985 (bnm.known/read-year (:releases o) "nmc" "USA" (+ 11 (* 12 2000)) 1999)))))

(deftest bnm-x6o-each-slow-series-is-read-at-its-own-publication-lag
  ;; WDI's tertiary enrolment comes out 21 months after its year, so at a
  ;; December origin its newest value is 24 months old and {:stale 18}
  ;; refused it at every country and origin; each series is read at its own
  ;; lag (bnm.named/lag-stale)
  (let [annual (fn [lag] (sk/series (for [y (range 1990 2024)] [(+ 11 (* 12 y)) (+ 11 (* 12 y) lag) (double y)])))
        db {["X" "people/tertiary_enrolment"] (annual 21) ["X" "people/infant_mortality"] (annual 9)}
        r (lp/wdi-reader db #{})]
    (is (= 2008.0 (r "X" "people/tertiary_enrolment" 2010)) "the year published by December 2010")
    (is (= 2009.0 (r "X" "people/infant_mortality" 2010)) "nine months' lag")
    (is (nil? (r "X" "people/tertiary_enrolment" 2030)) "a series that stopped still goes stale"))
  (testing "the Penn World Table between editions"
    ;; editions years apart: in 2023-24 the newest year, 2019, was four and
    ;; five years old, past 36 months, and the political economy went missing
    (let [pwt (sk/series (for [y (range 2000 2020)] [(+ 11 (* 12 y)) (+ 0 (* 12 2021)) 0.1]))
          db {["X" "economy/profit_rate"] pwt ["X" "economy/labor_share"] pwt}
          dec24 (+ 11 (* 12 2024))
          [_ pe] (lp/political-economy-of db ["X"] [dec24])]
      (is (= 0.1 (first (pe "X" dec24)))))))

(deftest bnm-56c-36-leading-gauges-are-read-at-their-availability-date
  ;; the leading gauges (docs/LEADING.md "Priors") read each value only once
  ;; it is published: a December value out in January is not read at the
  ;; December origin, which reads November's against the November before
  (let [m (fn [y mo] (+ (dec mo) (* 12 y)))
        monthly (fn [lag f] (sk/series (for [y (range 2000 2010) mo (range 1 13)] [(m y mo) (+ (m y mo) lag) (f y mo)])))
        db {["USA" "finance/spread_baa"] (monthly 1 (fn [y mo] (+ y (/ mo 100.0))))
            ["USA" "finance/curve_10y3m"] (monthly 0 (fn [y mo] (- mo)))
            ["world" "finance/vix"] (monthly 0 (fn [y _] (* 0.1 y)))
            ["world" "food/price_index"] (monthly 1 (fn [y _] (* 0.2 y)))
            ["X" "food/imports_share"] (sk/series [[(m 2005 12) (m 2006 9) 10.0]])}
        [names f] (nm/leading db)
        dec07 (m 2007 12)
        v (zipmap names (f "X" dec07))]
    (is (< (Math/abs (- 1.0 (:baa12 v))) 1e-9) "Nov 2007 less Nov 2006, not December's")
    (is (= -12.0 (:us-curve v)) "December's curve, published that month")
    (is (< (Math/abs (- 0.1 (:vix12 v))) 1e-9))
    (is (< (Math/abs (- 0.2 (:world-food12 v))) 1e-9))
    (is (< (Math/abs (- 2.0 (:food12-x-imports v))) 1e-9))
    (testing "nothing published after the origin, and a stopped quote series goes stale"
      (is (nil? (:baa12 (zipmap names (f "X" (m 2000 6))))) "no year of history yet")
      (is (nil? (:us-curve (zipmap names (f "X" (m 2010 6)))))))))

(deftest bnm-56c-36-leading-gauges-and-priors-by-kind
  ;; which kind reads which gauge where, and the priors fixed from theory
  ;; before any run (docs/LEADING.md "Priors")
  (is (= {:quarter-lead [:baa12 :vix12] :year [:baa12 :us-curve :vix12]} (lp/leading-sets "market_crash")))
  (is (= [:baa12 :us-curve :vix12] (get-in lp/leading-sets ["growth_collapse" :quarter-lead])))
  (is (= [:world-food12 :food12-x-imports] (get-in lp/leading-sets ["food_price_shock" :year])))
  (is (nil? (lp/leading-sets "coup")))
  (is (= {:baa12 [0.5 0.0625] :us-curve [-0.4 0.0625] :vix12 [0.25 0.0625]} (lp/leading-priors "market_crash")))
  (is (= {:baa12 [0.4 0.0625] :us-curve [-0.3 0.0625] :vix12 [0.3 0.0625]} (lp/leading-priors "growth_collapse")))
  (is (= {:food12-x-imports [0.5 0.0625] :world-food12 [0.3 0.0625]} (lp/leading-priors "food_price_shock")))
  (testing "the priors at a scale: those of the names it reads"
    (is (= {:us-curve [-0.4 0.0625] :baa12 [0.5 0.0625] :vix12 [0.25 0.0625]}
           (lp/named-prior-at "market_crash" [:credit3 :us-curve :baa12 :vix12])))
    (is (= {:world-food12 [0.3 0.0625] :food12-x-imports [0.5 0.0625]}
           (lp/named-prior-at "food_price_shock" [:food-inflation :world-food12 :food12-x-imports])))
    (is (nil? (lp/named-prior-at "coup" [:world-food12])))))

(deftest bnm-11y-leading-gauges-standardized-against-their-own-history
  ;; the node's standardizer counts rows, so a world gauge (one value per
  ;; origin, repeated at every country) was standardized after two or three
  ;; origins: at the food year node's Dec 2006 origin world food12 stood at
  ;; z +4.9 against 2003-05 alone. Under :lead-std :history the leading
  ;; columns are standardized against the gauge's own values at every
  ;; quarter end since 1990, as known then.
  (let [m (fn [y mo] (+ (dec mo) (* 12 y)))
        ;; a world gauge alternating +-1 from 1990, then 2.0 from 2006
        g (fn [t] (if (>= t (m 2006 1)) 2.0 (if (even? (quot t 3)) 1.0 -1.0)))
        lead-f (fn [_ t] [(g t)])
        hist (lp/history-standardizer lead-f ["A" "B" "C"] [0] (m 1990 1) (m 2007 12))
        dec06 (m 2006 12)
        z (first (hist dec06 [(g dec06)]))]
    (is (< 1.5 z 2.5) (str "about 2 sd of its own history, not the cap: " z))
    (testing "nothing after the origin enters its spread"
      (is (= (hist (m 2005 12) [2.0]) (hist (m 2005 12) [2.0])))
      (is (< (Math/abs (- 2.0 (first (hist (m 2005 12) [2.0])))) 0.1)))
    (testing "the node's own standardizer sees three Decembers, all -1 here: no spread, z 0"
      (let [rows (for [y [2003 2004 2005 2006] u ["A" "B" "C" "D" "E" "F" "G" "H"]] [(m y 12) [(g (m y 12))]])
            node (#'bnm.lattice-banking/standardizer rows :stable)]
        (is (= 0.0 (first (node dec06 [(g dec06)]))))))))

(deftest bnm-11y-the-history-counts-quarter-ends-not-rows-and-starts-with-the-data
  ;; a gauge's spread is read from at least 20 quarter ends of its own
  ;; history (rows over many countries are one reading per quarter), and
  ;; from the first month the node could read it, not a fixed 1990
  (let [m (fn [y mo] (+ (dec mo) (* 12 y)))
        g (fn [t] (when (>= t (m 1983 1)) (if (even? (quot t 3)) 1.0 -1.0)))
        lead-f (fn [_ t] [(g t)])
        units (map str (range 150))
        hist (lp/history-standardizer lead-f units [0] (m 1982 1) (m 1995 12))]
    (is (= [0.0] (hist (m 1985 12) [2.0])) "12 quarter ends of history: none read yet")
    (is (< 1.5 (first (hist (m 1988 12) [2.0])) 2.5) "from 1983, 23 quarter ends by 1988")))


(deftest what-is-known-and-the-target-by-scale
  (testing "what is known: named's window for the quarter-lead, any member; nothing at the year"
    (let [known {["w1" "AAA" 10] 0.2 ["lead" "AAA" 10] 0.5}
          lo (fn [p] (Math/log (/ p (- 1.0 p))))]
      (is (< (Math/abs (- (lo 0.5) (lp/known-log-odds known :quarter-lead ["AAA"] 32))) 1e-9))
      (is (nil? (lp/known-log-odds known :year ["AAA"] 32)))))
  (testing "the target, known at the window's end plus the catalogue's lag"
    (let [cat {:onsets {"AAA" (sorted-set 105)} :busy {} :from {"AAA" 0} :through {"AAA" 1000} :known-lag 18}
          target (lp/target-fn (lp/scales-for "x" 1960) cat (fn [p] [p]))]
      (is (= {:y true :known-at (+ 112 18)} (target :quarter-lead "AAA" 100))))))

(deftest pit-5-year-row-opts-take-strict-releases
  (let [t (+ 11 (* 12 1990))]
    (is (nil? (bnm.known/read-year (:releases (lp/year-row-opts t)) "nmc" "USA" t 1988)) "before NMC 1.0, nothing")))

(deftest pit-2-wdi-editions-delay-the-year-rows-not-delete-them
  ;; before 2004 a WDI year reached its first edition 16 months on, so at a
  ;; December origin the newest year held was 24 months old and an 18-month
  ;; cap read nothing; a WDI series' cap grows by the newest edition year's
  ;; age past 12 months (bnm.named/wdi-edition-delay, resources/bnm/
  ;; wdi-editions.tsv)
  (let [eds (nm/read-wdi-editions)
        s (sk/series (for [y (range 1990 2024)] [(+ 11 (* 12 y)) (get eds y) (double y)]))
        db {["X" "economy/inflation"] s ["X" "other/series"] s}
        r (lp/wdi-reader db #{"economy/inflation"})]
    (is (= 1999.0 (r "X" "economy/inflation" 2001)) "the newest year the editions hold")
    (is (nil? (r "X" "other/series" 2001)) "a series not WDI's keeps its cap")
    (is (= 2005.0 (r "X" "economy/inflation" 2006)))
    (is (nil? (r "X" "economy/inflation" 2030)) "a series that stopped still goes stale")))

(deftest year-row-opts-carry-the-editions
  (let [t (+ 11 (* 12 2000))]
    (is (nil? (:vintages (lp/year-row-opts t))))
    (is (= {"mad_gdppc" []} (:vintages (lp/year-row-opts t {"mad_gdppc" []}))))))

(deftest the-political-editions-build-from-the-vintage-store
  (if-not (and (.exists (java.io.File. "data/raw/vintages/MANIFEST.tsv")) (.exists (java.io.File. "data/derived/political-annual.csv")))
    (println "skipped: no data/raw/vintages or political-annual.csv")
    (let [pv (lp/political-vintages (bnm.political-gauges/read-annual))]
      (doseq [k ["mad_gdppc" "mad_pop" "nmc_tpop" "nmc_milper" "vdem_polyarchy" "vdem_caassemb"]]
        (is (seq (pv k)) k))
      (is (= "on disk" (:vintage (last (pv "vdem_polyarchy"))))))))

(deftest nmc-7-is-read-after-june-2026
  ;; review 2 December 2026: NMC 7.0 (June 2026, through 2022) was on disk
  ;; but with-current dropped it as newer than the 6.0 file
  (if-not (and (.exists (java.io.File. "data/raw/vintages/cow-nmc/7.0")) (.exists (java.io.File. "data/derived/political-annual.csv")))
    (println "skipped: no NMC 7.0 or political-annual.csv")
    (let [pv (lp/political-vintages (bnm.political-gauges/read-annual))
          t (+ 0 (* 12 2027))]
      (doseq [k ["nmc_tpop" "nmc_upop" "nmc_milex" "nmc_milper"]
              :let [a (bnm.known/as-of (pv k) "USA" t)]]
        (is (= "7.0" (:vintage a)) k)
        (is (= 2022 (apply max (keys (:series a)))) k))
      (is (= "on disk" (:vintage (bnm.known/as-of (pv "nmc_tpop") "USA" (+ 11 (* 12 2025))))) "6.0 before June 2026"))))

(deftest the-file-path-reads-nmc-no-later-than-its-file
  ;; without editions, NMC is read from the 6.0 file through the release
  ;; table, which must not promise 7.0's years the file does not hold
  (let [rs (:releases (lp/year-row-opts (* 12 2027)))]
    (is (= 2016 (bnm.known/published rs "nmc" "USA" (* 12 2027))))
    (is (= 2025 (bnm.known/published rs "vdem" "USA" (* 12 2027))) "other sources as listed")))

(deftest a-kind-without-a-long-catalogue-starts-at-its-modern-one
  ;; the open baseline drops the pre-1946 catalogues (OPEN-BASELINE): with
  ;; no long rows a kind's coverage must start at its modern first year, or
  ;; a state's years from its entry to then would read as calm
  (let [sets {:onsets {"conflict_onset" {"CHE" #{}}} :spans {} :lags {}}
        states {"CHE" [1848 2026]}
        with-long (#'bnm.lattice-political/catalogues-from sets (zipmap bnm.lattice-political/kinds (repeat 100)) {"conflict_onset" {"CHE" #{1850}}} states nil)
        without (#'bnm.lattice-political/catalogues-from sets (zipmap bnm.lattice-political/kinds (repeat 100)) {} states nil)]
    (is (= (* 12 1848) (get-in with-long ["conflict_onset" :from "CHE"])))
    (is (= (* 12 1946) (get-in without ["conflict_onset" :from "CHE"])))))
