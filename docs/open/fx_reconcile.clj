;; The currency-crisis onsets WDI and BIS WS_XRU disagree on, where both
;; cover the years: each with both sources' rates and depreciations for the
;; year and the two before. docs/OPEN-BASELINE.md, FX reconciliation.
;;
;;   jolt -A:tools -M docs/open/fx_reconcile.clj
(ns fx-reconcile
  (:require [bnm.lattice-banking :as lb]
            [clojure.string :as str]))

(load-file "docs/open/cpi_fx_check.clj")
(in-ns 'fx-reconcile)

(defn clean
  "BIS rates after the recorded mappings: a rate below 0.0001 (the BIS publishes six
  decimals, so smaller rates move by more than half a percent per unit of
  rounding) is unknown, and Syria from 2011
  is unknown (the BIS holds the 1988 peg, 11.225, through 2016)."
  [fx]
  (into {} (for [[iso ys] fx]
             [iso (into {} (remove (fn [[y x]] (or (< x 0.0001) (and (= iso "SYR") (>= y 2011)))) ys))])))

(let [wdi (#'cpi-fx-check/wdi "finance/fx_per_usd") bis (clean (cpi-fx-check/bis-fx))
      dep (fn [fx iso y] (let [a (get-in fx [iso y]) b (get-in fx [iso (dec y)])] (when (and a b (pos? b)) (* 100 (- (/ a b) 1)))))
      covered (fn [iso y] (every? #(and (get-in wdi [iso %]) (get-in bis [iso %])) [(- y 2) (dec y) y]))
      on (fn [fx] (set (for [[iso ys] fx y (lb/currency-crises ys) :when (covered iso y)] [iso y])))
      w (on wdi) b (on bis)
      f (fn [x] (if x (format "%.1f" (double x)) "-"))]
  (doseq [[tag s] [["WDI only" (sort (remove b w))] ["BIS only" (sort (remove w b))]]]
    (println "##" tag (count s))
    (println "| iso | year | WDI dep y-1, y | BIS dep y-1, y | WDI rate y-1, y | BIS rate y-1, y | other source's onset within 2y |")
    (println "|---|---|---|---|---|---|---|")
    (doseq [[iso y] s]
      (println (format "| %s | %d | %s, %s | %s, %s | %s, %s | %s, %s | %s |" iso y
                       (f (dep wdi iso (dec y))) (f (dep wdi iso y)) (f (dep bis iso (dec y))) (f (dep bis iso y))
                       (f (get-in wdi [iso (dec y)])) (f (get-in wdi [iso y])) (f (get-in bis [iso (dec y)])) (f (get-in bis [iso y]))
                       (or (first (for [d [-2 -1 1 2] :when (contains? (if (= tag "WDI only") b w) [iso (+ y d)])] (+ y d))) "-"))))))

;; The rule's qualifying years before the five-year window (depreciation of
;; 30% or more and 10 points above the year before's): the window chains, so
;; one shifted onset moves every later one in that country.
(let [wdi (#'cpi-fx-check/wdi "finance/fx_per_usd") bis (clean (cpi-fx-check/bis-fx))
      dep (fn [fx iso y] (let [a (get-in fx [iso y]) b (get-in fx [iso (dec y)])] (when (and a b (pos? b)) (- (/ a b) 1.0))))
      q (fn [fx iso y] (let [d (dep fx iso y) d0 (dep fx iso (dec y))] (boolean (and d d0 (>= d 0.3) (>= (- d d0) 0.1)))))
      years (for [[iso ys] wdi y (keys ys) :when (every? #(and (get-in wdi [iso %]) (get-in bis [iso %])) [(- y 2) (dec y) y])] [iso y])
      dis (filter (fn [[iso y]] (not= (q wdi iso y) (q bis iso y))) years)]
  (println)
  (println "qualifying years compared:" (count years) "; qualify in WDI:" (count (filter #(apply q wdi %) years))
           "; in BIS:" (count (filter #(apply q bis %) years)) "; disagree:" (count dis))
  (println "| iso | year | qualifies in | WDI dep y-1, y | BIS dep y-1, y |")
  (println "|---|---|---|---|---|")
  (doseq [[iso y] (sort dis)]
    (println (format "| %s | %d | %s | %.1f, %.1f | %.1f, %.1f |" iso y (if (q wdi iso y) "WDI" "BIS")
                     (* 100 (dep wdi iso (dec y))) (* 100 (dep wdi iso y)) (* 100 (dep bis iso (dec y))) (* 100 (dep bis iso y))))))
