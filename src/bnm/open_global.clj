(ns bnm.open-global
  "The open baseline's global-monthly.tsv (OPEN-BASELINE, refit plumbing):
  of scripts/global-monthly.py's five drivers only the dollar is open.

    world global/usd_eer  log BIS nominal effective rate of the US dollar,
                          narrow basket, 1964- (WS_EER), known a month later

  Left out: oil (FRED WTISPLC, third party; EIA's own series is an agency
  fetch not yet made), food (the Pink Sheet, pending), the Baa spread and
  the VIX (FRED third party).

    jolt -A:tools -M -m bnm.open-global [out.tsv]"
  (:require [bnm.open-econ :as oe]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn- code [s] (first (str/split (or s "") #":")))
(defn- col [r prefix] (some (fn [[k v]] (when (str/starts-with? k prefix) v)) r))

(defn us-eer
  "{[year month] value}: the US dollar's nominal narrow effective rate from
  WS_EER flat-csv rows."
  [rows]
  (into {} (for [r rows
                 :when (and (= "M" (code (col r "FREQ:"))) (= "N" (code (col r "EER_TYPE:")))
                            (= "N" (code (col r "EER_BASKET:"))) (= "US" (code (col r "REF_AREA:"))))
                 :let [p (col r "TIME_PERIOD:") v (parse-double (or (col r "OBS_VALUE:") ""))]
                 :when v]
             [[(parse-long (subs p 0 4)) (parse-long (subs p 5 7))] v])))

(defn- month-end [y m]
  (let [ym (java.time.YearMonth/of (int y) (int m))] (str ym "-" (format "%02d" (.lengthOfMonth ym)))))

(defn num-str
  "x as Python's repr writes a float, so a port's files match the Python
  builders' byte for byte: plain decimals for exponents -5 < e < 16, else
  scientific."
  [x]
  (let [s (str (double x))]
    (if-let [[_ m e] (re-matches #"(-?[0-9.]+)E(-?\d+)" s)]
      (let [e (parse-long e)]
        (if (< -5 e 16)
          (let [p (.toPlainString (.stripTrailingZeros (java.math.BigDecimal. s)))] (if (str/includes? p ".") p (str p ".0")))
          (str (str/replace m #"\.0$" "") "e" (if (neg? e) "-" "+") (format "%02d" (Math/abs e)))))
      s)))

(defn line
  "A series.tsv row of `var` for month y-m, known at the next month's end."
  [var y m value]
  (let [[ay am] (if (= m 12) [(inc y) 1] [y (inc m)])]
    ["world" var "m" (month-end y m) (month-end ay am) (num-str value)]))

(defn rows []
  (for [[[y m] v] (sort (us-eer (oe/read-zip-csv "data/raw/slow/bis/WS_EER.zip")))]
    (line "global/usd_eer" y m (Math/log v))))

(defn -main [& [out]]
  (let [out (or out "data/derived/open/global-monthly.tsv") rs (rows)]
    (io/make-parents out)
    (spit out (apply str (map #(str (str/join "\t" %) "\n") rs)))
    (println (count rs) "rows of global/usd_eer")))
