(ns bnm.lattice-banking-test
  (:require [bnm.aftermath :as af]
            [bnm.benchmarks :as bm]
            [bnm.lattice-banking :as lb]
            [bnm.lattice-political :as lp]
            [bnm.watchlist :as wl]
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
  ;; row y is read at December of y + 1; the latest PWT published at Dec
  ;; 2015 held 2011 (PWT 8.0/8.1), and labour's share, the capital stock and
  ;; TFP did not exist before 8.0 (July 2013)
  (let [ys (into {} (for [y (range 1990 2020)] [y (+ 0.5 (* 0.001 (- y 1990) (- y 1990)))]))
        pwt {"labsh" {"AAA" ys} "csh_i" {"AAA" ys} "rtfpna" {"AAA" ys} "rkna" {"AAA" ys} "rgdpna" {"AAA" ys}}
        ix (zipmap lb/extended-names (range))
        tb (lb/extended-table [] pwt {} #{"AAA"} {})
        to-2011 (lb/extended-table [] (update-vals pwt (fn [m] (update-vals m #(into {} (filter (fn [[y _]] (<= y 2011)) %))))) {} #{"AAA"} {})
        at (fn [t y k] (nth (t ["AAA" y]) (ix k)))]
    (is (some? (at tb 2014 :labour-share)))
    (is (= (at to-2011 2014 :labour-share) (at tb 2014 :labour-share)) "2011's value: nothing later read")
    (is (= (at to-2011 2014 :investment-share) (at tb 2014 :investment-share)))
    (is (= (at to-2011 2014 :tfp3) (at tb 2014 :tfp3)))
    (is (nil? (at tb 2010 :labour-share)) "Dec 2011: no labour share published yet")
    (is (nil? (at tb 2010 :tfp3)))
    (is (some? (at tb 2010 :investment-share)) "the investment share was")))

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
  (is (= 4 (lb/theory-width {:theory-world true :world-db {}}))))

(deftest pit-3-the-extended-pwt-profit-rate-waits-for-the-pwt-it-is-built-from
  ;; PIT 3 (bnm-7yg.8.3.3, audit 3): EPWT is built from PWT, so a year is not
  ;; read before PWT published it: at Dec 2015 PWT held 2011
  (let [ys (into {} (for [y (range 1980 2020)] [y (+ 10.0 (* 0.01 (- y 1980) (- y 1980)))]))
        ix (zipmap lb/extended-names (range))
        at (fn [tb y k] (nth (tb ["AAA" y]) (ix k)))
        tb (lb/extended-table [] {} {} #{"AAA"} {"epwt_profit_rate" {"AAA" ys}})
        to-2011 (lb/extended-table [] {} {} #{"AAA"} {"epwt_profit_rate" {"AAA" (into {} (filter (fn [[y _]] (<= y 2011)) ys))}})]
    (is (some? (at tb 2014 :profit-rate)))
    (is (= (at to-2011 2014 :profit-rate) (at tb 2014 :profit-rate)) "nothing past 2011 read")
    (is (= (at to-2011 2014 :profit-rate3) (at tb 2014 :profit-rate3)))))

(deftest pit-3-the-oecd-valuation-reads-two-quarters-back
  ;; PIT 3 (bnm-7yg.8.3.3, audit 14): the OECD's price-to-income and rent
  ;; come out 4-6 months after the quarter
  (let [t (+ 11 (* 12 2003)) q (quot (- t 2) 3)]
    (is (= (- q 2) (lb/valuation-quarter t)))))

(deftest pit-4-the-release-calendar-reaches-what-is-published-and-the-labels
  ;; PIT 4 (bnm-7yg.8.3.4, audit 8, 9, 16): a catalogue published each year
  ;; in month r (:release) has published through December of the year
  ;; before once month r is reached, else the year before that; labels wait
  ;; for the release of their window's end
  (let [m (fn [y mo] (+ (* 12 y) (dec mo)))
        rel {:known-lag 18 :release {:month 9}}]
    (is (= (m 2009 12) (lb/published-through rel (m 2011 3))) "March 2011: UCDP's 2010 not out until October")
    (is (= (m 2010 12) (lb/published-through rel (m 2011 10))))
    (is (= (- (m 2011 3) 12) (lb/published-through {:known-lag 12} (m 2011 3))) "no calendar: the lag")
    (is (= (m 2012 10) (lb/label-known-at rel (m 2011 2))) "a window ending Feb 2011 waits for October 2012")
    (is (= (m 2012 10) (lb/label-known-at rel (m 2011 11))) "the release, the lag aside")
    (is (= (+ (m 2011 2) 12) (lb/label-known-at {} (m 2011 2))) "no lag given: the lattice's 12")))

(deftest pit-5-no-pwt-before-its-first-release
  ;; PIT 5 (audit 13): PWT 5 came out May 1991; row 1988 is read at
  ;; December 1989, before any PWT, so its PWT columns are unknown
  (let [ys (into {} (for [y (range 1960 2020)] [y (+ 0.5 (* 0.001 (- y 1960)))]))
        pwt {"labsh" {"AAA" ys} "csh_i" {"AAA" ys} "rtfpna" {"AAA" ys} "rkna" {"AAA" ys} "rgdpna" {"AAA" ys}}
        ix (zipmap lb/extended-names (range))
        tb (lb/extended-table [] pwt {} #{"AAA"} {})
        at (fn [y k] (nth (tb ["AAA" y]) (ix k)))]
    (is (nil? (at 1988 :investment-share)))
    (is (some? (at 1995 :investment-share)) "after PWT 5")))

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

(deftest a-late-listed-onset-is-unknown-to-every-reader-until-listed
  ;; code review of 2 December 2026: Azerbaijan's 2015 onset is first listed in
  ;; the 2026 edition; the tension resets, the aftermath kernels, the
  ;; benchmarks and the long-run share read the final catalogue instead
  (let [m (* 12 2015)
        arm (* 12 2009)
        eds [{:source "lv" :published (* 12 2012) :onsets {"ARM" #{2009}}}
             {:source "lv" :published (+ 6 (* 12 2026)) :onsets {"ARM" #{2009} "AZE" #{2015}}}]
        final {:onsets {"AZE" (sorted-set m) "ARM" (sorted-set arm)} :known-lag 18}
        cat (lb/with-editions final eds false)
        t (+ 11 (* 12 2017))
        later (+ 11 (* 12 2026))]
    (testing "the onsets the catalogue showed"
      (is (empty? (lb/onsets-at cat "AZE" t)))
      (is (= [m] (seq (lb/onsets-at cat "AZE" later))))
      (is (= [arm] (seq (lb/onsets-at cat "ARM" t))))
      (is (= [m] (seq (lb/onsets-at final "AZE" t))) "no editions: the final catalogue, as before"))
    (testing "benchmarks"
      (is (false? (bm/last-12? cat "AZE" (+ m 20))))
      (is (false? (bm/ten-years? cat "AZE" t)))
      (is (= 0.0 (bm/long-run-share cat ["AZE" "ARM"] "AZE" t)))
      (is (= 0.5 (bm/long-run-share cat ["AZE" "ARM"] "AZE" later))))
    (testing "aftermath kernels"
      (let [row (af/known-row {"b" (:onsets final)} (fn [_ t] (lb/published-through cat t)) "b" ["b"] ["AZE" "ARM"]
                              (fn [_ u t] (lb/onsets-at cat u t)))]
        (let [none (af/known-row {"b" {"ARM" [arm]}} (fn [_ t] (lb/published-through cat t)) "b" ["b"] ["AZE" "ARM"])]
          (is (= (none "AZE" t) (row "AZE" t)) "as if AZE had no onset")
          (is (not= (none "AZE" later) (row "AZE" later)) "and counted once listed"))))
    (testing "watch-list and ledger history: persistence, climatology, hard rows (second review, 2 December 2026)"
      (let [cat (assoc-in cat [:from "AZE"] (* 12 1975))
            early (* 12 1995)
            cat (-> cat (assoc-in [:onsets "AZE"] (sorted-set early m))
                    (assoc :as-of-onsets (fn [u tt] (cond-> (if (= u "AZE") [early] []) (>= tt (+ 6 (* 12 2026))) (conj m)))))
            h (wl/origin-history cat "AZE" t)]
        (is (= (- (/ (- t early) 12.0)) (:pers h)) "the 1995 onset, not the unlisted 2015 one")
        (is (= (/ 1.0 (/ (- t (* 12 1975)) 12.0)) (:clim h)) "one onset known, not two")
        (is (true? (:hard h)) "no onset known in the ten years to 2017")
        (is (= (- (/ (- later m) 12.0)) (:pers (wl/origin-history cat "AZE" later))) "once listed, 2015 counts")))
    (testing "tension resets when the onset is known by its editions"
      (let [r (lb/resolution-months cat "AZE")]
        (is (= 1 (count r)))
        (is (>= (first r) (+ 6 (* 12 2026))))
        (is (= #{(lb/known-month final m)} (set (lb/resolution-months final "AZE"))) "no editions: as before")))))

(deftest the-half-decade-vector-is-masked-under-exclude
  ;; code review, 2 December 2026: JST first public October 2016
  (let [r {:specific-long {:credit 1.0 :mortgages 1.0 :house-prices 1.0 :credit-gap-z 1.0}
           :invariant {:norm-long 1.0 :resonance 1.0 :since-world-wave 1.0} :process {:world-k10 1.0}}
        jst (into {} (for [y (range 1990 2021)] [["USA" y] r]))
        cat {:onsets {"USA" (sorted-set (* 12 2008))} :known-lag 18 :from {"USA" (* 12 1950)}}
        fp {"jst" (+ 9 (* 12 2016))}
        t (+ 11 (* 12 2014))
        masked ((:half-decade (lb/annual-raw jst {} cat {:first-public fp})) "USA" t)
        open ((:half-decade (lb/annual-raw jst {} cat {})) "USA" t)]
    (is (= (count lb/half-raw-names) (count open)))
    (is (= 1.0 (first open)) "allowed: the Macrohistory row is read")
    (is (every? nil? (map #(nth masked (.indexOf lb/half-raw-names %)) (keys lb/half-raw-sources))) "before JST was public: nothing")
    (is (= (subvec open 6 9) (subvec masked 6 9)) "the catalogue's history is kept")
    (is (= 1.0 (first ((:half-decade (lb/annual-raw jst {} cat {:first-public fp})) "USA" (+ 11 (* 12 2017))))) "after: read")))

(deftest bnm-09t-at-risk-as-published-at-the-origin
  ;; onset January 2000 (24000), busy its year, known 18 months on
  (let [base {:onsets {"AAA" (sorted-set 24000)}
              :busy {"AAA" (into (sorted-set) (range 24000 24012))}
              :from {"AAA" 0} :through {"AAA" 30000} :known-lag 18 :grid [12 0] :refractory 60}
        pub (assoc base :at-risk-published true)
        year (fn [cat t] (#'lb/onset-in? cat "AAA" t t (+ t 24)))]
    (testing "a crisis not yet published leaves the row at risk, labelled by the window"
      (is (nil? (year base 24011)) "final data: busy in 2000")
      (is (false? (year pub 24011)) "at December 2000 nothing of 2000 is published; no onset in 2001-02"))
    (testing "the refractory gap starts once the onset is published"
      (is (nil? (year base 24023)))
      (is (nil? (year pub 24023)) "known at 24018: 2002-03 are within five years")))
  (testing "busy months after the origin are not read"
    (let [base {:onsets {"AAA" (sorted-set)} :busy {"AAA" (sorted-set 24013)}
                :from {"AAA" 0} :through {"AAA" 30000} :known-lag 3}
          lead (fn [cat t] (#'lb/onset-in? cat "AAA" t (+ t 3) (+ t 12)))]
      (is (nil? (lead base 24011)) "final data: busy in the window's run-up")
      (is (false? (lead (assoc base :at-risk-published true) 24011)))))
  (testing "a barred month is read once its year is over and published"
    (let [base {:onsets {"AAA" (sorted-set)} :busy {"AAA" (sorted-set)} :from {"AAA" 0} :through {"AAA" 30000}
                :known-lag 18 :grid [12 0] :barred {"AAA" #{24036 24048}}}
          year (fn [cat t] (#'lb/onset-in? cat "AAA" t t (+ t 24)))
          pub (assoc base :at-risk-published true)]
      (is (nil? (year base 24035)) "final data: January 2003 and 2004 barred")
      (is (false? (year pub 24035)) "at December 2002 neither 2002 nor 2003 is published")
      (is (= #{24036} (get-in (#'lb/published-at-risk (assoc pub :known-lag 0) "AAA" 24035) [:barred "AAA"]))
          "with no lag, 2002's bar is read at its December; 2003's year is not over"))))

(deftest t191-split-learns-the-final-at-risk-set
  ;; t191-split: under :at-risk-train-final a kind is scored at risk as
  ;; published and learns at risk on the final data; onset January 2000,
  ;; busy its year, known 18 months on
  (let [base {:onsets {"AAA" (sorted-set 24000)}
              :busy {"AAA" (into (sorted-set) (range 24000 24012))}
              :from {"AAA" 0} :through {"AAA" 30000} :known-lag 18 :grid [12 0] :refractory 60}
        pub (assoc base :at-risk-published true)
        split (assoc pub :at-risk-train-final true)
        tg (fn [cat t] (lb/onset-target cat ["AAA"] t t (+ t 24)))
        k (fn [t] (lb/label-known-at base (+ t 24)))]
    (testing "as before without the key"
      (is (nil? (tg base 24011)))
      (is (= {:y false :known-at (k 24011)} (tg pub 24011)))
      (is (= (tg base 24011) (tg (assoc base :at-risk-train-final true) 24011)) "nothing without :at-risk-published"))
    (testing "at risk only as published: scored, not learned"
      (is (= {:y false :known-at (k 24011) :learn false} (tg split 24011))))
    (testing "at risk on both: learned on the final label, scored on the published one"
      (is (= {:y false :known-at (k 24071)} (tg pub 24071)))
      (is (= {:y false :known-at (k 24071) :score false} (tg split 24071))))
    (testing "an aggregate learns only its members at risk on the final data"
      (let [two (-> split
                    (assoc-in [:onsets "AAA"] (sorted-set 24000 24030))
                    (assoc-in [:onsets "BBB"] (sorted-set))
                    (assoc-in [:busy "BBB"] (sorted-set))
                    (assoc-in [:from "BBB"] 0) (assoc-in [:through "BBB"] 30000))]
        (is (= {:y false :known-at (k 24011) :score true}
               (lb/onset-target two ["AAA" "BBB"] 24011 24011 24035))
            "AAA, at risk only as published, has the onset; BBB, at risk on both, has none")))))

;; bnm-suj restored for t193 (docs/CALIBRATION.md, step 3)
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
    (is (= (lb/with-spans cat spans) (lb/run-catalogue cat {:banking-spans spans})))))


(deftest a-window-past-the-catalogue's-coverage-is-not-resolved
  ;; a live world steps past where a held catalogue edition reaches: a
  ;; window it doesn't cover is unknown, never a quiet "no onset"
  (let [cat {:onsets {"AAA" (sorted-set 100)} :busy {"AAA" (sorted-set)}
             :from {"AAA" 0} :through {"AAA" 200} :known-lag 3}]
    (is (false? (#'lb/onset-in? cat "AAA" 150 150 200)) "a covered window without an onset")
    (is (true? (#'lb/onset-in? cat "AAA" 90 90 120)) "a covered window with one")
    (is (nil? (#'lb/onset-in? cat "AAA" 180 180 201)) "one month past the coverage")
    (is (nil? (lb/onset-target cat ["AAA"] 190 190 220)) "so the target too")
    (is (= {:y false :known-at 203} (lb/onset-target cat ["AAA"] 150 150 200)))))

(deftest a-label-splits-into-risk-at-issue-and-an-outcome-under-an-edition
  ;; deferred labels (docs/ROUND3.md): whether a unit is at risk is decided
  ;; at issue; whether it had an onset, under whichever edition is held
  ;; when the window is known, and a window an edition doesn't cover is
  ;; :uncovered, never false
  (let [cat {:onsets {"AAA" (sorted-set 100)} :busy {"AAA" (sorted-set 60)}
             :from {"AAA" 12} :through {"AAA" 200}}]
    (testing "risk at issue reads no coverage"
      (is (true? (lb/at-risk? cat "AAA" 150 150 201)) "past the coverage, still at risk")
      (is (false? (lb/at-risk? cat "AAA" 65 65 90)) "busy within the year before")
      (is (false? (lb/at-risk? cat "AAA" 5 5 20)) "before the unit is covered from")
      (is (false? (lb/at-risk? cat "BBB" 150 150 160)) "a unit the catalogue doesn't hold"))
    (testing "the outcome reads the edition"
      (is (true? (lb/outcome cat "AAA" 90 120)))
      (is (false? (lb/outcome cat "AAA" 150 200)))
      (is (= :uncovered (lb/outcome cat "AAA" 180 201))))
    (testing "onset-in? is the two together, as before"
      (doseq [[t lo hi] [[150 150 201] [65 65 90] [5 5 20] [90 90 120] [150 150 200]]]
        (is (= (#'lb/onset-in? cat "AAA" t lo hi)
               (when (lb/at-risk? cat "AAA" t lo hi)
                 (let [o (lb/outcome cat "AAA" lo hi)] (when-not (= :uncovered o) o))))
            (str [t lo hi]))))))

(deftest a-deferred-label-is-the-issue-time-label-once-covered
  ;; deferred labels (docs/ROUND3.md): risk frozen at issue, the outcome
  ;; resolved later; under an edition that covers the window it is exactly
  ;; onset-target's label, for every at-risk variant
  (let [base {:onsets {"AAA" (sorted-set 24000 24030) "BBB" (sorted-set 24050)}
              :busy {"AAA" (into (sorted-set) (range 24000 24012)) "BBB" (sorted-set)}
              :from {"AAA" 0 "BBB" 0} :through {"AAA" 30000 "BBB" 30000}
              :known-lag 18 :grid [12 0] :refractory 60}
        pub (assoc base :at-risk-published true)
        split (assoc pub :at-risk-train-final true)
        deferred (fn [cat units t lo hi]
                   (some->> (lb/deferred-target cat units t lo hi) (lb/resolve-label cat)))]
    (doseq [[nm cat] {"base" base "published" pub "split" split}
            units [["AAA"] ["BBB"] ["AAA" "BBB"]]
            t (range 23999 24120 12)]
      (is (= (lb/onset-target cat units t t (+ t 24)) (deferred cat units t t (+ t 24)))
          (str nm " " units " " t)))))

(deftest a-deferred-label-waits-for-coverage-and-never-reads-it-as-false
  (let [cat {:onsets {"AAA" (sorted-set 100) "BBB" (sorted-set)} :busy {"AAA" (sorted-set) "BBB" (sorted-set)}
             :from {"AAA" 0 "BBB" 0} :through {"AAA" 200 "BBB" 200} :known-lag 3}
        d (lb/deferred-target cat ["AAA" "BBB"] 190 190 220)]
    (testing "frozen at issue without reading coverage"
      (is (= {:units ["AAA" "BBB"] :lo 190 :hi 220} d))
      (is (nil? (lb/deferred-target (assoc-in cat [:busy "AAA"] (sorted-set 185)) ["AAA"] 190 190 220)) "busy: not at risk"))
    (testing "uncovered: pending"
      (is (nil? (lb/resolve-label cat d))))
    (testing "a later edition covers it: resolved, true or false"
      (let [ed2 (assoc cat :through {"AAA" 230 "BBB" 230})]
        (is (= {:y false :known-at 223} (lb/resolve-label ed2 d)))
        (is (= {:y true :known-at 223} (lb/resolve-label (update-in ed2 [:onsets "BBB"] conj 210) d)))))
    (testing "one unit covered, the other at the frontier: pending"
      (is (nil? (lb/resolve-label (assoc cat :through {"AAA" 230 "BBB" 200}) d))))
    (testing "a unit the edition marks ended is left out"
      (let [ed (assoc cat :through {"AAA" 230 "BBB" 200} :ended #{"BBB"})]
        (is (= {:y false :known-at 223} (lb/resolve-label ed d)))))
    (testing "a gap longer than five years reads as an end unless the edition says which units ended"
      (is (= {:y false :known-at 223} (lb/resolve-label (assoc cat :through {"AAA" 230 "BBB" 150}) d))))
    (testing "a temporary gap is not an end: the unit keeps the row pending, then counts"
      (let [gap (assoc cat :through {"AAA" 230 "BBB" 150} :ended #{})
            back (assoc cat :through {"AAA" 230 "BBB" 240} :onsets {"AAA" (sorted-set 100) "BBB" (sorted-set 215)})]
        (is (nil? (lb/resolve-label gap d)))
        (is (= {:y true :known-at 223} (lb/resolve-label back d)))))
    (testing "every unit ended: explicitly unresolvable, never a false onset"
      (is (= :unresolvable (lb/resolve-label (assoc cat :ended #{"AAA" "BBB"}) d))))))

(deftest ended-units-are-those-long-behind-the-edition's-frontier
  (let [th {"A" 300 "B" 288 "C" 264 "D" 240 "E" 239}]
    (is (= #{"E"} (lb/ended-units th)) "more than five years behind; a lag of a few years is not an end")))

(deftest a-deferred-row-at-risk-only-as-published-is-not-learned
  (let [split {:onsets {"AAA" (sorted-set 24000)}
               :busy {"AAA" (into (sorted-set) (range 24000 24012))}
               :from {"AAA" 0} :through {"AAA" 30000} :known-lag 18 :grid [12 0] :refractory 60
               :at-risk-published true :at-risk-train-final true}]
    (is (false? (:learn (lb/deferred-target split ["AAA"] 24011 24011 24035))) "frozen at issue, like onset-target's")))

(deftest the-kind-specs-carry-deferred-labels
  ;; each builder gives the lattice :deferred-target and :resolve over the
  ;; same catalogue and members as :target
  (let [cat {:onsets {"AAA" (sorted-set 24030)} :busy {"AAA" (sorted-set)} :from {"AAA" 0} :through {"AAA" 30000} :known-lag 3}
        members (fn [_] ["AAA"])
        scales [{:name :year :per 12 :horizon 24 :offset 0}]
        sp (lb/deferred-labels scales cat members)]
    (doseq [t [24011 24023 24035]]
      (is (= ((lp/target-fn scales cat members) :year "AAA" t)
             ((:resolve sp) ((:deferred-target sp) :year "AAA" t)))
          (str t)))))

(deftest a-window-over-a-gap-is-uncovered
  ;; a catalogue's from/through is one span, so years inside it with no
  ;; source data read as calm; :gaps holds those months, and a window that
  ;; touches one is not a label either way (OPEN-BASELINE, uncovered windows)
  (let [y (fn [yr] (* 12 yr))
        cat {:onsets {"AAA" (sorted-set (y 2005))} :busy {}
             :from {"AAA" (y 1990)} :through {"AAA" (+ 11 (y 2020))}
             :gaps {"AAA" (into (sorted-set) (range (y 2010) (y 2012)))}}
        t (fn [yr] (+ 11 (y yr)))]
    (is (nil? (#'lb/onset-in? cat "AAA" (t 2009) (t 2009) (+ (t 2009) 24))) "2010-11 is a gap")
    (is (= :uncovered (lb/outcome cat "AAA" (t 2009) (+ (t 2009) 24))))
    (is (false? (#'lb/onset-in? cat "AAA" (t 2013) (t 2013) (+ (t 2013) 24))) "after the gap, covered")
    (is (true? (#'lb/onset-in? cat "AAA" (t 2003) (t 2003) (+ (t 2003) 24))))
    (is (false? (lb/outcome cat "AAA" (t 2013) (+ (t 2013) 24))))
    (testing "a catalogue without :gaps is unchanged"
      (is (false? (#'lb/onset-in? (dissoc cat :gaps) "AAA" (t 2009) (t 2009) (+ (t 2009) 24)))))))

(deftest a-deferred-label-over-an-interior-gap
  ;; :gaps (econ-gaps.csv): the window is uncovered while the edition has a
  ;; gap there, so the row stays pending, never false; an edition that fills
  ;; it resolves the row once and later editions agree; a gap stays pending
  ;; however far behind the frontier it falls (review: no time-box)
  (let [cat {:onsets {"AAA" (sorted-set) "BBB" (sorted-set)} :busy {}
             :from {"AAA" 0 "BBB" 0} :through {"AAA" 270 "BBB" 270} :known-lag 3
             :gaps {"BBB" (into (sorted-set) (range 204 216))}}
        d (lb/deferred-target cat ["AAA" "BBB"] 190 190 220)]
    (is (= ["AAA" "BBB"] (:units d)) "frozen at issue; the gap is not read then")
    (is (nil? (lb/resolve-label cat d)) "pending while BBB's window is a gap")
    (let [filled (-> cat (update :gaps dissoc "BBB") (assoc-in [:onsets "BBB"] (sorted-set 210)))]
      (is (= {:y true :known-at 223} (lb/resolve-label filled d)) "the filling edition resolves it")
      (is (= {:y true :known-at 223} (lb/resolve-label (assoc filled :through {"AAA" 330 "BBB" 330}) d))
          "and later editions give the same label"))
    (is (nil? (lb/resolve-label (assoc cat :through {"AAA" 400 "BBB" 400}) d))
        "a gap far behind the frontier still waits, never false, never dropped")))

;; Review, 9 December 2026 (Gate 1): under :learn-at-resolution a row's
;; learning set (at risk on the final data) is read from the edition that
;; resolves it, never frozen from the edition held at issue; the scored
;; units (at risk as published) are frozen as before.

(def ^:private split-cat
  {:onsets {"AAA" (sorted-set) "BBB" (sorted-set)}
   :busy {"AAA" (sorted-set) "BBB" (sorted-set)}
   :from {"AAA" 0 "BBB" 0} :through {"AAA" 24020 "BBB" 24020} :known-lag 18 :grid [12 0] :refractory 60
   :at-risk-published true :at-risk-train-final true})

(defn- at-resolution [cat]
  (lb/deferred-labels [{:name :year :offset 0 :horizon 24}] cat {"w" ["AAA" "BBB"] "a" ["AAA"]}))

(deftest the-learning-set-is-read-at-resolution
  (let [issue ((:deferred-target-at-resolution (at-resolution split-cat)) :year "w" 24011)
        frozen ((:deferred-target (at-resolution split-cat)) :year "w" 24011)
        ;; a later edition: BBB had an onset just before origin (busy then), so on
        ;; the final data it was never at risk, and another in the window; AAA's
        ;; window is covered and calm
        e1 (-> split-cat (assoc :through {"AAA" 24040 "BBB" 24040})
               (assoc-in [:onsets "BBB"] (sorted-set 24005 24020))
               (assoc-in [:busy "BBB"] (into (sorted-set) (range 24005 24017))))]
    (testing "frozen at issue: the scored units, the window, origin and place; no learning set"
      (is (= (:units frozen) (:units issue)) "scored units unchanged")
      (is (= {:units ["AAA" "BBB"] :lo 24011 :hi 24035 :t 24011 :place "w"} issue))
      (is (= ["AAA" "BBB"] (:learn-units frozen)) "the old rule froze both"))
    (testing "the resolving edition decides who learns"
      (is (= {:y false :score true :known-at 24053} ((:resolve (at-resolution e1)) issue))
          "scored over both, learned over AAA alone: BBB out of the learning set")
      (is (= {:y true :score true :known-at 24053} (lb/resolve-label e1 frozen)) "the frozen set learned BBB's onset"))
    (testing "uncovered under the edition held: pending"
      (is (nil? ((:resolve (at-resolution split-cat)) issue))))))

(deftest a-published-only-row-is-not-learned-decided-at-resolution
  (let [busy (assoc-in split-cat [:busy "AAA"] (into (sorted-set) (range 24000 24012)))
        cat (-> busy (assoc-in [:onsets "AAA"] (sorted-set 24000)) (assoc :through {"AAA" 24040 "BBB" 24040}))
        lab (at-resolution cat)
        issue ((:deferred-target-at-resolution lab) :year "a" 24011)]
    (is (= ["AAA"] (:units issue)) "at risk as published: scored")
    (is (false? (:learn ((:deferred-target lab) :year "a" 24011))) "the old rule froze :learn false at issue")
    (is (not (contains? issue :learn)) "not frozen at issue")
    (is (false? (:learn ((:resolve lab) issue))) "no unit at risk on the final data: decided at resolution")))
