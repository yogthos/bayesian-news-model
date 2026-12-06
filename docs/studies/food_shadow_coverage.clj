;; Food waves shadow (bnm-z62): coverage, availability and lag checks, as
;; registered (docs/CALIBRATION.md, 5 December 2026). Counts and dates only:
;; no score, no fit printed, nothing compared with an outcome.
;; jolt -A:tools -M docs/studies/food_shadow_coverage.clj [base-run] [end]
(require '[bnm.food-shadow :as fs] '[bnm.growth-shadow-issue :as gi] '[bnm.ledger :as lg]
         '[bnm.named :as nm] '[bnm.slow-train :as st] '[bnm.stocks :as sk] '[bnm.world-run :as wr]
         '[clojure.string :as str])

(let [[run end] *command-line-args*
      run (or run "t192-rerank") end (parse-long (or end "24311"))
      opts (wr/options (lg/command run end))
      cat ((wr/run-catalogues opts) "food_price_shock")
      db (merge (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (wr/series-opts opts))
                (nm/load-food2))
      o (assoc (fs/options cat db) :from fs/first-origin)
      rd (:readers o)
      decs (range fs/train-from (inc end) 12)
      ym (fn [t] (format "%d-%02d" (quot t 12) (inc (mod t 12))))]
  (println (format "food waves shadow: coverage at December origins %s to %s (catalogue and series at %s)" (ym fs/train-from) (ym end) (ym end)))
  ;; gauges: which Decembers read each, and the first
  (doseq [[j nmk] [[0 "oil12"] [1 "fert12"]]
          :let [obs (filter #(some? (nth ((:gauges rd) %) j)) decs)]]
    (println (format "   %-6s observed at %d of %d Decembers; first %s; standardized value present at %d"
                     nmk (count obs) (count decs) (if (seq obs) (ym (first obs)) "never")
                     (count (filter #(some? (nth (fs/gauge-z (:gauges rd) fs/train-from %) j)) decs)))))
  ;; publication lags at the last origin: the newest period readable then
  (doseq [[nmk k] [["Brent" ["world" "energy/oil_brent"]] ["fertiliser" ["world" "pinksheet/fertiliser"]]]
          :let [s (db k) ps (:period s) as (:available s)
                i (last (filter #(<= (aget ^longs as %) end) (range (count ps))))]]
    (println (format "   %-10s newest period readable at %s: %s (lag %d months)"
                     nmk (ym end) (if i (ym (aget ^longs ps i)) "none") (if i (- end (aget ^longs ps i)) -1))))
  ;; exposure shares across food's catalogue countries
  (let [units (:units o)]
    (println (format "   food catalogue countries: %d" (count units)))
    (doseq [t (filter #(>= % (+ (* 12 2000) 11)) decs)
            :when (or (zero? (mod (quot t 12) 5)) (= t end))]
      (println (format "   %s  food imports share %3d of %d   fuel imports share %3d of %d"
                       (ym t) (count (filter #((:imports rd) % t) units)) (count units)
                       (count (filter #((:fuel rd) % t) units)) (count units)))))
  ;; learning rows F1 would use at the first shadow origin, as of the last origin's data
  (let [fc (gi/read-forecasts (str "data/runs/" run "/food_price_shock/forecasts.tsv"))
        rows (fs/level-rows fc o (min end fs/first-origin))
        by (frequencies (map :origin rows))]
    (println (format "   F1 learning rows known by %s: %d rows over %d origins (%s to %s)"
                     (ym (min end fs/first-origin)) (count rows) (count by)
                     (if (seq by) (ym (apply min (keys by))) "none") (if (seq by) (ym (apply max (keys by))) "none")))
    (println (str "   rows per origin: " (str/join " " (for [[t n] (sort by)] (str (quot t 12) ":" n)))))
    (println "   counts only; no fit or score printed")))
