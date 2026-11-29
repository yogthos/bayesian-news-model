(ns bnm.lattice-banking-test
  (:require [bnm.lattice-banking :as lb]
            [bnm.releases]
            [bnm.known]
            [bnm.stocks :as sk]
            [clojure.test :refer [deftest is testing]]))

(deftest one-crisis-dated-twice-counts-once
  ;; Reinhart-Rogoff and the Macrohistory panel date some crises a year apart
  (is (= #{1890 1907 1931} (lb/join-years #{1890 1907} #{1891 1931})))
  (is (= #{1890 1892} (lb/join-years #{1890} #{1892})) "two years apart: two crises"))

(deftest a-flat-past-does-not-explode
  ;; imputed series held flat for years: the stretch is floored and capped
  (let [ys (merge (zipmap (range 1990 2000) (repeat 0.40)) {2000 0.41})]
    (is (<= (#'lb/stretch-at ys 2000) 5.0))
    (is (< 0.0 (#'lb/stretch-at ys 2000) 2.0) "a one-point rise on a 40% share is modest"))
  (let [ys (into {} (for [y (range 1990 2001)] [y (if (even? y) 1.0 3.0)]))]
    (is (< (Math/abs (- (#'lb/stretch-at ys 2000) (/ (- 1.0 2.0) (Math/sqrt (/ 10.0 9.0))))) 1e-9)
        "a moving series is untouched")))

(deftest counts-need-their-window-covered
  ;; no data is not no crashes
  (let [ys (merge (zipmap (range 2000 2010) (repeat 0.0)) {2008 1.0})]
    (is (= 1.0 (#'lb/count10 ys 2009)))
    (is (nil? (#'lb/count10 ys 2015)) "six of ten years missing: unknown")
    (is (nil? (#'lb/count10 {} 2009)))))

(deftest currency-crises-by-laeven-and-valencia-s-rule
  ;; a depreciation against the dollar of 30% or more, at least 10 points
  ;; above the year before's; the first year of each five-year window
  (let [fx {2000 1.0 2001 1.05 2002 1.5 2003 2.1 2004 2.2 2005 2.3 2006 2.4 2007 2.5 2008 3.5 2009 3.6}]
    (is (= #{2002 2008} (lb/currency-crises fx)) "2003 (+40%) is not 10 points above 2002 (+43%); 2008 is six years on"))
  (is (= #{2003} (lb/currency-crises {2001 1.0 2002 1.25 2003 1.7})) "+36%, 11 points above +25%")
  (is (= #{} (lb/currency-crises {2001 1.0 2003 2.0})) "no year before: unknown, not a crisis"))

(deftest bnm-56c-23-banking-reads-the-penn-world-table-by-its-releases
  ;; row y is read at December of y + 1 and read PWT at y - 1; the latest
  ;; published at Dec 2015 was 2011 (PWT 8.0/8.1), and labour's share, the
  ;; capital stock and TFP did not exist before 8.0 (July 2013)
  (let [rs (bnm.releases/read-releases)
        ys (into {} (for [y (range 1990 2020)] [y (+ 0.5 (* 0.001 (- y 1990) (- y 1990)))]))
        pwt {"labsh" {"AAA" ys} "csh_i" {"AAA" ys} "rtfpna" {"AAA" ys} "rkna" {"AAA" ys} "rgdpna" {"AAA" ys}}
        ix (zipmap lb/extended-names (range))
        base (lb/extended-table [] pwt {} #{"AAA"} {})
        fixed (lb/extended-table [] pwt {} #{"AAA"} {} {:releases rs})
        at (fn [tb y k] (nth (tb ["AAA" y]) (ix k)))
        late (lb/extended-table [] (update-vals pwt (fn [m] (update-vals m (fn [ys] (into {} (for [[y x] ys] [(+ y 2) x])))))) {} #{"AAA"} {})]
    (is (some? (at base 2014 :labour-share)))
    (is (= (at late 2014 :labour-share) (at fixed 2014 :labour-share)) "2011's value, two years staler")
    (is (= (at late 2014 :investment-share) (at fixed 2014 :investment-share)))
    (is (= (at late 2014 :tfp3) (at fixed 2014 :tfp3)))
    (is (some? (at base 2010 :labour-share)))
    (is (nil? (at fixed 2010 :labour-share)) "Dec 2011: no labour share published yet")
    (is (nil? (at fixed 2010 :tfp3)))
    (is (some? (at fixed 2010 :investment-share)) "the investment share was")
    (is (= (at base 2014 :credit-wide) (at fixed 2014 :credit-wide)) "other columns untouched")))

(deftest bnm-9fg-a-gauge-flat-until-now-is-not-put-on-the-cap
  ;; world3 (the share of countries with an onset known in three years) is
  ;; 0 at every origin before a kind's first known onset; its spread is
  ;; then the 1e-12 variance floor, sd 1e-6, and its first move lands on
  ;; the cap at every country (food +5.00 at Dec 2007, docs/LEADING.md 4.3).
  ;; :stable (Welford's sums, a spread under 1e-9 or 1e-8 of the level
  ;; counted as none) reads it at the mean; off, the registered issues'
  (let [samples (concat (for [t (range 30) u (range 5)] [t [0.0 (double (+ u t))]])
                        (for [u (range 5)] [30 [0.2 (double u)]])
                        (for [u (range 5)] [31 [0.1 (double u)]]))
        base (#'lb/standardizer samples)
        fixed (#'lb/standardizer samples :stable)]
    (is (= 5.0 (first (base 30 [0.2 3.0]))) "the bug, kept off")
    (is (= 0.0 (first (fixed 30 [0.2 3.0]))))
    (is (< (Math/abs (- (second (base 30 [0.2 3.0])) (second (fixed 30 [0.2 3.0])))) 1e-9) "a varying gauge as before")
    (is (< 0.0 (first (fixed 31 [0.1 3.0])) 5.0) "once it has moved, its spread is real")))

(deftest bnm-96j-the-at-risk-set-follows-the-catalogue-s-rule
  ;; growth collapses: annual onsets (each January), once in five years.
  ;; Onsets January 2000 and 2005 (months 24000, 24060), each busy its year.
  (let [base {:onsets {"AAA" (sorted-set 24000 24060)}
              :busy {"AAA" (into (sorted-set) (concat (range 24000 24012) (range 24060 24072)))}
              :from {"AAA" 0} :through {"AAA" 30000}}
        rule (assoc base :grid [12 0] :refractory 60)
        year (fn [cat y] (let [t (+ (* 12 y) 11)] (#'lb/onset-in? cat "AAA" t t (+ t 24))))
        lead (fn [cat t] (#'lb/onset-in? cat "AAA" t (+ t 3) (+ t 12)))]
    (testing "without the rule's keys, as before: only busy months are left out"
      (is (nil? (year base 2000)) "busy")
      (is (false? (year base 2001)) "the bug: 2002-03 cannot hold an onset, yet the row is at risk")
      (is (false? (lead base (+ (* 12 2002) 11))) "the bug: no January in April-December 2003"))
    (testing "with them, rows the rule cannot make positive are not at risk"
      (is (nil? (year rule 2000)) "busy, as before")
      (is (nil? (year rule 2001)) "2002-03: within five years of 2000")
      (is (nil? (year rule 2002)) "2003-04")
      (is (true? (year rule 2003)) "2004-05: 2005 may, and does, hold one")
      (is (nil? (lead rule (+ (* 12 2002) 8))) "the window's January 2003 is within the five years")
      (is (nil? (lead rule (+ (* 12 2003) 8))) "and January 2004")
      (is (true? (lead rule (+ (* 12 2004) 8))) "January 2005 is not")))
  (let [rule {:onsets {"AAA" (sorted-set)} :busy {"AAA" (sorted-set)} :from {"AAA" 0} :through {"AAA" 30000} :grid [12 0]}
        lead (fn [cat t] (#'lb/onset-in? cat "AAA" t (+ t 3) (+ t 12)))]
    (is (nil? (lead rule (+ (* 12 2003) 11))) "an annual catalogue cannot date an onset in April-December")
    (is (false? (lead rule (+ (* 12 2003) 8))) "October to June holds a January")
    (is (false? (lead (assoc rule :grid [3 2]) (+ (* 12 2003) 11))) "a quarter-end catalogue can")
    (is (nil? (lead (assoc rule :barred {"AAA" #{(* 12 2004)}}) (+ (* 12 2003) 8)))
        "January 2004 barred (inflation: 2003 was in a run), the window's only January")))

(deftest the-theorys-width
  ;; t120: banking's variant appends its inputs after the theory's own
  (is (= 2 (lb/theory-width {})))
  (is (= 4 (lb/theory-width {:theory-world true :world-db {}})))
  (is (= 5 (lb/theory-width {:theory-world true :world-db {} :contagion {}}))))

(deftest a-crisis-is-busy-through-its-span
  ;; bnm-suj: events.tsv keeps onsets only, so :busy held the onset quarter
  ;; and the years inside a crisis stayed at risk; data/derived/
  ;; banking-spans.tsv carries each crisis's end
  (let [f (java.io.File/createTempFile "spans" ".tsv")]
    (spit f "IRL\t2008-09\t2013-12\tESRB\nGRC\t2010-05\t2010-05\tESRB\n")
    (is (= {"IRL" [[(+ (* 12 2008) 8) (+ (* 12 2013) 11)]] "GRC" [[(+ (* 12 2010) 4) (+ (* 12 2010) 4)]]}
           (lb/read-spans (str f)))))
  (let [irl08 (+ (* 12 2008) 8)
        cat {:onsets {"IRL" (sorted-set irl08)} :busy {"IRL" (sorted-set irl08 (inc irl08) (+ 2 irl08))}
             :from {"IRL" 0} :through {"IRL" (* 12 2030)}}
        spanned (lb/with-spans cat {"IRL" [[irl08 (+ (* 12 2013) 11)]] "XXX" [[0 5]]})
        t (+ (* 12 2011) 11)]
    (is (= (set (range irl08 (inc (+ (* 12 2013) 11)))) (set (get-in spanned [:busy "IRL"]))))
    (is (nil? (get-in spanned [:busy "XXX"])) "a country outside the catalogue stays out")
    (is (false? (#'lb/onset-in? cat "IRL" t t (+ t 24))) "before: 2012 is at risk mid-crisis")
    (is (nil? (#'lb/onset-in? spanned "IRL" t t (+ t 24))) "after: not at risk")
    (let [t2 (+ (* 12 2014) 11)]
      (is (false? (#'lb/onset-in? spanned "IRL" t2 t2 (+ t2 24))) "at risk again a year after the end"))
    (is (= (lb/with-spans cat {}) cat))))

(deftest the-lattice's-own-catalogue-takes-the-spans
  ;; t127 ran identical to t125-base: build makes its own catalogue from the
  ;; JST rows, so the spans must reach it there, not only the run's cats
  (let [irl08 (+ (* 12 2008) 8)
        cat {:onsets {"IRL" (sorted-set irl08)} :busy {"IRL" (sorted-set irl08)}
             :from {"IRL" 0} :through {"IRL" (* 12 2030)}}
        spans {"IRL" [[irl08 (+ (* 12 2013) 11)]]}]
    (is (= cat (lb/run-catalogue cat {})))
    (is (true? (:unknown-past-through (lb/run-catalogue cat {:catalogue-through true}))))
    (is (= (lb/with-spans cat spans) (lb/run-catalogue cat {:banking-spans spans})))))

(deftest pit-3-the-extended-pwt-profit-rate-waits-for-the-pwt-it-is-built-from
  ;; PIT 3 (bnm-7yg.8.3.3, audit 3): EPWT is built from PWT, so under
  ;; :epwt-gate a year is not read before PWT published it
  (let [rs (bnm.releases/read-releases)
        ys (into {} (for [y (range 1980 2020)] [y (+ 10.0 (* 0.01 (- y 1980) (- y 1980)))]))
        annual {"epwt_profit_rate" {"AAA" ys}}
        ix (zipmap lb/extended-names (range))
        at (fn [tb y k] (nth (tb ["AAA" y]) (ix k)))
        base (lb/extended-table [] {} {} #{"AAA"} annual {:releases rs})
        gated (lb/extended-table [] {} {} #{"AAA"} annual {:releases rs :epwt-gate true})
        late (lb/extended-table [] {} {} #{"AAA"} {"epwt_profit_rate" {"AAA" (into {} (for [[y x] ys] [(+ y 2) x]))}} {:releases rs})]
    (is (some? (at base 2014 :profit-rate)))
    (is (= (at late 2014 :profit-rate) (at gated 2014 :profit-rate)) "PWT had published 2011 by Dec 2015: two years staler than y - 1")
    (is (= (at late 2014 :profit-rate3) (at gated 2014 :profit-rate3)))
    (is (= (at base 2014 :profit-rate) (at (lb/extended-table [] {} {} #{"AAA"} annual {:epwt-gate true}) 2014 :profit-rate))
        "without the release table there is nothing to gate on")))

(deftest pit-3-the-oecd-valuation-reads-two-quarters-back
  ;; PIT 3 (bnm-7yg.8.3.3, audit 14): the OECD's price-to-income and rent
  ;; come out 4-6 months after the quarter; the base reads one quarter back
  (let [t (+ 11 (* 12 2003)) q (quot (- t 2) 3)]
    (is (= (dec q) (lb/valuation-quarter t false)))
    (is (= (- q 2) (lb/valuation-quarter t true)))))

(deftest pit-4-the-release-calendar-reaches-what-is-published-and-the-labels
  ;; PIT 4 (bnm-7yg.8.3.4, audit 8, 9, 16): under a catalogue's :pit-calendar
  ;; a catalogue published each year in month r (:release) has published
  ;; through December of the year before once month r is reached, else the
  ;; year before that; labels wait for the release of their window's end
  (let [m (fn [y mo] (+ (* 12 y) (dec mo)))
        rel {:known-lag 18 :release {:month 9}}
        pit (assoc rel :pit-calendar true)]
    (is (= (- (m 2011 3) 18) (lb/published-through rel (m 2011 3))) "without the flag: the lag")
    (is (= (m 2009 12) (lb/published-through pit (m 2011 3))) "March 2011: UCDP's 2010 not out until October")
    (is (= (m 2010 12) (lb/published-through pit (m 2011 10))))
    (is (= (- (m 2011 3) 12) (lb/published-through {:known-lag 12 :pit-calendar true} (m 2011 3))) "no calendar: the lag")
    (is (= (+ (m 2011 2) 18) (lb/label-known-at rel (m 2011 2))) "without the flag: hi + lag")
    (is (= (m 2012 10) (lb/label-known-at pit (m 2011 2))) "a window ending Feb 2011 waits for October 2012")
    (is (= (+ (m 2011 11) 18) (lb/label-known-at pit (m 2011 11))) "hi + 18 later than the release: kept")
    (is (= (+ (m 2011 2) 12) (lb/label-known-at {} (m 2011 2))) "no lag given: the lattice's 12")))

(deftest pit-5-no-pwt-before-its-first-release
  ;; PIT 5 (audit 13): PWT 5 came out May 1991; row 1988 is read at
  ;; December 1989, before any PWT, so under strict releases its PWT columns
  ;; are unknown
  (let [rs (bnm.releases/read-releases)
        ys (into {} (for [y (range 1960 2020)] [y (+ 0.5 (* 0.001 (- y 1960)))]))
        pwt {"labsh" {"AAA" ys} "csh_i" {"AAA" ys} "rtfpna" {"AAA" ys} "rkna" {"AAA" ys} "rgdpna" {"AAA" ys}}
        ix (zipmap lb/extended-names (range))
        at (fn [tb y k] (nth (tb ["AAA" y]) (ix k)))
        loose (lb/extended-table [] pwt {} #{"AAA"} {} {:releases rs})
        strict (lb/extended-table [] pwt {} #{"AAA"} {} {:releases (bnm.releases/strict rs)})]
    (is (some? (at loose 1988 :investment-share)) "the offset's fallback")
    (is (nil? (at strict 1988 :investment-share)))
    (is (= (at loose 1995 :investment-share) (at strict 1995 :investment-share)) "after PWT 5: as before")))

(deftest credit-by-data-year-as-known-at-an-origin
  ;; bnm-7yg.8.3.6: the BIS-or-WDI choice and the years read were taken from
  ;; the whole file; as of an origin, only what was published by then
  (let [q4 (fn [y] (+ 11 (* 12 y)))
        bis (sk/series (for [y (range 2000 2012)] [(q4 y) (+ (q4 y) 6) (double y)]))
        wdi (sk/series (for [y (range 1980 2012)] [(q4 y) (+ (q4 y) 9) (* -1.0 y)]))
        db {["A" "finance/credit_gdp"] bis ["A" "finance/private_credit_gdp"] wdi}
        t96 (q4 1996)]
    (testing "legacy: the BIS's twelve years win, from the whole file"
      (is (= 12 (count (lb/credit-by-year db "A" nil))))
      (is (= 2011.0 (get (lb/credit-by-year db "A" nil) 2011))))
    (testing "as of December 1996: no BIS yet, WDI through 1995"
      (let [c (lb/credit-by-year db "A" t96)]
        (is (= -1995.0 (get c 1995)))
        (is (nil? (get c 1996)) "1996 published in September 1997")))
    (testing "as of December 2012 the BIS has its ten years"
      (is (= 2011.0 (get (lb/credit-by-year db "A" (q4 2012)) 2011))))
    (testing "by-data-year as of t drops what was not out"
      (is (= #{2000} (set (keys (lb/by-data-year db "A" "finance/credit_gdp" (+ (q4 2000) 6))))))
      (is (empty? (lb/by-data-year db "A" "finance/credit_gdp" (+ (q4 2000) 5)))))))

(deftest the-year-row's-names-cover-its-backcast-sources
  ;; :loans-to-deposits is both a stabilizer and an extended dimension, JST's both times
  (is (= [:loans-to-deposits] (for [[n c] (frequencies lb/year-raw-names) :when (> c 1)] n)))
  (is (every? (set lb/year-raw-names) (keys lb/year-raw-sources)))
  (is (= #{"jst" "bvx" "mv" "epwt" "wid" "gdd" "romer"} (set (vals lb/year-raw-sources))))
  (is (every? (set (keys (bnm.known/read-first-public))) (vals lb/year-raw-sources)) "every source has a date"))

(deftest a-known-floor-holds-onsets-to-their-year's-first-edition
  ;; bnm-7yg.8.3.6: growth, inflation and currency onsets are read from
  ;; annual WDI data; a year's onset is known no earlier than the edition
  ;; first holding the year
  (let [floor {1990 (+ 3 (* 12 1992)) 1991 (+ 3 (* 12 1993))}
        cat {:onsets {"A" (sorted-set (* 12 1990) (* 12 1991))} :known-lag 18 :known-floor floor}]
    (is (= (+ 3 (* 12 1992)) (lb/known-month cat (* 12 1990))) "April 1992, not July 1991")
    (is (= [(* 12 1990)] (lb/known-onsets cat "A" (+ 3 (* 12 1992)))))
    (is (= (+ 18 (* 12 1990)) (lb/known-month (dissoc cat :known-floor) (* 12 1990))) "without the floor, the lag")
    (testing "published through the last December whose edition is out, and no later than the lag"
      (is (= (+ 11 (* 12 1990)) (lb/published-through cat (+ 5 (* 12 1992)))))
      (is (= (dec (* 12 1990)) (lb/published-through cat (dec (+ 3 (* 12 1992)))))
          "before 1990's edition: the lag's month, cut to 1989's December")
      (is (= (- (+ 7 (* 12 1993)) 18) (lb/published-through cat (+ 7 (* 12 1993)))) "the lag binds"))
    (is (= (+ 3 (* 12 1992)) (lb/label-known-at cat (* 12 1990))) "a window resolves with its year's edition")
    (is (= (+ 18 11 (* 12 1990)) (lb/label-known-at cat (+ 11 (* 12 1990)))) "or its lag, the later")))

(deftest extended-table-reads-pwt-as-of-its-editions
  ;; bnm-7yg.8.3.6: row y (read at December y + 1) from the newest PWT
  ;; edition published by then holding the country
  (let [mi (fn [y mo] (+ (* 12 y) (dec mo)))
        csh (fn [ys] (into {} (for [y ys] [y (+ 0.2 (* 0.001 (- y 1980)))])))
        pv {"csh_i" (bnm.known/vintages [{:vintage "5.6" :published (mi 1995 1) :rows {"A" (csh (range 1970 1993))}}
                                         {:vintage "6.1" :published (mi 2002 10) :rows {"A" (csh (range 1970 2001)) "B" (csh (range 1970 2001))}}])}
        ext (lb/extended-table [] {} {} ["A" "B"] {} {:pwt-vintages pv})
        ix (zipmap lb/extended-names (range))
        inv (fn [u y] (nth (get ext [u y]) (ix :investment-share)))]
    (is (some? (inv "A" 1996)) "Dec 1997: PWT 5.6, through 1992")
    (is (nil? (inv "B" 1996)) "B in no edition before 6.1")
    (is (some? (inv "B" 2002)) "Dec 2003: PWT 6.1")))

(deftest banking's-editions-read-and-date
  (if-let [missing (seq (remove #(.exists (java.io.File. ^String %)) ["data/raw/vintages/laeven-valencia/2018-wp18206/onsets.tsv" "data/raw/slow/lv/lv2026.csv" "data/raw/slow/rr/onsets.csv" "data/slow/events.tsv"]))]
    (println "skipped: no" (first missing))
    (do
  (let [eds (lb/banking-editions [])
        by (group-by :source eds)]
    (is (= 5 (count (by "lv"))))
    (is (= (sort-by :published eds) eds))
    (is (contains? (get-in (first (by "lv")) [:onsets "ARG"]) 1980) "LV 2008 lists Argentina 1980")
    (is (not (contains? (get-in (nth (by "lv") 3) [:onsets "ARG"]) 1995)) "borderline left out")
    (let [cat (lb/with-editions {:onsets {"AZE" (sorted-set (* 12 2015))} :known-lag 18} eds true)]
      (is (not-any? #{(* 12 2015)} (lb/known-onsets cat "AZE" (* 12 2020))) "AZE 2015 first listed in 2026")
      (is (some #{(* 12 2015)} (lb/known-onsets cat "AZE" (* 12 2027)))))))))
