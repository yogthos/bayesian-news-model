(ns bnm.open-econ
  "The open baseline's currency and inflation crisis labels, from the BIS
  (docs/OPEN-BASELINE.md, CPI and FX candidates; FX reconciliation):

  - currency_crisis by Laeven & Valencia's rule (bnm.lattice-banking/
    currency-crises) on BIS WS_XRU annual averages against the dollar, the
    longest series per area, after the recorded mappings (`clean-fx`);
  - inflation_crisis, 40% or more and the first year of a run
    (bnm.economic-events/inflation-crises), on BIS long CPI: annual
    year-on-year where published, else the change in the annual mean of
    the monthly index.

  Rows are bnm.economic-events' econ-events, econ-coverage and econ-gaps
  forms, so read-catalogues reads them. A year the rule cannot read inside
  a span is a gap, never calm. FAOSTAT CPI is not used: its upstream is
  unresolved (pending)."
  (:require [bnm.economic-events :as ee]
            [bnm.lattice-banking :as lb]
            [bnm.open-events :as oev]
            [clojure.edn :as edn]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn csv-maps
  "Rows of CSV text as maps by header."
  [s]
  (let [[h & rs] (oev/csv-rows s)] (mapv #(zipmap h %) rs)))

(defn read-zip-csv
  "csv-maps of the first entry of the zip at `path`."
  [path]
  (with-open [z (java.util.zip.ZipInputStream. (io/input-stream path))]
    (.getNextEntry z)
    (csv-maps (slurp (io/reader z :encoding "ISO-8859-1")))))

(def ^:private iso2->3
  (delay (into {} (map (juxt :iso2 :iso3) (:countries (edn/read-string (slurp (io/resource "bnm/countries.edn"))))))))

(defn- code [s] (first (str/split (or s "") #":")))

(defn- col [r prefix] (some (fn [[k v]] (when (str/starts-with? k prefix) v)) r))

(defn bis-fx
  "{iso3 {year local currency per dollar}} from WS_XRU rows: annual
  averages; where an area has several currencies, the one with most years."
  [rows]
  (let [rows (filter #(and (= "A" (code (col % "FREQ:"))) (= "A" (code (col % "COLLECTION:")))
                           (seq (col % "OBS_VALUE:")) (@iso2->3 (code (col % "REF_AREA:"))))
                     rows)
        by (group-by (juxt #(@iso2->3 (code (col % "REF_AREA:"))) #(code (col % "CURRENCY:"))) rows)]
    (into {} (for [[iso series] (group-by (comp first key) by)
                   :let [[_ rs] (apply max-key (comp count val) series)]]
               [iso (into {} (for [r rs] [(parse-long (col r "TIME_PERIOD:")) (parse-double (col r "OBS_VALUE:"))]))]))))

(def fx-floor
  "A BIS rate below this is unknown: six published decimals move it by more
  than half a percent per unit of rounding (Brazil 1963-64 gave 100%
  depreciations)."
  1.0E-4)

(def fx-unknown
  "Areas and first years from which the BIS rate is unknown: Syria holds the
  1988 peg (11.225) through 2016 while the official rate reached 460."
  {"SYR" 2011})

(defn clean-fx
  "`fx` without the rates the recorded mappings make unknown."
  [fx]
  (into {} (for [[iso ys] fx]
             [iso (into {} (remove (fn [[y x]] (or (< x fx-floor) (when-let [y0 (fx-unknown iso)] (>= y y0)))) ys))])))

(def flagged
  "Years whose currency labels are flagged in the refit manifest: the two
  Guinea-Bissau peso series disagree outright (OPEN-BASELINE)."
  {"GNB" [1984 1995]})

(defn flagged? [iso y] (boolean (when-let [[a b] (flagged iso)] (<= a y b))))

(defn currency-onsets [ys] (lb/currency-crises ys))

(defn bis-cpi
  "{iso3 {year percent}} from WS_LONG_CPI rows."
  [rows]
  (let [iso #(@iso2->3 (code (col % "REF_AREA:")))
        ok (filter #(and (iso %) (seq (col % "OBS_VALUE:"))) rows)
        annual (reduce (fn [acc r]
                         (if (and (= "A" (code (col r "FREQ:"))) (= "771" (code (col r "UNIT_MEASURE:"))))
                           (assoc-in acc [(iso r) (parse-long (col r "TIME_PERIOD:"))] (parse-double (col r "OBS_VALUE:")))
                           acc))
                       {} ok)
        monthly (reduce (fn [acc r]
                          (let [t (col r "TIME_PERIOD:")]
                            (if (and (= "M" (code (col r "FREQ:"))) (= "628" (code (col r "UNIT_MEASURE:"))))
                              (update-in acc [(iso r) (parse-long (subs t 0 4))] (fnil conj []) (parse-double (col r "OBS_VALUE:")))
                              acc)))
                        {} ok)
        from-index (into {} (for [[iso ys] monthly
                                  :let [mean (into {} (for [[y xs] ys :when (= 12 (count xs))] [y (/ (reduce + xs) 12.0)]))]]
                              [iso (into {} (for [[y a] mean :let [b (mean (dec y))] :when (and b (pos? b))]
                                              [y (* 100.0 (- (/ a b) 1.0))]))]))]
    (merge-with merge from-index annual)))

(defn growth-unknown
  "The years from `from` to the last of `ys` (years with a level) that
  bnm.economic-events/growth-collapses cannot read: the year's level or the
  one before missing, or fewer than fifteen growth years in the twenty
  before."
  [ys from]
  (let [g (set (filter #(contains? ys (dec %)) ys))]
    (set (for [y (range from (inc (apply max ys)))
               :when (or (not (contains? g y)) (< (count (filter g (range (- y 20) y))) 15))]
           y))))

(def ^:private rules
  "kind -> [onsets of {year value}, years after the first before the rule
  reads, unknown years of (year set, coverage start)]."
  {"currency_crisis" [currency-onsets 2 (fn [ys _] (ee/unknown-years ys 2))]
   "inflation_crisis" [ee/inflation-crises 1 (fn [ys _] (ee/unknown-years ys 1))]
   "growth_collapse" [ee/growth-collapses 16 growth-unknown]})

(defn catalogue-rows
  "{:events :coverage :gaps} rows from {kind {iso {year value}}}."
  [series]
  (let [per (for [[k by-iso] (sort series) [iso ys] (sort by-iso) :when (seq ys)
                  :let [[f lead unknown] (rules k) a (+ lead (apply min (keys ys))) b (apply max (keys ys))] :when (<= a b)]
              {:events (for [o (sort (f ys)) :when (<= a o b)] [k iso (* 12 o) 12])
               :coverage [[k iso (* 12 a) (+ 11 (* 12 b))]]
               :gaps (ee/gap-rows k iso (unknown (set (keys ys)) a))})]
    {:events (vec (mapcat :events per)) :coverage (vec (mapcat :coverage per)) :gaps (vec (mapcat :gaps per))}))

(defn growth-levels
  "{iso {year output per head}}: Maddison's levels (political-annual's
  mad_gdppc, CC BY 4.0; only that column is read) with WDI's growth of GDP
  per head chained on, from the open slow layer
  (bnm.economic-events/per-head-levels)."
  [units]
  (let [annual ((requiring-resolve 'bnm.political-gauges/read-annual))
        db ((requiring-resolve 'bnm.named/load-series) "data/derived/open/series.tsv"
            ((requiring-resolve 'bnm.slow-train/read-variables) "data/derived/open/variables.tsv"))]
    (into {} (for [u units :let [l (ee/per-head-levels (get-in annual ["mad_gdppc" u] {}) db u)] :when (seq l)] [u l]))))

(defn build
  "catalogue-rows from the held BIS files and the growth levels, over
  `units` (the open state table's, bnm.open-events/entries). Needs the open
  slow layer built first (bnm.open-slow-tool)."
  ([] (build "data/raw/slow/bis/WS_XRU.zip" "data/raw/slow/bis/WS_LONG_CPI.zip" (set (keys (oev/entries)))))
  ([xru cpi units]
   (catalogue-rows {"currency_crisis" (select-keys (clean-fx (bis-fx (read-zip-csv xru))) units)
                    "inflation_crisis" (select-keys (bis-cpi (read-zip-csv cpi)) units)
                    "growth_collapse" (growth-levels units)})))

;; --- availability (OPEN-BASELINE: source-specific, never the replaced
;; variable's lag) ---------------------------------------------------------

(defn unit-lags
  "{iso months}: each unit's publication lag in a download made in month
  `download`, from its last period `last` ({iso month}): download less last,
  at least 1; a unit more than `cap` months behind has stopped reporting,
  and its earlier values keep the 1 month a December value needs
  (bnm.known/ragged-available's rule)."
  [last download cap]
  (into {} (for [[iso l] last :let [d (- download l)]] [iso (if (> d (inc cap)) 1 (max 1 d))])))

(defn annual-known
  "The month end at which year `y`'s annual value is out, `lag` months after
  its December."
  [y lag]
  (let [k (.plusMonths (java.time.YearMonth/of (int y) 12) (long lag))]
    (str k "-" (format "%02d" (.lengthOfMonth k)))))

(defn- month-index [t] (+ (* 12 (parse-long (subs t 0 4))) (dec (parse-long (subs t 5 7)))))

(defn last-months
  "{iso month index} of each area's last monthly observation in BIS flat-CSV
  `rows` accepted by `pred`, and for areas with no monthly rows, of its last
  annual one's December."
  [rows pred]
  (let [iso #(@iso2->3 (code (col % "REF_AREA:")))
        ok (filter #(and (iso %) (seq (col % "OBS_VALUE:")) (pred %)) rows)
        last-of (fn [f idx] (reduce (fn [acc r] (if (= f (code (col r "FREQ:"))) (update acc (iso r) (fnil max 0) (idx (col r "TIME_PERIOD:"))) acc)) {} ok))]
    (merge (last-of "A" #(+ (* 12 (parse-long %)) 11)) (last-of "M" month-index))))
