(ns bnm.recession-hold-test
  "--recession-hold true (bnm-5lr): banking's theory reads credit from
  before a recession. Credit that grows while output falls (2009, 2020's
  guaranteed loans) is distress or policy lending, not the expansion's
  boom that precedes crises, so at an origin whose row is a year of
  falling real GDP the theory reads the row of the origin before, up to
  `recession-hold-max` years back."
  (:require [bnm.known :as kn]
            [bnm.lattice-banking :as lb]
            [bnm.world-run :as wr]
            [clojure.test :refer [deftest is testing]]))

(deftest the-option
  (is (false? (wr/recession-hold-choice {})))
  (is (true? (wr/recession-hold-choice {:recession-hold "true"}))))

(deftest a-recession-row-reads-the-origin-before
  (let [rec #{["A" 35] ["B" 35] ["B" 23] ["C" 35] ["C" 23] ["C" 11]}
        h (fn [u t] (lb/held-origin (fn [u t] (contains? rec [u t])) u t))]
    (is (= 23 (h "A" 35)))
    (is (= 47 (h "A" 47)) "no recession: its own")
    (is (= 11 (h "B" 35)) "two recession years: two back")
    (is (= 2 lb/recession-hold-max))
    (is (= 11 (h "C" 35)) "never more than recession-hold-max back")))

(deftest a-recession-is-falling-real-gdp-in-the-row-year
  (let [r (lb/recession-of {"A" {2020 -7.4 2019 2.0}})]
    (is (true? (r "A" 2020)))
    (is (false? (r "A" 2019)))
    (is (false? (r "A" 2018)) "unknown: not a recession")
    (is (false? (r "B" 2020)))))

;; --recession-hold rows: the year row's ratio columns (stocks over GDP:
;; the stretches, booms, household and debt groups, wide credit) held at
;; the pre-recession origin for every group, not only the theory
(deftest the-rows-option
  (is (= :rows (wr/recession-hold-choice {:recession-hold "rows"})))
  (is (true? (wr/recession-hold-choice {:recession-hold "true"})) "t103: the theory only")
  (is (thrown? Exception (wr/recession-hold-choice {:recession-hold "yes"}))))

(deftest the-held-columns-are-the-ratios
  (is (= (vec (sort (distinct (concat (:stretches lb/year-groups) (:booms lb/year-groups) (:household lb/year-groups)
                                      (:debt lb/year-groups) (:credit-wide lb/year-groups)))))
         lb/recession-held-columns)))

(deftest a-recession-row-holds-its-ratio-columns
  (let [tb {["A" 11] [1.0 10.0] ["A" 23] [2.0 20.0] ["A" 35] [3.0 30.0] ["B" 23] [5.0 50.0]}
        held (lb/hold-columns tb (fn [u t] (= [u t] ["A" 35])) [0])]
    (is (= [2.0 30.0] (held ["A" 35])) "column 0 from the origin before, column 1 its own")
    (is (= [2.0 20.0] (held ["A" 23])))
    (is (= [5.0 50.0] (held ["B" 23])))
    (testing "the origin before missing: its own row"
      (is (= [5.0 50.0] ((lb/hold-columns tb (fn [u t] (= [u t] ["B" 23])) [0]) ["B" 23]))))))

(deftest under-rows-a-recession-covers-the-year-before-too
  (let [r (lb/recession-of {"A" {2020 -7.4}})
        ry (fn [t] (quot t 12))]
    (is (true? ((lb/recession-at r ry :rows) "A" (+ 11 (* 12 2021)))) "the debt columns read 2020 from the 2021 row")
    (is (false? ((lb/recession-at r ry true) "A" (+ 11 (* 12 2021)))) "the theory's rule: the row year alone")
    (is (true? ((lb/recession-at r ry true) "A" (+ 11 (* 12 2020)))))
    (is (false? ((lb/recession-at r ry :rows) "A" (+ 11 (* 12 2022)))))))

