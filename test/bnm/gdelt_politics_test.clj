(ns bnm.gdelt-politics-test
  (:require [bnm.gdelt-politics :as gp]
            [bnm.time :as t]
            [clojure.test :refer [deftest is testing]]))

(defn- are-g [p cases]
  (doseq [[x s] cases]
    (is (= s (gp/fmt-g x p)) (str "%." p "g of " x))))

(deftest python-g-formatting
  (testing "%g: six significant digits, trailing zeros dropped"
    (are-g 6 [[0.0 "0"] [-0.0 "-0"] [1.0 "1"] [28114.0 "28114"] [123456.0 "123456"]
              [1234567.0 "1.23457e+06"] [100.0 "100"] [2.5 "2.5"] [-2.5 "-2.5"]
              [0.0001 "0.0001"] [0.00001 "1e-05"] [1.5e-5 "1.5e-05"] [1e16 "1e+16"]
              [1e100 "1e+100"] [1.5e-300 "1.5e-300"] [0.1 "0.1"]
              ;; exact ties round to even; 999999.5 carries into the exponent
              [999999.5 "1e+06"] [999998.5 "999998"] [1234565.0 "1.23456e+06"]
              [1234575.0 "1.23458e+06"]]))
  (testing "%.3g rounds the double's exact value, not its shortest repr"
    (are-g 3 [[0.125 "0.125"] [2.675 "2.67"] [1.005 "1"] [1234.0 "1.23e+03"]
              [2.74 "2.74"] [999.5 "1e+03"] [0.0012345 "0.00123"]]))
  (testing "%.2g on an exact tie"
    (are-g 2 [[0.125 "0.12"] [0.375 "0.38"]]))
  (testing "%.10g"
    (are-g 10 [[0.30000000000000004 "0.3"] [(/ 1.0 3.0) "0.3333333333"]
               [123.456 "123.456"] [12345678901.0 "1.23456789e+10"]
               [0.000123456789012 "0.000123456789"]])))

(deftest month-of-bin
  (is (= "1970-01" (gp/month-of-bin 0)))
  (is (= "1978-12" (gp/month-of-bin 469)) "a bin is dated by its middle day")
  (is (= "1979-01" (gp/month-of-bin 470))))

(def bins
  ;; b a1 s1 a2 s2 adm c n
  ["469\tAFG\t\tIRN\t\t\t5\t2.0"
   "469\tAFG\tGOV\tAFG\t\tAFG.13\t0\t1.0"   ; a2 = a1 counts once
   "469\tAFG\t\t\t\t\t0\t1.5"
   "469\tXX\t\tIRN\t\t\t0\t4.0"            ; not a country: in the total only, but IRN counts
   "470\tIRN\t\tAFG\t\t\t3\t1234567.0"])

(deftest monthly-counts
  (let [rows (gp/monthly bins)]
    (is (= [["AFG" "1978-12" "0" 2.5 8.5]
            ["AFG" "1978-12" "5" 2.0 8.5]
            ["AFG" "1979-01" "3" 1234567.0 1234567.0]
            ["IRN" "1978-12" "0" 4.0 8.5]
            ["IRN" "1978-12" "5" 2.0 8.5]
            ["IRN" "1979-01" "3" 1234567.0 1234567.0]]
           rows))
    (is (= "AFG\t1979-01\t3\t1.23457e+06\t1.23457e+06" (gp/monthly-line (nth rows 2))))
    (is (= "AFG\t1978-12\t0\t2.5\t8.5" (gp/monthly-line (first rows))))))

(deftest a-non-letter-unit-is-dropped
  (is (= ["ABC"] (map first (gp/monthly ["0\tABC\t\t\t\t\t0\t1.0" "0\tA1C\t\t\t\t\t0\t1.0"
                                         "0\tABCD\t\t\t\t\t0\t1.0"])))))

