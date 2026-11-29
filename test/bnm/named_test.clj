(ns bnm.named-test
  (:require [bnm.named :as nm]
            [bnm.stocks :as sk]
            [clojure.test :refer [deftest is testing]]))

(defn- monthly
  "A series of `v` from month a to b, each published `lag` months after."
  [a b lag v]
  (sk/series (for [t (range a (inc b))] [t (+ t lag) (v t)])))

(defn- build
  "A family over sources \"s\" (inputs :a, :b) and \"c\" (input :c), each
  stale after 6 months, and :d in no group."
  [db]
  (fn []
    [[:a :b :c :d]
     (fn [u t]
       (let [g #(some-> (db [u %]) (sk/value t {:stale 6}))]
         [(g "s") (some-> (g "s") (* 2.0)) (g "c") (g "d")]))]))

(def groups [[:a :b] [:c]])

(deftest a-lapsed-source-keeps-its-last-values-and-is-flagged
  (let [db {["X" "s"] (monthly 0 100 1 double)
            ["X" "c"] (monthly 0 300 1 #(- (double %)))
            ["X" "d"] (monthly 0 100 1 (constantly 7.0))
            ;; Y never had "s"
            ["Y" "c"] (monthly 0 300 1 (constantly 1.0))}
        [labels f] (nm/vectorizer (build db) groups)
        v #(vec (f %1 %2))]
    (is (= [:a :b :c :d :a-present :c-present :a-lapsed :c-lapsed] labels))
    (testing "fresh"
      (is (= [99.0 198.0 -99.0 7.0 1.0 1.0 0.0 0.0] (v "X" 100))))
    (testing "past its staleness: the last values, present, lapsed"
      (is (= [100.0 200.0 -200.0 7.0 1.0 1.0 1.0 0.0] (v "X" 201))))
    (testing "a unit the source never covered reads absent, as before"
      (is (= [0.0 0.0 1.0 0.0 0.0 1.0 0.0 0.0] (v "Y" 201))))
    (testing "an input in no group keeps its last value"
      (is (= 7.0 (nth (v "X" 250) 3))))))

(deftest a-resumed-source-is-read-fresh-again
  (let [db {["X" "s"] (sk/series (concat (for [t (range 0 101)] [t (inc t) 1.0])
                                         (for [t (range 150 201)] [t (inc t) 5.0])))
            ["X" "c"] (monthly 0 300 1 (constantly 1.0))}
        [_ f] (nm/vectorizer (build db) groups)]
    (is (= 1.0 (nth (vec (f "X" 130)) 6)) "lapsed between")
    (is (= [5.0 10.0] (subvec (vec (f "X" 160)) 0 2)))
    (is (= 0.0 (nth (vec (f "X" 160)) 6)) "fresh once it resumes")))

(deftest nothing-published-after-t-is-read
  ;; the value for month 100 is published at month 200: before then the
  ;; lapsed source carries month 99's, not it
  (let [db {["X" "s"] (sk/series (concat (for [t (range 0 100)] [t (inc t) 1.0]) [[100 200 9.0]]))
            ["X" "c"] (monthly 0 300 1 (constantly 1.0))}
        [_ f] (nm/vectorizer (build db) groups)]
    (is (= [1.0 2.0] (subvec (vec (f "X" 150)) 0 2)))
    (is (= 1.0 (nth (vec (f "X" 150)) 6)))
    (is (= [9.0 18.0] (subvec (vec (f "X" 200)) 0 2)) "read once published")
    (is (false? sk/*keep-stale*) "the binding does not leak")))

(deftest the-families-label-their-lapses
  (doseq [fam (keys nm/presence)]
    (let [p (count (nm/presence fam))]
      (is (= p (count (filter #(.endsWith (name %) "-lapsed") (nm/lapsed-labels fam)))) fam))))

(deftest the-penn-world-table-does-not-lapse-each-september
  ;; a year ending in December published two years later: under 30 months'
  ;; staleness the latest year was stale every September
  (let [pwt (sk/series (for [y (range 2000 2024)] [(+ 11 (* 12 y)) (+ 11 (* 12 (+ y 2))) 0.1]))
        db {["X" "economy/profit_rate"] pwt ["X" "economy/labor_share"] pwt}
        sep (+ 8 (* 12 2024))
        [_ f30] (nm/political-economy db ["X"] [sep])
        [_ f36] (nm/political-economy db ["X"] [sep] {:stale nm/publication-stale})]
    (is (nil? (first (f30 "X" sep))))
    (is (= 0.1 (first (f36 "X" sep))))))

;; bnm-a1e: slow-normalize.py dates every monthly FRED series +1 month after
;; its month; the IMF primary commodity prices reach FRED later (ALFRED,
;; data/raw/alfred). Under :real-lags a value is not read before its true
;; publication month; without it the base reads as before.

(defn- tsv-file
  "A series.tsv of `rows` [unit var pend avail value] in a temp file."
  [rows]
  (let [f (java.io.File/createTempFile "bnm-series" ".tsv")]
    (spit f (apply str (for [[u v pe av x] rows] (str u "\t" v "\tm\t" pe "\t" av "\t" x "\n"))))
    (.getPath f)))

(defn- ym [t] (format "%04d-%02d-28" (quot t 12) (inc (rem t 12))))

(defn- food-rows
  "world food/price_index as slow-normalize writes it (+1 month), Jan 2019
  to Oct 2020, the index 100 then 150 from Jan 2020 (bnm.slow-train/
  month-of reads the year and month only)."
  []
  (for [t (range (* 12 2019) (+ 10 (* 12 2020)))]
    ["world" "food/price_index" (ym t) (ym (inc t)) (if (< t (* 12 2020)) 100.0 150.0)]))

(def ^:private food-vars [{:name "food/price_index" :transform "log"}])

(deftest bnm-a1e-imf-prices-are-not-read-before-their-publication
  (let [path (tsv-file (food-rows))
        base (nm/load-series path food-vars)
        real (nm/load-series path food-vars {:real-lags true})
        oct (+ 9 (* 12 2020)) nov (inc oct)
        at (fn [db t] (sk/value (db ["world" "food/price_index"]) t))]
    (testing "the base: October's value read at the November origin"
      (is (= (Math/log 150.0) (at base nov))))
    (testing "real lags: published two months after its month"
      (is (= 2 (nm/real-lag ["world" "food/price_index"])))
      (is (= (Math/log 150.0) (at real nov)) "September's, also 150")
      (is (nil? (sk/value (real ["world" "food/price_index"]) (+ 1 (* 12 2019)))) "January 2019's not before March")
      (is (= (Math/log 100.0) (sk/value (real ["world" "food/price_index"]) (+ 2 (* 12 2019))))))
    (testing "the leading food gauge reads the published value only"
      (let [[_ fb] (nm/leading base) [_ fr] (nm/leading real)
            jan (* 12 2020) feb (inc jan) mar (+ 2 jan)]
        (is (< 0.4 (nth (fb "XXX" feb) 3)) "base: January's jump read at February")
        (is (nil? (nth (fr "XXX" feb) 3)) "real: at February December is the newest, and no December before it")
        (is (< 0.4 (nth (fr "XXX" mar) 3)) "real: read at March")))))

(deftest bnm-a1e-every-monthly-fred-series-has-an-audited-lag
  ;; the audit (data/raw/alfred): each series the lattice reads monthly
  ;; from FRED is published at least as late as slow-normalize's +1
  (doseq [k [["world" "food/price_index"] ["world" "commodities/copper"]
             ["world" "commodities/aluminium"] ["world" "commodities/nickel"]]]
    (is (<= 2 (nm/real-lag k)) k))
  (is (nil? (nm/real-lag ["world" "finance/vix"])) "daily quotes: read in their month"))

(deftest bnm-a1e-revised-series-are-not-read-without-a-vintage
  ;; the GSCPI (first published January 2022, re-estimated each release),
  ;; the OECD CLI (amplitude-adjusted and revised ex post), and the stress
  ;; and conditions indexes (factor weights re-estimated weekly)
  (doseq [v ["trade/supply_pressure" "economy/leading_indicator" "finance/stress" "finance/conditions"]]
    (is (contains? nm/not-real-time v) v)
    (is (not (contains? nm/vars v)) v)
    (let [path (tsv-file [["world" v "2020-01-31" "2020-02-29" 1.0]])]
      (is (thrown-with-msg? Exception #"not real time" (nm/load-series path [{:name v :transform "id"}] {:vars #{v}})) v)
      (is (some? (nm/load-series path [{:name v :transform "id"}] {:vars #{v} :vintage {v "2026-10-16 fetch, backcast before 2022"}})) v))))

;; bnm-5rn: the second food set (docs/LEADING.md "The second food set"):
;; the FAO indices and the Pink Sheet fertilizer index, each read a month
;; after its month

(deftest bnm-5rn-food2-series-are-read-a-month-after-their-month
  (let [fao (java.io.File/createTempFile "bnm-fao" ".csv")
        fast (java.io.File/createTempFile "bnm-fast" ".tsv")
        months (range (* 12 2018) (+ 6 (* 12 2020)))
        lvl (fn [t] (if (< t (* 12 2020)) 100.0 200.0))]
    (spit fao (apply str "﻿FAO Food Price Index,,,\n2014-2016=100,,,\nDate,Food Price Index,Meat,Dairy,Cereals,Oils,Sugar,,\n,,,,,,,\n"
                     (for [t months] (format "%04d-%02d,%.1f,1,1,%.1f,%.2f,1,,\n" (quot t 12) (inc (rem t 12)) (lvl t) (* 2 (lvl t)) (* 3 (lvl t))))))
    (spit fast (apply str (for [t months]
                            (str "world\tfast/fertiliser\tm\t" (ym t) "\t" (ym (inc t)) "\t" (Math/log (lvl t)) "\n"
                                 "world\tfast/food\tm\t" (ym t) "\t" (ym (inc t)) "\t9\n"))))
    (let [db (nm/load-food2 (.getPath fao) (.getPath fast))
          jan (* 12 2020) feb (inc jan)
          [names f] (nm/leading db)
          at (fn [t] (zipmap names (f "XXX" t)))]
      (is (= #{["world" "fao/food"] ["world" "fao/cereals"] ["world" "fao/oils"] ["world" "pinksheet/fertiliser"]} (set (keys db))))
      (is (= (Math/log 400.0) (sk/value (db ["world" "fao/cereals"]) feb)) "January's, read at February")
      (is (= (Math/log 200.0) (sk/value (db ["world" "fao/cereals"]) jan)) "December's at January")
      (testing "the gauges"
        (is (= 0.0 (:fpi6 (at jan))) "December over June: no jump yet")
        (is (< (Math/abs (- (Math/log 2.0) (:fpi6 (at feb)))) 1e-9))
        (is (< (Math/abs (- (Math/log 2.0) (:cereals6 (at feb)))) 1e-9))
        (is (< (Math/abs (- (Math/log 2.0) (:oils6 (at feb)))) 1e-6))
        (is (= 0.0 (:fert12 (at jan))))
        (is (< (Math/abs (- (Math/log 2.0) (:fert12 (at feb)))) 1e-9)))
      (testing "without the set loaded, the gauges are nil and t65's unchanged"
        (let [[n0 f0] (nm/leading {})]
          (is (= names n0))
          (is (every? nil? (f0 "XXX" feb))))))))

;; --fresh-inputs: WDI's annual series dated by the edition of the WDI
;; Database Archives that first held each country's year
;; (data/derived/wdi-first-published.tsv), not series.tsv's nine months

(deftest fresh-inputs-wdi-is-not-read-before-its-first-edition
  (let [rows (for [y [2006 2007 2008]] ["AAA" "economy/gdp_per_capita" (str y "-12-31") (str (inc y) "-09-30") (* 100.0 (- y 2005))])
        f (java.io.File/createTempFile "bnm-series" ".tsv")
        _ (spit f (apply str (for [[u v pe av x] rows] (str u "\t" v "\ta\t" pe "\t" av "\t" x "\n"))))
        vars [{:name "economy/gdp_per_capita" :transform "log"}]
        dec07 (+ 11 (* 12 2007)) apr09 (+ 3 (* 12 2009))
        ;; 2007 first in the April 2009 edition, 2006 in September 2007's
        fp {["AAA" "economy/gdp_per_capita"] {dec07 apr09 (+ 11 (* 12 2006)) (+ 8 (* 12 2007))}}
        base (nm/load-series (.getPath f) vars {:vars #{"economy/gdp_per_capita"}})
        late (nm/load-series (.getPath f) vars {:vars #{"economy/gdp_per_capita"} :first-published fp})
        at (fn [db t] (some-> (db ["AAA" "economy/gdp_per_capita"]) (sk/value t)))
        dec08 (+ 11 (* 12 2008))]
    (is (= (Math/log 200.0) (at base dec08)) "the base: 2007 read at September 2008")
    (is (= (Math/log 100.0) (at late dec08)) "2007 not before April 2009: 2006 is the newest")
    (is (= (Math/log 200.0) (at late apr09)))
    (is (nil? (at late (+ 7 (* 12 2007)))) "2006 not before September 2007")
    (is (= (Math/log 300.0) (at late (+ 8 (* 12 2009)))) "a year the table lacks keeps series.tsv's date")
    (is (= (map vec (sk/known (base ["AAA" "economy/gdp_per_capita"]) (* 12 2030)))
           (map vec (sk/known (late ["AAA" "economy/gdp_per_capita"]) (* 12 2030))))
        "the values are the same; only when they are read changes")))

;; --wdi-editions: every WDI annual series (variables.tsv's source "World
;; Bank WDI ...") read no earlier than the first archived edition that held
;; its year (data/derived/wdi-editions.tsv): before 2005 a year came out in
;; the April edition sixteen months on, not nine. Other sources unchanged.

(deftest wdi-editions-no-wdi-year-before-its-edition
  (let [rows (concat (for [y [2001 2002 2003]] ["AAA" "economy/inflation" (str y "-12-31") (str (inc y) "-09-30") (double y)])
                     (for [y [2001 2002 2003]] ["AAA" "other/annual" (str y "-12-31") (str (inc y) "-09-30") (double y)]))
        f (java.io.File/createTempFile "bnm-series" ".tsv")
        _ (spit f (apply str (for [[u v pe av x] rows] (str u "\t" v "\ta\t" pe "\t" av "\t" x "\n"))))
        vars [{:name "economy/inflation" :transform "id" :freq "a" :source "World Bank WDI FP.CPI.TOTL.ZG"}
              {:name "other/annual" :transform "id" :freq "a" :source "Someone else"}]
        eds {2002 (+ 3 (* 12 2004)) 2003 (+ 3 (* 12 2005))}
        o {:vars #{"economy/inflation" "other/annual"}}
        base (nm/load-series (.getPath f) vars o)
        fixed (nm/load-series (.getPath f) vars (assoc o :wdi-editions eds))
        at (fn [db v t] (some-> (db ["AAA" v]) (sk/value t)))
        dec03 (+ 11 (* 12 2003)) dec04 (+ 11 (* 12 2004))]
    (is (= 2002.0 (at base "economy/inflation" dec03)) "the base: 2002 at September 2003")
    (is (= 2001.0 (at fixed "economy/inflation" dec03)) "2002 not before April 2004")
    (is (= 2002.0 (at fixed "economy/inflation" dec04)) "2003 not before April 2005")
    (is (= 2003.0 (at fixed "economy/inflation" (+ 3 (* 12 2005)))))
    (is (= 2002.0 (at fixed "other/annual" dec03)) "not WDI: unchanged")
    (is (= (nm/read-wdi-editions "test/bnm/wdi-editions-sample.tsv") {2002 (+ 3 (* 12 2004)) 2003 (+ 3 (* 12 2005))}))))

;; bnm-e69: UN agreement used only once published, and not past a staleness limit
(deftest un-weights-are-point-in-time
  (let [ag {2000 {["AAA" "BBB"] 0.9 ["AAA" "CCC"] 0.1}
            2001 {["AAA" "BBB"] 0.2 ["AAA" "CCC"] 0.8}}
        w (nm/un-weights ag 1)
        q (fn [y qtr] (+ (* 4 y) qtr))]
    (testing "a session's scores are known from the third quarter of the next year"
      (is (= {} (w (q 2001 0))) "2000's not yet released, none earlier")
      (is (= {"BBB" 1.0} (get (w (q 2001 2)) "AAA")) "2000's")
      (is (= {"BBB" 1.0} (get (w (q 2002 1)) "AAA")) "still 2000's: 2001's comes in Q3")
      (is (= {"CCC" 1.0} (get (w (q 2002 2)) "AAA")) "2001's"))
    (testing "past the data, carried at most un-max-stale years"
      (is (= {"CCC" 1.0} (get (w (q (+ 2002 nm/un-max-stale) 3)) "AAA")))
      (is (= {} (w (q (+ 2003 nm/un-max-stale) 2)))))))

;; t135: the world's stress read by its direction (docs/CALIBRATION.md t135)

(deftest t135-direction-gauges-read-stress-past-its-peak
  (let [spread (fn [t] (cond (< t 100) 1.0 (< t 106) (+ 1.0 (- t 99)) :else (max 2.0 (- 7.0 (* 0.5 (- t 105))))))
        db {["USA" "finance/spread_baa"] (monthly 60 130 0 spread)
            ["world" "finance/vix"] (monthly 60 130 0 (constantly 3.0))}
        [names f] (nm/direction db)
        at (fn [t] (zipmap names (f "XXX" t)))]
    (is (= [:baa-off-peak12 :vix-off-peak12 :baa3 :vix3] names))
    (is (= 0.0 (:baa-off-peak12 (at 105))) "at its peak")
    (is (< (Math/abs (- 2.5 (:baa-off-peak12 (at 110)))) 1e-9) "7 at 105, 4.5 at 110")
    (is (< (Math/abs (- -1.5 (:baa3 (at 110)))) 1e-9))
    (is (= 0.0 (:vix-off-peak12 (at 110))))
    (is (nil? (:baa3 (at 200))) "a quote a quarter stale is a stopped series")))

(deftest wdi-editions-reach-the-real-rate-built-from-wdi
  ;; PIT 2 (bnm-7yg.8.3.2, audit 4): derived/rer_usd is built from WDI's
  ;; exchange rate and inflation, so --wdi-editions dates it too
  (let [f (java.io.File/createTempFile "bnm-rer" ".tsv")
        _ (spit f (apply str (for [y [2001 2002]] (str "AAA\tderived/rer_usd\ta\t" y "-12-31\t" (inc y) "-09-30\t" (double y) "\n"))))
        o {:vars #{"derived/rer_usd"}}
        eds {2002 (+ 3 (* 12 2004))}
        at (fn [db t] (some-> (db ["AAA" "derived/rer_usd"]) (sk/value t)))
        dec03 (+ 11 (* 12 2003))]
    (is (= 2002.0 (at (nm/load-series (.getPath f) [] o) dec03)))
    (is (= 2001.0 (at (nm/load-series (.getPath f) [] (assoc o :wdi-editions eds)) dec03)))))

(deftest pit-3-bis-quarterly-series-read-six-months-on
  ;; PIT 3 (bnm-7yg.8.3.3, audit 5): series.tsv stores the BIS's quarterly
  ;; series 4 months after the quarter; the BIS's own lag (bis-lag) is 6
  (let [f (java.io.File/createTempFile "bnm-bis" ".tsv")
        _ (spit f (str "AAA\tfinance/credit_gdp\tq\t2003-03-31\t2003-07-31\t100.0\n"
                       "AAA\tfinance/policy_rate\tm\t2003-03-31\t2003-03-31\t5.0\n"))
        vars [{:name "finance/credit_gdp" :transform "id" :freq "q" :source "BIS credit-to-GDP gaps"}
              {:name "finance/policy_rate" :transform "id" :freq "m" :source "BIS policy rates; FRED for the US"}]
        o {:vars #{"finance/credit_gdp" "finance/policy_rate"}}
        at (fn [db v t] (some-> (db ["AAA" v]) (sk/value t)))
        jul (+ 6 (* 12 2003)) sep (+ 8 (* 12 2003))]
    (is (= 100.0 (at (nm/load-series (.getPath f) vars o) "finance/credit_gdp" jul)))
    (is (nil? (at (nm/load-series (.getPath f) vars (assoc o :pit-sources true)) "finance/credit_gdp" jul)))
    (is (= 100.0 (at (nm/load-series (.getPath f) vars (assoc o :pit-sources true)) "finance/credit_gdp" sep)))
    (is (= 5.0 (at (nm/load-series (.getPath f) vars (assoc o :pit-sources true)) "finance/policy_rate" (+ 2 (* 12 2003))))
        "the BIS's monthly series unchanged")))

(deftest pit-3-irr-years-read-at-their-release
  ;; PIT 3 (audit 6): series.tsv dates IRR's coding 12 months on; under
  ;; :pit-sources a year waits for the first release holding it
  (let [f (java.io.File/createTempFile "bnm-irr" ".tsv")
        _ (spit f (apply str (for [y [2001 2005 2026]] (str "AAA\tfinance/fx_peg\ta\t" y "-12-31\t" (inc y) "-12-31\t" (double y) "\n"))))
        vars [{:name "finance/fx_peg" :transform "id" :freq "a" :source "Ilzetzki, Reinhart & Rogoff coarse classification"}]
        o {:vars #{"finance/fx_peg"}}
        at (fn [db t] (some-> (db ["AAA" "finance/fx_peg"]) (sk/value t)))
        m (fn [y mo] (+ (* 12 y) (dec mo)))
        pit (nm/load-series (.getPath f) vars (assoc o :pit-sources true))]
    (is (= 2005.0 (at (nm/load-series (.getPath f) vars o) (m 2007 1))) "the base: 2005 at December 2006")
    (is (= 2001.0 (at pit (m 2007 1))) "2005 waited for September 2008")
    (is (= 2005.0 (at pit (m 2008 9))))
    (is (= 2005.0 (at pit (m 2028 1))) "2026: in no release, never read")))

(deftest wdi-edition-delay-is-how-far-the-newest-edition-year-runs-past-a-year
  ;; the newest year an edition out at t holds, its age at t less 12, never
  ;; below 0: the extra staleness a reader must allow under --wdi-editions
  (let [eds {1999 (+ 3 (* 12 2001)) 2000 (+ 3 (* 12 2002)) 2004 (+ 8 (* 12 2005)) 2005 (+ 8 (* 12 2006))}]
    (is (= 12 (nm/wdi-edition-delay eds (+ 11 (* 12 2001)))) "Dec 2001: 1999 newest, 24 months old")
    (is (= 0 (nm/wdi-edition-delay eds (+ 11 (* 12 2006)))) "Dec 2006: 2005 newest, 12 months old")
    (is (= 0 (nm/wdi-edition-delay eds (+ 11 (* 12 1990)))) "before any edition: no extra")))

(deftest wdi-series-are-wdi-annual-series-and-their-derived
  (is (= #{"a/x" "derived/rer_usd"}
         (nm/wdi-series [{:name "a/x" :source "World Bank WDI" :freq "a"}
                         {:name "a/q" :source "World Bank WDI" :freq "q"}
                         {:name "b/y" :source "IMF" :freq "a"}]))))

(deftest ragged-edges-date-each-unit-at-its-own-lag
  ;; bnm-7yg.8.3.6: a download's ragged edge bounds each unit's publication
  ;; lag; series.tsv gives every unit the source's one lag (four months here)
  (let [v "finance/credit_gdp"
        vars [{:name v :transform "id" :source "BIS credit-to-GDP gaps" :freq "q"}]
        path (tsv-file [["FAST" v "2025-12-31" "2026-04-30" 1.0] ["FAST" v "2026-03-31" "2026-07-31" 1.0]
                        ["FAST" v "2026-06-30" "2026-10-31" 1.0]
                        ["SLOW" v "2025-12-31" "2026-04-30" 1.0] ["SLOW" v "2026-03-31" "2026-07-31" 1.0]
                        ["GONE" v "2016-12-31" "2017-04-30" 1.0]])
        base (nm/load-series path vars)
        rag (nm/load-series path vars {:ragged {"BIS" {:download "2026-10" :cap 12}}})
        avail (fn [db u] (vec (:available (db [u v]))))
        mi (fn [y m] (+ (* 12 y) (dec m)))]
    (is (= [(mi 2026 4) (mi 2026 7)] (avail base "SLOW")) "series.tsv: four months for all")
    (is (= (avail base "FAST") (avail rag "FAST")) "Q2 out by October: the source's lag")
    (is (= [(mi 2026 7) (mi 2026 10)] (avail rag "SLOW")) "Q1 its last in October: seven months")
    (is (= (avail base "GONE") (avail rag "GONE")) "stopped reporting: the source's lag")))

(deftest a-daily-quote-is-known-at-its-month's-end-wherever-it-is-stored
  ;; bnm-7yg.8.3.6: the global table stores the VIX a month after; series.tsv
  ;; at the month's end
  (let [vars [{:name "global/vix" :transform "id"}]
        path (tsv-file [["world" "global/vix" "2020-01-31" "2020-02-29" 3.0]])
        mi (+ (* 12 2020) 0)]
    (is (= [(inc mi)] (vec (:available ((nm/load-series path vars {:vars #{"global/vix"}}) ["world" "global/vix"])))))
    (is (= [mi] (vec (:available ((nm/load-series path vars {:vars #{"global/vix"} :quotes nm/quote-series}) ["world" "global/vix"])))))))

(deftest a-released-series-is-read-strictly-by-its-release-table
  ;; bnm-7yg.8.3.6: PWT's investment share for 1985, dated 24 months on by
  ;; series.tsv (before PWT 5, May 1991), is nothing until PWT 5
  (let [v "economy/investment_share"
        vars [{:name v :transform "id"}]
        path (tsv-file [["USA" v "1985-12-31" "1987-12-31" 0.2]])
        mi (fn [y m] (+ (* 12 y) (dec m)))
        rd (fn [o] (vec (:available ((nm/load-series path vars (merge {:vars #{v}} o)) ["USA" v]))))]
    (is (= [(mi 1987 12)] (rd {})))
    (is (= [(mi 1991 5)] (rd {:released {v ["pwt" nil]}})))))

(deftest backcast-before-dates-each-later-compilation-at-its-publication
  (let [vs [{:name "regime/electoral_democracy" :source "V-Dem v16 v2x_polyarchy"}
            {:name "economy/gdp_growth" :source "World Bank WDI NY.GDP.MKTP.KD.ZG"}
            {:name "state/government_effectiveness" :source "World Bank WDI GOV_WGI_GE.EST"}]
        bb (nm/backcast-before vs)]
    (is (= (+ (* 12 2016) 0) (bb "regime/electoral_democracy")))
    (is (nil? (bb "economy/gdp_growth")))
    (is (= (+ (* 12 1999) 9) (bb "state/government_effectiveness")))
    (let [path (tsv-file [["USA" "regime/electoral_democracy" "2000-12-31" "2001-03-31" 0.9]])
          db (nm/load-series path vs {:vars #{"regime/electoral_democracy"} :backcast-before bb})]
      (is (= [(* 12 2016)] (vec (:available (db ["USA" "regime/electoral_democracy"]))))))))
