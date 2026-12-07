;; Open candidates for WDI's IMF-sourced CPI inflation (FP.CPI.TOTL.ZG) and
;; exchange rates (PA.NUS.FCRF): coverage, value agreement and onset-label
;; agreement against the WDI values the closures read (data/slow/series.tsv).
;; docs/OPEN-BASELINE.md, CPI and FX candidates.
;;
;;   jolt -A:tools -M docs/open/cpi_fx_check.clj
(ns cpi-fx-check
  (:require [bnm.economic-events :as ee]
            [bnm.lattice-banking :as lb]
            [bnm.open-events :as oe]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.set]
            [clojure.string :as str]))

(def countries (:countries (edn/read-string (slurp "resources/bnm/countries.edn"))))
(def iso2->3 (into {} (map (juxt :iso2 :iso3) countries)))
(def state? (set (map :iso3 countries)))

(def m49->3
  (let [[h & rs] (oe/csv-rows (slurp "data/ref/m49.csv"))
        i (.indexOf h "country-code") j (.indexOf h "alpha-3")]
    (into {} (for [r rs] [(parse-long (nth r i)) (nth r j)]))))

(defn- zip-rows [path]
  (with-open [z (java.util.zip.ZipInputStream. (io/input-stream path))]
    (.getNextEntry z)
    (let [[h & rs] (oe/csv-rows (slurp (io/reader z :encoding "ISO-8859-1")))]
      (mapv #(zipmap h %) rs))))

(defn- zip-member-rows [path member]
  (with-open [z (java.util.zip.ZipInputStream. (io/input-stream path))]
    (loop [e (.getNextEntry z)]
      (cond (nil? e) nil
            (= member (.getName e))
            (let [[h & rs] (oe/csv-rows (slurp (io/reader z :encoding "ISO-8859-1")))] (mapv #(zipmap h %) rs))
            :else (recur (.getNextEntry z))))))

(defn- code [s] (first (str/split (or s "") #":")))

(defn- wdi [var]
  "{iso {year value}} of `var` in data/slow/series.tsv."
  (with-open [r (io/reader "data/slow/series.tsv")]
    (reduce (fn [acc l]
              (let [[u v f d _ x] (str/split l #"\t")]
                (if (and (= v var) (= f "a") (state? u) (seq x))
                  (assoc-in acc [u (parse-long (subs d 0 4))] (parse-double x))
                  acc)))
            {} (line-seq r))))

(defn- annual-mean-yoy
  "{iso {year %}} from {iso {[year month] index}}: the change in the annual
  mean, years with all twelve months only."
  [m]
  (into {} (for [[iso ym] m
                 :let [by-y (group-by (comp first key) ym)
                       mean (into {} (for [[y kvs] by-y :when (= 12 (count kvs))]
                                       [y (/ (reduce + (map val kvs)) 12.0)]))
                       yoy (into {} (for [[y a] mean :let [b (mean (dec y))] :when (and b (pos? b))]
                                      [y (* 100.0 (- (/ a b) 1.0))]))]
                 :when (seq yoy)]
             [iso yoy])))

(def months (zipmap ["January" "February" "March" "April" "May" "June" "July" "August" "September"
                     "October" "November" "December"] (range 1 13)))

(defn faostat-cpi []
  (annual-mean-yoy
   (reduce (fn [acc r]
             (let [iso (m49->3 (parse-long (str/replace (get r "Area Code (M49)") "'" "")))
                   m (months (get r "Months")) x (some-> (get r "Value") not-empty parse-double)]
               (if (and (= "23012" (get r "Item Code")) iso (state? iso) m x)
                 (assoc-in acc [iso [(parse-long (get r "Year")) m]] x)
                 acc)))
           {} (zip-member-rows "data/raw/slow/faostat/cpi.zip" "ConsumerPriceIndices_E_All_Data_(Normalized).csv"))))

(defn bis-cpi
  "{iso {year %}}: BIS long CPI, annual year-on-year where published, else the
  change in the annual mean of the monthly index."
  []
  (let [rows (zip-rows "data/raw/slow/bis/WS_LONG_CPI.zip")
        iso #(iso2->3 (code (get % "REF_AREA:Reference area")))
        annual (reduce (fn [acc r]
                         (if (and (= "A" (code (get r "FREQ:Frequency"))) (= "771" (code (get r "UNIT_MEASURE:Unit of measure")))
                                  (iso r) (seq (get r "OBS_VALUE:Observation Value")))
                           (assoc-in acc [(iso r) (parse-long (get r "TIME_PERIOD:Time period or range"))]
                                     (parse-double (get r "OBS_VALUE:Observation Value")))
                           acc))
                       {} rows)
        monthly (annual-mean-yoy
                 (reduce (fn [acc r]
                           (let [t (get r "TIME_PERIOD:Time period or range")]
                             (if (and (= "M" (code (get r "FREQ:Frequency"))) (= "628" (code (get r "UNIT_MEASURE:Unit of measure")))
                                      (iso r) (seq (get r "OBS_VALUE:Observation Value")))
                               (assoc-in acc [(iso r) [(parse-long (subs t 0 4)) (parse-long (subs t 5 7))]]
                                         (parse-double (get r "OBS_VALUE:Observation Value")))
                               acc)))
                         {} rows))]
    (merge-with (fn [m a] (merge m a)) monthly annual)))

(defn bis-fx
  "{iso {year LCU per USD}}: BIS annual averages; where an area has several
  currencies, the one with the most years."
  []
  (let [rows (filter #(and (= "A" (code (get % "FREQ:Frequency"))) (= "A" (code (get % "COLLECTION:Collection")))
                           (seq (get % "OBS_VALUE:Observation Value")))
                     (zip-rows "data/raw/slow/bis/WS_XRU.zip"))
        by (group-by (juxt #(iso2->3 (code (get % "REF_AREA:Reference area"))) #(code (get % "CURRENCY:Currency"))) rows)]
    (into {} (for [[iso series] (group-by (comp first key) by) :when (and iso (state? iso))
                   :let [[_ rs] (apply max-key (comp count val) series)]]
               [iso (into {} (for [r rs] [(parse-long (get r "TIME_PERIOD:Time period or range"))
                                          (parse-double (get r "OBS_VALUE:Observation Value"))]))]))))

(defn- pairs [a b] (for [[iso ys] a y (keys ys) :let [x (get-in b [iso y])] :when x] [iso y (ys y) x]))
(defn- n [m] (reduce + (map count (vals m))))
(defn- pct [a b] (if (zero? b) "-" (format "%.1f%%" (* 100.0 (/ a (double b))))))

(defn- dep [fx]
  (into {} (for [[iso ys] fx]
             [iso (into {} (for [[y a] ys :let [b (ys (dec y))] :when (and b (pos? b))] [y (* 100.0 (- (/ a b) 1.0))]))])))

(defn- onsets [f series years]
  (set (for [[iso ys] series y (f ys) :when (contains? (get years iso #{}) y)] [iso y])))

(defn report-cpi [label ref cand]
  (let [ps (pairs ref cand)
        close (count (filter (fn [[_ _ a b]] (<= (Math/abs (- a b)) (max 1.0 (* 0.05 (Math/abs a))))) ps))
        both (reduce (fn [m [iso y]] (update m iso (fnil conj #{}) y)) {} ps)
        r (onsets ee/inflation-crises ref both) c (onsets ee/inflation-crises cand both)]
    (println (format "| %s | %d | %d (%s) | %d | %s | %d | %d | %d |" label (n cand) (count ps) (pct (count ps) (n ref))
                     (- (n cand) (count ps)) (pct close (count ps))
                     (count (clojure.set/intersection r c)) (count (clojure.set/difference r c)) (count (clojure.set/difference c r))))
    {:ref r :cand c}))

(defn report-fx [label ref cand]
  (let [dr (dep ref) dc (dep cand) ps (pairs dr dc)
        close (count (filter (fn [[_ _ a b]] (<= (Math/abs (- a b)) (max 2.0 (* 0.05 (Math/abs a))))) ps))
        both (reduce (fn [m [iso y]] (update m iso (fnil conj #{}) y)) {} ps)
        r (onsets lb/currency-crises ref both) c (onsets lb/currency-crises cand both)]
    (println (format "| %s | %d | %d (%s) | %d | %s | %d | %d | %d |" label (n dc) (count ps) (pct (count ps) (n dr))
                     (- (n dc) (count ps)) (pct close (count ps))
                     (count (clojure.set/intersection r c)) (count (clojure.set/difference r c)) (count (clojure.set/difference c r))))
    {:ref r :cand c}))

(defn -main []
  (let [wi (wdi "economy/inflation") wf (wdi "finance/fx_per_usd")
        fao (faostat-cpi) bc (bis-cpi) bf (bis-fx)
        combo (merge-with merge fao bc)]
    (println "WDI inflation:" (n wi) "country-years," (count wi) "countries;"
             "WDI FX:" (n wf) "country-years," (count wf) "countries")
    (println)
    (println "| candidate | country-years | overlap with WDI (share of WDI) | not in WDI | agree | onsets both | WDI only | candidate only |")
    (println "|---|---|---|---|---|---|---|---|")
    (report-cpi "FAOSTAT general CPI (annual mean)" wi fao)
    (report-cpi "BIS long CPI" wi bc)
    (report-cpi "BIS, FAOSTAT where BIS lacks" wi combo)
    (report-fx "BIS WS_XRU (annual average), depreciation" wf bf)
    (println)
    (println "Years covered: WDI inflation" (apply min (mapcat keys (vals wi))) "-" (apply max (mapcat keys (vals wi)))
             "; FAOSTAT" (apply min (mapcat keys (vals fao))) "-" (apply max (mapcat keys (vals fao)))
             "; BIS CPI" (apply min (mapcat keys (vals bc))) "-" (apply max (mapcat keys (vals bc)))
             "; BIS FX" (apply min (mapcat keys (vals bf))) "-" (apply max (mapcat keys (vals bf))))
    (println "WDI inflation countries with no FAOSTAT or BIS CPI:" (sort (remove (set (keys combo)) (keys wi))))
    (println "WDI FX countries with no BIS FX:" (sort (remove (set (keys bf)) (keys wf))))))

(when-not (System/getenv "NO_MAIN") (-main))

(let [wi (wdi "economy/inflation") wf (wdi "finance/fx_per_usd")
      all-i (set (for [[iso ys] wi y (ee/inflation-crises ys)] [iso y]))
      all-f (set (for [[iso ys] wf y (lb/currency-crises ys)] [iso y]))
      combo (merge-with merge (faostat-cpi) (bis-cpi)) bf (bis-fx)
      uncovered-i (remove (fn [[iso y]] (get-in combo [iso y])) all-i)
      uncovered-f (remove (fn [[iso y]] (get-in bf [iso y])) all-f)]
  (println "WDI inflation onsets:" (count all-i) "; in years no open CPI covers:" (count uncovered-i)
           "; by decade:" (sort (frequencies (map #(* 10 (quot (second %) 10)) uncovered-i))))
  (println "WDI currency onsets:" (count all-f) "; in years BIS FX lacks:" (count uncovered-f) (sort uncovered-f)))
