(ns bnm.open-fast
  "The open baseline's data/fast/series.tsv (OPEN-BASELINE, refit
  plumbing): of scripts/fast-data.py's blocks only the BIS exchange rates
  are open.

    ISO3  fast/fx  log LCU per USD, end of month (BIS WS_XRU), spliced over
                   redenominations; known a month later

  Left out: energy, food and fertiliser (the Pink Sheet, pending), the
  sovereign spreads (OECD via FRED, pending), port calls and chokepoints
  (PortWatch, terms not verified).

    jolt -A:tools -M -m bnm.open-fast [out.tsv]"
  (:require [bnm.open-econ :as oe]
            [bnm.open-global :as og]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def redenomination
  "A currency never gains twentyfold against the dollar in a month: such a
  fall in the log rate is a redenomination."
  (- (Math/log 20.0)))

(defn splice
  "[[y m log-rate]] sorted, continued in the latest units: at a
  redenomination every earlier month shifts by the break, so the month's
  change reads 0 (fast-data.py's splice, step for step)."
  [points]
  (loop [out (vec points) i (dec (count points))]
    (if (< i 1)
      out
      (let [d (- (get-in out [i 2]) (get-in out [(dec i) 2]))]
        (recur (if (< d redenomination)
                 (into (mapv (fn [[y m v]] [y m (+ v d)]) (subvec out 0 i)) (subvec out i))
                 out)
               (dec i))))))

(defn- code [s] (first (str/split (or s "") #":")))
(defn- col [r prefix] (some (fn [[k v]] (when (str/starts-with? k prefix) v)) r))

(defn fx-rows
  "fast/fx series rows from WS_XRU flat-csv rows: monthly, end of period;
  every currency an area has, the US left out."
  [rows iso2->3]
  (let [by (reduce (fn [acc r]
                     (let [a3 (iso2->3 (code (col r "REF_AREA:"))) v (col r "OBS_VALUE:")
                           [_ y m] (re-matches #"(\d{4})-(\d{2})" (or (col r "TIME_PERIOD:") ""))]
                       (if (and (= "M" (code (col r "FREQ:"))) (= "E" (code (col r "COLLECTION:")))
                                a3 (seq v) y (not= "USA" a3) (pos? (parse-double v)))
                         (update acc a3 (fnil conj []) [(parse-long y) (parse-long m) (Math/log (parse-double v))])
                         acc)))
                   {} rows)]
    (for [a3 (sort (keys by)) [y m v] (splice (sort (by a3)))]
      (assoc (og/line "fast/fx" y m v) 0 a3))))

(defn iso2->3
  "{ISO2 ISO3} of data/ref/countryInfo.txt."
  []
  (into {} (for [l (str/split-lines (slurp "data/ref/countryInfo.txt"))
                 :let [p (str/split l #"\t" -1)]
                 :when (and (not (str/starts-with? l "#")) (> (count p) 1) (= 2 (count (p 0))) (= 3 (count (p 1))))]
             [(p 0) (p 1)])))

(defn -main [& [out]]
  (let [out (or out "data/derived/open/fast-series.tsv")
        rs (fx-rows (oe/read-zip-csv "data/raw/fast-fx/WS_XRU_csv_flat.zip") (iso2->3))]
    (io/make-parents out)
    (spit out (apply str (map #(str (str/join "\t" %) "\n") rs)))
    (println (count rs) "rows of fast/fx")))
