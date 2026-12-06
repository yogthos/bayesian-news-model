;; Fiscal reversal shadow (bnm-rjz): coverage, availability and lag checks,
;; as registered (docs/CALIBRATION.md, 5 December 2026). Counts and dates
;; only: no score, no fit printed, nothing compared with an outcome.
;; jolt -A:tools -M docs/studies/fiscal_shadow_coverage.clj [base-run] [end]
(require '[bnm.fiscal-shadow :as fs] '[bnm.fiscal-shadow-issue :as fi] '[bnm.growth-shadow-issue :as gi]
         '[bnm.ledger :as lg] '[bnm.world-run :as wr] '[clojure.string :as str])

(let [[run end] *command-line-args*
      run (or run "t192-rerank") end (parse-long (or end "24311"))
      opts (wr/options (lg/command run end))
      cat ((wr/run-catalogues opts) "fiscal_consolidation")
      db (fi/load-fiscal (wr/series-opts opts))
      o (fs/options cat db)
      rd (:readers o) units (:units o)
      decs (range fs/train-from (inc end) 12)
      ym (fn [t] (format "%d-%02d" (quot t 12) (inc (mod t 12))))
      u (fs/level-input rd units)
      ux (fs/level-x rd units fs/train-from)]
  (println (format "fiscal reversal shadow: coverage at December origins %s to %s (catalogue and series at %s)" (ym fs/train-from) (ym end) (ym end)))
  (println (format "   fiscal catalogue countries: %d" (count units)))
  (doseq [t decs :when (or (zero? (mod (quot t 12) 5)) (= t end))]
    (println (format "   %s  exp24 %3d of %d   bal24 %3d of %d   u_t %s"
                     (ym t) (count (filter #((:exp rd) % t) units)) (count units)
                     (count (filter #((:bal rd) % t) units)) (count units)
                     (if (first (u t)) "observed" "missing"))))
  (let [obs (filter #(first (u %)) decs)]
    (println (format "   u_t observed at %d of %d Decembers; first %s; standardized value present at %d"
                     (count obs) (count decs) (if (seq obs) (ym (first obs)) "never")
                     (count (filter #(not= 0.0 (first (ux %))) decs)))))
  (let [lags (for [un units :let [s (db [un "fiscal/expenditure_gdp"])] :when s
                   :let [ps (:period s) as (:available s)
                         i (last (filter #(<= (aget ^longs as %) end) (range (count ps))))]
                   :when i]
               (- end (aget ^longs ps i)))]
    (println (format "   expenditure: newest year readable at %s, lag in months across %d countries: %s"
                     (ym end) (count lags) (str/join " " (for [[l n] (sort (frequencies lags))] (str l ":" n))))))
  (let [fc (gi/read-forecasts (str "data/runs/" run "/fiscal_consolidation/forecasts.tsv"))
        rows (fs/level-rows fc o (min end fs/first-origin))
        by (frequencies (map :origin rows))]
    (println (format "   S2 learning rows known by %s: %d rows over %d origins (%s to %s)"
                     (ym (min end fs/first-origin)) (count rows) (count by)
                     (if (seq by) (ym (apply min (keys by))) "none") (if (seq by) (ym (apply max (keys by))) "none")))
    (println "   counts only; no fit or score printed")))
