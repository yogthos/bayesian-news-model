(ns bnm.gdelt-politics-tool
  "Writes the slow layer's GDELT politics files (bnm.gdelt-politics) into an
  output directory; nothing is written under data/ unless it is named.

    jolt -A:tools -M -m bnm.gdelt-politics-tool monthly <bins.tsv> <out-dir> [through]
      -> <out-dir>/gdelt.tsv              unit month channel count total,
         from the bins ending by THROUGH (yyyymmdd), the last complete day, if given
    jolt -A:tools -M -m bnm.gdelt-politics-tool slow <gdelt.tsv> <countryInfo.txt> <out-dir>
      -> <out-dir>/series.tsv, variables.tsv, events.tsv, coverage.tsv
         (the politics/* rows, their variables, the protest and violence
         surges and those two kinds' coverage)"
  (:require [bnm.gdelt-politics :as gp]
            [clojure.java.io :as io]))

(defn- write-lines! [path lines]
  (io/make-parents path)
  (with-open [w (io/writer path)]
    (doseq [^String l lines]
      (.write w l)
      (.write w "\n"))))

(defn- read-lines [path]
  (with-open [r (io/reader path)] (vec (line-seq r))))

(defn monthly! [bins-path out-dir & [through]]
  (let [rows (with-open [r (io/reader bins-path)]
               (gp/monthly (cond->> (line-seq r) through (gp/complete-bins through))))
        out (str (io/file out-dir "gdelt.tsv"))]
    (write-lines! out (map gp/monthly-line rows))
    (binding [*out* *err*] (println (count rows) "rows ->" out))))

(defn slow! [monthly-path country-info-path out-dir]
  (let [rows (gp/series (gp/iso3-codes (read-lines country-info-path)) (read-lines monthly-path))
        {:keys [events coverage]} (gp/surges rows)
        f #(str (io/file out-dir %))]
    (write-lines! (f "series.tsv") (map gp/series-line rows))
    (write-lines! (f "variables.tsv") (map gp/variable-line (gp/variables rows)))
    (write-lines! (f "events.tsv") (map gp/event-line events))
    (write-lines! (f "coverage.tsv") (gp/coverage-lines coverage))
    (binding [*out* *err*] (println (count rows) "values," (count events) "events ->" out-dir))))

(defn -main [cmd & args]
  (case cmd
    "monthly" (apply monthly! args)
    "slow" (apply slow! args)
    (do (binding [*out* *err*] (println "usage: monthly <bins.tsv> <out-dir> | slow <gdelt.tsv> <countryInfo.txt> <out-dir>"))
        (System/exit 2))))
