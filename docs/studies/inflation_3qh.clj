;; bnm-3qh reassessed (docs/CALIBRATION.md, registered 4 December 2026):
;; inflation's year country rows at December origins 2003-2022 as `run`
;; scores them, with `run`'s and `bench`'s p on the same rows; per origin
;; year, the pooled top decile of p, and the exposure group's weight.
;; jolt -A:tools -M docs/studies/inflation_3qh.clj <run> <bench>
(require '[bnm.usability :as us] '[bnm.world-run :as wr] '[bnm.ledger :as lg]
         '[clojure.java.io :as io] '[clojure.string :as str])

(defn- issued [dir]
  (with-open [r (io/reader (str dir "/forecasts.tsv"))]
    (into {} (for [line (line-seq r)
                   :let [[s place o p] (str/split line #"\t")]
                   :when (and (= s "year") (= 3 (count place)))]
               [[place (parse-long o)] (parse-double p)]))))

(defn- exposure [dir]
  (with-open [r (io/reader (str dir "/weights.tsv"))]
    (into {} (for [line (line-seq r)
                   :let [[s l y g w] (str/split line #"\t")]
                   :when (and (= s "year") (= l "country") (= g "exposure"))]
               [(parse-long y) (parse-double w)]))))

(let [[run bench] *command-line-args*
      k "inflation_crisis"
      cat ((wr/run-catalogues (wr/options (lg/command "x" 24311))) k)
      rows (us/year-rows (str "data/runs/" run "/" k) cat 2003 2022)
      b (issued (str "data/runs/" bench "/" k))
      rows (mapv #(assoc % :q (b [(:place %) (:t %)])) rows)
      ea (exposure (str "data/runs/" run "/" k)) eb (exposure (str "data/runs/" bench "/" k))
      mean (fn [xs] (/ (reduce + xs) (double (count xs))))
      rate (mean (map #(if (:y %) 1.0 0.0) rows))
      wave? (fn [p r] (and (>= p (* 3 r)) (>= (- p r) 0.05)))]
  (println (format "%s inflation crises, year country rows, December origins 2003-2022 (n=%d, rate %.4f); %s's p on the same rows beside" run (count rows) rate bench))
  (println (format "%5s %5s %4s %7s %8s %8s %10s %10s" "year" "rows" "pos" "rate" "p run" "p bench" "expo run" "expo bench"))
  (doseq [[y rs] (sort (group-by #(quot (:t %) 12) rows))
          :let [r (mean (map #(if (:y %) 1.0 0.0) rs)) pa (mean (map :p rs)) pb (mean (map :q rs))]]
    (println (format "%5d %5d %4d %7.4f %8.4f%s %8.4f%s %10.4f %10.4f" y (count rs) (count (filter :y rs)) r
                     pa (if (wave? pa r) "*" " ") pb (if (wave? pb r) "*" " ") (or (ea y) Double/NaN) (or (eb y) Double/NaN))))
  (println "* a false wave: mean p >= 3x the year's rate and >= 0.05 above it")
  (doseq [[nm f] [[run :p] [bench :q]]
          :let [n (quot (count rows) 10)
                top (take n (sort-by (comp - f) rows))
                hit (mean (map #(if (:y %) 1.0 0.0) top))]]
    (println (format "%s top decile (%d rows): hit rate %.4f, lift %.2f, onsets %d; by year %s" nm n hit (/ hit rate) (count (filter :y top))
                     (str/join " " (for [[y c] (sort (frequencies (map #(quot (:t %) 12) top)))] (str y ":" c)))))))