;; --recession-hold debt: only the IMF debt group's ratios held (the Dec
;; 2022 spike's group), the credit stretches and the theory's row as read
(deftest the-debt-option
  (is (= :debt (wr/recession-hold-choice {:recession-hold "debt"})))
  (is (= (:debt lb/year-groups) (lb/held-columns-for :debt)))
  (is (= lb/recession-held-columns (lb/held-columns-for :rows)))
  (is (nil? (lb/held-columns-for true)) "t103: the theory's row only")
  (is (false? (lb/theory-held? :debt)))
  (is (true? (lb/theory-held? :rows)))
  (is (true? (lb/theory-held? true)))
  (let [r (lb/recession-of {"A" {2020 -7.4}})]
    (is (true? ((lb/recession-at r #(quot % 12) :debt) "A" (+ 11 (* 12 2021)))) "the debt columns read the year before")))

;; Audit 15 (bug triage, 3 December 2026): the flag reads growth as first
;; printed, from the newest WDI archive edition out by the origin that holds
;; the year; total growth = (1 + per head)(1 + population) - 1
(defn- store [& eds] (kn/vintages (for [[pub rows] eds] {:vintage (str pub) :published pub :rows rows})))

(deftest a-recession-is-read-from-the-first-print-out-at-the-origin
  (let [dec2001 (+ 11 (* 12 2001)) dec2003 (+ 11 (* 12 2003))
        gpc (store [(+ 3 (* 12 2002)) {"A" {2001 -0.5}}] [(+ 3 (* 12 2003)) {"A" {2001 1.5}} ])
        pop (store [(+ 3 (* 12 2002)) {"A" {2001 1.0}}] [(+ 3 (* 12 2003)) {"A" {2001 1.0}}])
        r (lb/recession-of-prints gpc pop)]
    (is (false? (r "A" 2001 dec2001)) "no edition out yet: unknown, not a recession")
    (is (false? (r "A" 2001 (+ 11 (* 12 2002)))) "-0.5% per head, +1% people: total +0.495%")
    (is (false? (r "A" 2001 dec2003)))
    (is (false? (r "B" 2001 dec2003)) "unit not held")))

(deftest a-first-print-recession-is-flagged-until-revised
  (let [gpc (store [(+ 3 (* 12 2002)) {"A" {2001 -2.0}}] [(+ 3 (* 12 2004)) {"A" {2001 0.5}}])
        pop (store [(+ 3 (* 12 2002)) {"A" {2001 1.0}}])
        r (lb/recession-of-prints gpc pop)]
    (is (true? (r "A" 2001 (+ 11 (* 12 2002)))) "-2% per head, +1% people: total -1.02%")
    (is (true? (r "A" 2001 (+ 11 (* 12 2003)))))
    (is (false? (r "A" 2001 (+ 11 (* 12 2004)))) "revised to growth in the 2004 edition")))

(deftest the-newest-edition-holding-the-year-is-read
  (let [gpc (store [(+ 3 (* 12 2002)) {"A" {2001 -3.0}}] [(+ 3 (* 12 2003)) {"A" {2000 1.0}}])
        pop (store [(+ 3 (* 12 2002)) {"A" {2001 0.0}}])
        r (lb/recession-of-prints gpc pop)]
    (is (true? (r "A" 2001 (+ 11 (* 12 2003)))) "the 2003 edition does not hold 2001: the 2002 one's print")))

(deftest the-origin-reaches-the-flag
  (let [gpc (store [(+ 3 (* 12 2021)) {"A" {2020 -7.4}}])
        pop (store [(+ 3 (* 12 2021)) {"A" {2020 0.0}}])
        r (lb/recession-of-prints gpc pop)
        ry (fn [t] (quot t 12))]
    (is (false? ((lb/recession-at r ry true) "A" (+ 11 (* 12 2020)))) "2020's print not out at December 2020")
    (is (true? ((lb/recession-at r ry :rows) "A" (+ 11 (* 12 2021)))) "out by December 2021: the rows read 2020")))

(deftest the-revised-rule-still-takes-an-origin
  (let [r (lb/recession-of {"A" {2020 -7.4}})]
    (is (true? (r "A" 2020 0)))))