(deftest series-per-thousand
  (let [monthly ["AFG\t1978-12\t0\t2.5\t8.5" "AFG\t1978-12\t5\t2\t8.5"
                 "XKX\t1978-12\t0\t1\t8.5"   ; not in the country list
                 "IRN\t1979-02\t3\t1\t3"]
        rows (gp/series #{"AFG" "IRN"} monthly)]
    (is (= 12 (count rows)) "every channel of a covered month, zero when absent")
    (is (= ["AFG" "politics/coercion" "m" "1978-12-31" "1979-01-04" 0.0] (first rows)))
    (is (= ["AFG" "politics/protest" "m" "1978-12-31" "1979-01-04" 0.0]
           (first (filter #(= "politics/protest" (second %)) rows))))
    (is (= (/ (* 1000.0 2.5) 8.5)
           (last (first (filter #(= "politics/verbal_coop" (second %)) rows)))))
    (is (= "AFG\tpolitics/verbal_coop\tm\t1978-12-31\t1979-01-04\t294.1176471"
           (gp/series-line (first (filter #(= "politics/verbal_coop" (second %)) rows)))))
    (is (= "IRN\tpolitics/protest\tm\t1979-02-28\t1979-03-01\t333.3333333"
           (gp/series-line (first (filter #(and (= "IRN" (first %)) (= "politics/protest" (second %))) rows)))))
    (is (= rows (sort rows)))
    (is (= ["politics/coercion\tpolitics\tlog1p\tm\tGDELT via bnm bins\tcoercion events per 1000 reported"
            "politics/material_coop\tpolitics\tlog1p\tm\tGDELT via bnm bins\tmaterial coop events per 1000 reported"
            "politics/protest\tpolitics\tlog1p\tm\tGDELT via bnm bins\tprotest events per 1000 reported"
            "politics/verbal_conflict\tpolitics\tlog1p\tm\tGDELT via bnm bins\tverbal conflict events per 1000 reported"
            "politics/verbal_coop\tpolitics\tlog1p\tm\tGDELT via bnm bins\tverbal coop events per 1000 reported"
            "politics/violence\tpolitics\tlog1p\tm\tGDELT via bnm bins\tviolence events per 1000 reported"]
           (map gp/variable-line (gp/variables rows))))
    (is (empty? (gp/variables [])) "a variable with no rows is not listed")))

;; --- surges ----------------------------------------------------------------------

(defn- months
  "Series rows for `unit` and `name` from year-month [y m], one per value; nil is a gap."
  [unit name [y m] vs]
  (keep-indexed (fn [i v]
                  (when v
                    (let [k (+ (* y 12) (dec m) i)
                          pend (gp/month-end (quot k 12) (inc (mod k 12)))]
                      [unit name "m" pend pend v])))
                vs))

(defn- events [rows] (:events (gp/surges rows)))

(deftest a-surge-triples-the-mean-of-the-months-before
  (let [rows (months "AAA" "politics/protest" [2000 1] (concat (repeat 30 0.5) [2.0]))]
    (is (= [["protest_surge" "AAA" "2002-07-01" "politics/protest at 2" "2002-07-01" "2002-08-01"]]
           (events rows)))
    (is (= "protest_surge\tAAA\t2002-07-01\tpolitics/protest at 2\t2002-07-01\t2002-08-01"
           (gp/event-line (first (events rows)))))))

(deftest at-least-one-per-thousand
  (is (empty? (events (months "AAA" "politics/protest" [2000 1] (concat (repeat 30 0.2) [0.99])))))
  (is (= 1 (count (events (months "AAA" "politics/protest" [2000 1] (concat (repeat 30 0.2) [1.0])))))))

(deftest three-times-the-mean
  (is (empty? (events (months "AAA" "politics/violence" [2000 1] (concat (repeat 30 0.5) [1.49])))))
  (is (= [["violence_surge" "AAA" "2002-07-01" "politics/violence at 1.5" "2002-07-01" "2002-08-01"]]
         (events (months "AAA" "politics/violence" [2000 1] (concat (repeat 30 0.5) [1.5]))))))

(deftest twenty-four-months-before
  (is (empty? (events (months "AAA" "politics/protest" [2000 1] (concat (repeat 23 0.1) [2.0])))))
  (is (= 1 (count (events (months "AAA" "politics/protest" [2000 1] (concat (repeat 24 0.1) [2.0])))))))

(deftest the-window-is-months-not-observations
  (testing "a two-year gap leaves too few months in the 36 before"
    ;; 2000-01..2001-12, a gap, then 2004-01..2004-05 and a spike in 2004-06:
    ;; 29 observations, but only 7 + 5 within 36 months
    (is (empty? (events (months "AAA" "politics/protest" [2000 1]
                                (concat (repeat 24 0.1) (repeat 24 nil) (repeat 5 0.1) [2.0]))))))
  (testing "a value 36 months before is inside the window, 37 is not"
    ;; 2000-01 is 0.1 (counts), 2000-02..2001-12 are 23 values, then a gap
    ;; to the spike in 2003-01: 36 months after 2000-01
    (let [vs (concat (repeat 24 0.1) (repeat 12 nil) [2.0])]
      (is (= ["2003-01-01"] (map #(nth % 2) (events (months "AAA" "politics/protest" [2000 1] vs)))))
      (is (empty? (events (months "AAA" "politics/protest" [2000 1] (concat [0.1] [nil] (rest vs)))))
          "with the second month missing only 23 are within 36"))
    (is (empty? (events (months "AAA" "politics/protest" [2000 1] (concat (repeat 24 0.1) (repeat 13 nil) [2.0]))))
        "37 months back is out")))

(deftest twelve-months-cool-off
  (let [base (concat (repeat 30 0.1) [2.0])
        ;; 2002-07 surges; 11 months later is held, 12 months later is a new event
        at (fn [k] (map #(nth % 2) (events (months "AAA" "politics/protest" [2000 1]
                                                    (concat base (repeat (dec k) 0.1) [3.0])))))]
    (is (= ["2002-07-01"] (at 11)))
    (is (= ["2002-07-01" "2003-07-01"] (at 12))))
  (testing "a held spike still counts in later windows"
    (let [vs (concat (repeat 30 0.1) [2.0 2.0] (repeat 11 0.1))
          rows (months "AAA" "politics/protest" [2000 1] vs)]
      (is (= 1 (count (events rows)))))))

(deftest units-and-kinds-are-separate-and-sorted
  (let [rows (concat (months "BBB" "politics/protest" [2000 1] (concat (repeat 30 0.5) [2.0]))
                     (months "AAA" "politics/violence" [2000 1] (concat (repeat 30 0.5) [2.0]))
                     (months "AAA" "politics/protest" [2000 1] (concat (repeat 31 0.5) [2.0 0.4]))
                     (months "AAA" "politics/coercion" [2000 1] (concat (repeat 30 0.5) [9.0])))
        {:keys [events coverage]} (gp/surges rows)]
    (is (= [["protest_surge" "AAA" "2002-08-01"] ["protest_surge" "BBB" "2002-07-01"]
            ["violence_surge" "AAA" "2002-07-01"]]
           (map #(subvec % 0 3) events)))
    (is (= {"protest_surge" "2002-09" "violence_surge" "2002-07"} coverage))
    (is (= ["protest_surge\t2002-09" "violence_surge\t2002-07"] (gp/coverage-lines coverage)))))

(deftest description-uses-three-significant-digits
  (is (= "politics/protest at 12.3"
         (nth (first (events (months "AAA" "politics/protest" [2000 1] (concat (repeat 30 0.5) [12.345])))) 3))))

(deftest only-bins-ended-by-the-last-complete-day-count
  ;; bin 2973 is 24-30 December 2026, bin 2974 is 31 December to 6 January:
  ;; held through 31 December, 2974 is one day of seven and would make a
  ;; January month of its own
  (let [lines ["2973\tAFG\t\tPAK\t\t\t4\t2.0" "2974\tAFG\t\tPAK\t\t\t4\t1.0"]]
    (is (= ["2973\tAFG\t\tPAK\t\t\t4\t2.0"] (gp/complete-bins "20261231" lines)))
    (is (= lines (gp/complete-bins "20270106" lines)))
    (is (= ["2026-12"] (distinct (map second (gp/monthly (gp/complete-bins "20261231" lines))))))))

(deftest a-month-is-available-the-day-after-its-last-bin-ends
  (is (= "2026-12-03" (gp/available "2026-11")) "its last bin, 26 Nov to 2 Dec, ends in December")
  (is (= "2026-10-29" (gp/available "2026-10")) "its last bin, 22 to 28 Oct, ends within October")
  (is (= "1979-03-01" (gp/available "1979-02")) "a last bin ending on the month's last day")
  (doseq [y [1979 2000 2013 2024 2026] m (range 1 13)
          :let [mo (format "%04d-%02d" y m)
                ends (for [b (range 0 3500) :when (= mo (gp/month-of-bin b))] (+ (* 7 b) 6))
                [yy mm dd] (t/civil-from-days (inc (apply max ends)))]]
    (is (= (format "%04d-%02d-%02d" yy mm dd) (gp/available mo)) mo)))
