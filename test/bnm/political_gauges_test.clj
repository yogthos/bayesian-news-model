(ns bnm.political-gauges-test
  (:require [bnm.political-gauges :as pg]
            [bnm.known]
            [clojure.test :refer [deftest is testing]]))

(def sets
  {:onsets {"coup" {"AAA" (sorted-set (* 4 1960) (* 4 1990))}}
   :spans {"coup" {"AAA" (sorted-set (* 4 1960) (inc (* 4 1960)) (* 4 1990))}}
   :lags {"coup" 1}})

(deftest the-long-catalogue-fills-the-years-before-the-modern
  (let [cat (pg/catalogue {:kind "coup" :sets sets :coverage-q (* 4 2025)
                           :long {"AAA" #{1900 1950} "BBB" #{1930}}
                           :states {"AAA" [1880 2026] "BBB" [1920 2026] "CCC" [1990 2026]}
                           :long-from 1875 :modern 1945})]
    (is (= [(* 12 1900) (* 12 1960) (* 12 1990)] (vec (get-in cat [:onsets "AAA"])))
        "1950 is the modern catalogue's to date: the long one's onset after 1945 is dropped")
    (is (= (* 12 1880) (get-in cat [:from "AAA"])) "from when the state entered the system")
    (is (= (* 12 1920) (get-in cat [:from "BBB"])))
    (is (= (* 12 1990) (get-in cat [:from "CCC"])) "a state that entered late, with no onsets, is still covered")
    (is (= (* 3 (inc (* 4 2025))) (get-in cat [:through "AAA"])))
    (is (contains? (get-in cat [:busy "AAA"]) (+ 3 (* 12 1960))) "the modern spans are busy months")
    (is (= 6 (:known-lag cat)) "known a quarter late, plus the quarter itself")))

(deftest a-catalogue-without-long-years-starts-at-the-modern
  (let [cat (pg/catalogue {:kind "coup" :sets sets :coverage-q (* 4 2025) :long {}
                           :states {"AAA" [1880 2026]} :long-from 1980 :modern 1980})]
    (is (= (* 12 1980) (get-in cat [:from "AAA"])))))

(deftest middle-regimes-are-the-anocracies
  (is (= 1.0 (pg/anocracy 0.5)))
  (is (= 0.0 (pg/anocracy 1.0)))
  (is (= 0.0 (pg/anocracy 0.0)))
  (is (nil? (pg/anocracy nil))))

(deftest the-year-row-reads-only-the-past
  (let [annual {"vdem_polyarchy" {"AAA" {1997 0.2 2000 0.5 2001 0.9}}
                "mad_gdppc" {"AAA" {1995 100.0 1998 121.0 1999 140.0 2000 150.0}}}
        row (pg/year-row annual (fn [_ _ _] nil) "AAA" 2000)
        ix (zipmap pg/year-names (range))]
    (is (= (count pg/year-names) (count row)))
    (is (= 0.5 (nth row (ix :polyarchy))) "V-Dem's year is published by the next origin")
    (is (< (Math/abs (- (nth row (ix :polyarchy3)) 0.3)) 1e-12) "against three years before")
    (is (< (Math/abs (- (nth row (ix :growth3)) (Math/log 1.21))) 1e-12)
        "national accounts as published by December 2001 (Maddison 2001, through 1998): 1998 against 1995")
    (is (nil? (nth row (ix :infant-mortality))) "no WDI: nil, not zero")))

(deftest spending-cuts-in-the-year-row
  ;; real government spending growth and the balance's change, of the year
  ;; before the data year (fiscal accounts come late), as Ponticelli & Voth
  ;; measure austerity
  (let [annual {"gov_exp_real" {"AAA" {1998 100.0 1999 90.0}} "gov_bal_gdp" {"AAA" {1998 -6.0 1999 -3.0}}}
        row (pg/year-row annual (fn [_ _ _] nil) "AAA" 2000)
        ix (zipmap pg/year-names (range))]
    (is (< (Math/abs (- (nth row (ix :spending-growth)) (Math/log 0.9))) 1e-12))
    (is (= 3.0 (nth row (ix :balance-change))))))

(deftest wdi-as-known-at-the-origin
  ;; WDI's values carry their publication (sk/value applies it): read at the
  ;; origin's year end (data year + 1), what was known then, the year
  ;; before's figures among them; read at the data year's end they would
  ;; be a year staler than needed
  (let [asked (atom #{})
        wdi (fn [_ v y] (swap! asked conj [v y]) (when (= y 2001) 1.0))
        row (pg/year-row {} wdi "AAA" 2000)
        ix (zipmap pg/year-names (range))]
    (is (= 1.0 (nth row (ix :infant-mortality))))
    (is (contains? @asked ["people/infant_mortality" 2001]))
    (is (not-any? (fn [[_ y]] (> y 2001)) @asked) "nothing past the origin")))

(deftest bnm-56c-23-maddison-and-nmc-read-by-their-releases
  ;; at December 2014 (data year 2013) a fixed offset read Maddison and NMC
  ;; at 2012; the latest published were 2010 (MPD 2013) and 2007 (NMC 4.0)
  (let [gdp (into {} (for [y (range 2000 2016)] [y (Math/exp (* 0.01 (- y 2000) (- y 2000)))]))
        annual {"mad_gdppc" {"AAA" gdp}
                "nmc_milper" {"AAA" {2007 7.0 2012 12.0}} "nmc_tpop" {"AAA" {2007 1000.0 2012 1000.0}}}
        ix (zipmap pg/year-names (range))
        row (pg/year-row annual (fn [_ _ _] nil) "AAA" 2013)]
    (is (= 0.007 (nth row (ix :soldiers-per-capita))) "NMC 4.0's 2007")
    (is (= 0.0 (nth row (ix :rel-gdppc))) "MPD 2013's 2010; a country alone is its own median")
    (is (< (Math/abs (- (nth row (ix :growth3)) (- 1.0 0.49))) 1e-12) "2010 against 2007")))

(deftest bnm-56c-23-urban-growth-in-one-unit-across-2016
  ;; urban growth is the five-year log change, NMC's urban share as
  ;; published, else WDI's
  (let [wdi (fn [_ v y] (when (= v "people/urban_share") ({2014 50.0 2019 55.0} y)))
        ix (zipmap pg/year-names (range))
        w (pg/year-row {} wdi "AAA" 2018)
        nmc (pg/year-row {"nmc_tpop" {"AAA" {2011 100.0 2016 100.0}} "nmc_upop" {"AAA" {2011 50.0 2016 55.0}}}
                         (fn [_ _ _] nil) "AAA" 2021)]
    (is (< (Math/abs (- (nth w (ix :urban-growth5)) (Math/log 1.1))) 1e-12) "WDI as a log change")
    (is (< (Math/abs (- (nth nmc (ix :urban-growth5)) (Math/log 1.1))) 1e-12) "NMC 6.0's, the same unit")))

(deftest fresh-inputs-carry-maddison-on-with-wdi-growth
  ;; --fresh-inputs: Maddison read at its release (2010 at December 2014)
  ;; carried on by WDI's growth per head and population growth, each WDI
  ;; year as known at the origin; growth rates spliced, never WDI's level
  ;; (constant USD, not Maddison's PPP dollars)
  (let [rs (bnm.known/read-releases)
        mad (into {} (for [y (range 2000 2014)] [y (Math/exp (* 0.02 (- y 2000)))]))
        mpop (into {} (for [y (range 2000 2014)] [y (Math/exp (+ 10.0 (* 0.01 (- y 2000))))]))
        annual {"mad_gdppc" {"AAA" mad} "mad_pop" {"AAA" mpop}}
        ;; WDI's logs: another level, growth -0.05 a year from 2010
        wdi-gdp (into {} (for [y (range 2005 2014)] [y (+ 7.0 (* -0.05 (- y 2010)))]))
        wdi-pop (into {} (for [y (range 2005 2014)] [y (+ 3.0 (* 0.03 (- y 2010)))]))
        fresh (fn [through] (fn [iso v] (when (= iso "AAA")
                                          (into {} (filter #(<= (key %) through))
                                                (case v "economy/gdp_per_capita" wdi-gdp "people/population" wdi-pop nil)))))
        ix (zipmap pg/year-names (range))
        row (fn [o] (pg/year-row annual (fn [_ _ _] nil) "AAA" 2013 o))
        near (fn [a b] (< (Math/abs (- a b)) 1e-12))
        base (row {:releases rs})
        f13 (row {:releases rs :fresh (fresh 2013)})
        f12 (row {:releases rs :fresh (fresh 2012)})]
    (testing "without :fresh, Maddison's 2010 as before"
      (is (near 0.0 (nth base (ix :rel-gdppc))) "alone, its own median")
      (is (near 0.06 (nth base (ix :growth3)))))
    (testing "WDI known through 2013: Maddison's 2010 level, WDI's growth after it"
      (is (near -0.15 (nth f13 (ix :rel-gdppc))) "against the median of Maddison's read year")
      (is (near -0.15 (nth f13 (ix :growth3))) "2010 to 2013, all WDI")
      (is (near 0.09 (nth f13 (ix :population-growth3)))))
    (testing "WDI known through 2012: the three years span the splice"
      (is (near -0.1 (nth f12 (ix :rel-gdppc))))
      (is (near (+ 0.02 -0.1) (nth f12 (ix :growth3))) "2009-10 Maddison's, 2010-12 WDI's"))
    (testing "nothing newer in WDI, or no Maddison anchor: the base's reading"
      (is (= base (row {:releases rs :fresh (fresh 2010)})))
      (is (= base (row {:releases rs :fresh (fn [_ _] nil)})))
      (let [no-mad (pg/year-row {} (fn [_ _ _] nil) "AAA" 2013 {:releases rs :fresh (fresh 2013)})]
        (is (nil? (nth no-mad (ix :rel-gdppc))))
        (is (nil? (nth no-mad (ix :growth3))))))
    (testing "only the three columns change"
      (is (= (map-indexed vector base)
             (map-indexed (fn [i x] [i (if (#{(ix :rel-gdppc) (ix :growth3) (ix :population-growth3)} i) (nth base i) x)]) f13))))))

(deftest urban-growth-as-of-falls-back-to-wdi-when-nmc-is-not-out
  ;; bnm-7yg.8.3.6: the NMC-or-WDI choice was made on whether the file holds
  ;; the offset's year (what is on disk now), and gave nothing when NMC had
  ;; not published it; NMC is read as published, else WDI
  (let [annual {"nmc_tpop" {"AAA" (into {} (for [y (range 1975 2017)] [y 100.0]))}
                "nmc_upop" {"AAA" (into {} (for [y (range 1975 2017)] [y (+ 40.0 (* 0.5 (- y 1975)))]))}}
        wdi (fn [_ v y] (when (= v "people/urban_share") ({1986 50.0 1991 55.0} y)))
        ix (zipmap pg/year-names (range))
        row (pg/year-row annual wdi "AAA" 1990)]
    (is (< (Math/abs (- (nth row (ix :urban-growth5)) (Math/log 1.1))) 1e-12) "NMC 1.0 (April 1993) not out at December 1991: WDI")))

(deftest the-year-row's-backcast-sources
  (is (= (count pg/year-names) (count (pg/year-row {} (fn [_ _ _] nil) "AAA" 2000))) "a row as wide as its names")
  (is (every? (set pg/year-names) (keys pg/year-sources)))
  (is (= "vdem" (pg/year-sources :assembly)))
  (is (nil? (pg/year-sources :rel-gdppc)) "Maddison is dated by its releases"))

(deftest year-row-reads-maddison-as-of-its-editions
  ;; bnm-7yg.8.3.6: under :vintages the row reads the newest edition
  ;; published by the origin that holds the country, one edition at a time;
  ;; a country no edition held yet reads nothing
  (let [mi (fn [y mo] (+ (* 12 y) (dec mo)))
        ed (bnm.known/vintages
            [{:vintage "1995" :published (mi 1995 12) :rows {"AAA" {1988 100.0 1989 110.0 1990 121.0 1991 133.1 1992 146.41}}}
             {:vintage "2001" :published (mi 2001 12) :rows {"AAA" {1995 200.0 1996 210.0 1997 220.0 1998 230.0} "BBB" {1997 5.0 1998 6.0}}}])
        ix (zipmap pg/year-names (range))
        row (fn [iso y] (pg/year-row {} (fn [_ _ _] nil) iso y {:vintages {"mad_gdppc" ed} :as-of true :origin-year (inc y)}))]
    (is (= 0.0 (nth (row "AAA" 1996) (ix :rel-gdppc)))
        "Dec 1997: the 1995 edition, its last year 1992; alone, its own median")
    (is (< (Math/abs (- (nth (row "AAA" 1996) (ix :growth3)) (- (Math/log 146.41) (Math/log 110.0)))) 1e-12))
    (is (nil? (nth (row "BBB" 1996) (ix :rel-gdppc))) "BBB in no edition before 2001")
    (is (< (Math/abs (- (nth (row "BBB" 2001) (ix :rel-gdppc)) (/ (- (Math/log 6.0) (Math/log 230.0)) 2))) 1e-12)
        "Dec 2002: the 2001 edition, against its median of AAA and BBB")))

(deftest before-the-oldest-held-edition-the-release-table-reads-the-file
  ;; the oldest Maddison edition held is 2004's; at December 1997 the 1995
  ;; release had published 1992, read from the file on disk (a backcast),
  ;; and nothing under :backcast :exclude
  (let [mi (fn [y mo] (+ (* 12 y) (dec mo)))
        gdp (into {} (for [y (range 1980 2003)] [y (* 100.0 (Math/exp (* 0.01 (- y 1980))))]))
        ed (bnm.known/vintages [{:vintage "2004" :published (mi 2004 4) :rows {"AAA" gdp}}])
        ix (zipmap pg/year-names (range))
        row (fn [o] (nth (pg/year-row {"mad_gdppc" {"AAA" gdp}} (fn [_ _ _] nil) "AAA" 1996 (merge {:vintages {"mad_gdppc" ed}} o)) (ix :rel-gdppc)))]
    (is (= 0.0 (row {})) "the file's 1992, alone its own median")
    (is (nil? (row {:backcast :exclude})))
    (testing "once an edition is held, a country it does not hold reads nothing"
      (is (nil? (nth (pg/year-row {"mad_gdppc" {"BBB" gdp}} (fn [_ _ _] nil) "BBB" 2005 {:vintages {"mad_gdppc" ed}}) (ix :rel-gdppc)))))))

(deftest v-dem-is-read-as-of-its-editions
  ;; bnm-7yg.8.3.6: V-Dem revises its whole history each March; the year
  ;; row reads the edition out by the origin
  (let [mi (fn [y mo] (+ (* 12 y) (dec mo)))
        ed (bnm.known/vintages [{:vintage "v10" :published (mi 2020 3) :rows {"AAA" {2015 0.3 2018 0.4}}}
                                {:vintage "v12" :published (mi 2022 3) :rows {"AAA" {2015 0.5 2018 0.6}}}])
        ix (zipmap pg/year-names (range))
        row (fn [oy] (pg/year-row {"vdem_polyarchy" {"AAA" {2015 0.9 2018 0.9}}} (fn [_ _ _] nil) "AAA" 2018
                                  {:vintages {"vdem_polyarchy" ed} :origin-year oy}))]
    (is (= 0.9 (nth (row 2019) (ix :polyarchy))) "Dec 2019: no edition held yet, the file (a backcast)")
    (is (= 0.4 (nth (row 2020) (ix :polyarchy))) "Dec 2020: v10")
    (is (< (Math/abs (- 0.1 (nth (row 2020) (ix :polyarchy3)))) 1e-12) "one edition's change")
    (is (= 0.6 (nth (row 2022) (ix :polyarchy))) "Dec 2022: v12")))

(deftest gdp-per-head-is-read-against-its-edition's-median
  ;; bnm-7yg.8.3.7 step 2c: Maddison's editions change base year (1990 to
  ;; 2011 dollars), so a level is read against the same edition's median
  ;; over countries in the same year; the base year cancels
  (let [mi (fn [y mo] (+ (* 12 y) (dec mo)))
        g1990 {"AAA" {2000 1000.0} "BBB" {2000 2000.0} "CCC" {2000 4000.0}}
        g2011 (update-vals g1990 (fn [ys] (update-vals ys #(* 1.6 %))))
        ed (bnm.known/vintages [{:vintage "1990$" :published (mi 2004 4) :rows g1990}
                                {:vintage "2011$" :published (mi 2018 1) :rows g2011}])
        ix (zipmap pg/year-names (range))
        rel (fn [oy] (nth (pg/year-row {"mad_gdppc" g2011} (fn [_ _ _] nil) "CCC" 2001
                                       {:vintages {"mad_gdppc" ed} :origin-year oy}) (ix :rel-gdppc)))]
    (is (< (Math/abs (- (rel 2004) (Math/log 2.0))) 1e-12) "CCC is twice the median in 1990 dollars")
    (is (< (Math/abs (- (rel 2018) (Math/log 2.0))) 1e-12) "and in 2011 dollars")
    (is (< (Math/abs (- (rel 2003) (Math/log 2.0))) 1e-12) "and in the file, before the editions")))
