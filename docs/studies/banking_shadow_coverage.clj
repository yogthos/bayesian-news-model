;; Banking commodity exposure shadow (bnm-dpw): coverage, availability and
;; lag checks, as registered (docs/CALIBRATION.md, 6 December 2026). Counts
;; and dates only: no score, no fit printed, nothing compared with an outcome.
;; jolt -A:tools -M docs/studies/banking_shadow_coverage.clj [base-run] [end]
(require '[bnm.banking-shadow :as bs] '[bnm.banking-shadow-issue :as bi] '[bnm.growth-shadow-issue :as gi]
         '[bnm.ledger :as lg] '[bnm.world-run :as wr] '[clojure.string :as str])

(let [[run end] *command-line-args*
      run (or run "t192-rerank") end (parse-long (or end "24311"))
      opts (wr/options (lg/command run end))
      cat ((wr/run-catalogues opts) "banking_crisis")
      db (bi/load-banking (wr/series-opts opts))
      o (bs/options cat db)
      rd (:readers o) units (:units o)
      decs (range bs/train-from (inc end) 12)
      ym (fn [t] (format "%d-%02d" (quot t 12) (inc (mod t 12))))
      n (count units)
      lag (fn [s] (let [ps (:period s) as (:available s)
                        i (last (filter #(<= (aget ^longs as %) end) (range (count ps))))]
                    (when i (- end (aget ^longs ps i)))))
      lags (fn [var] (frequencies (keep #(some-> (db [% var]) lag) units)))
      show-lags (fn [m] (str/join " " (for [[l k] (sort m)] (str l ":" k))))]
  (println (format "banking commodity shadow: coverage at December origins %s to %s (catalogue and series at %s)" (ym bs/train-from) (ym end) (ym end)))
  (println (format "   banking catalogue units: %d" n))
  (doseq [t decs :when (or (zero? (mod (quot t 12) 5)) (= t end))]
    (println (format "   %s  vol24 %3d of %d   primary %3d of %d   exposure %3d of %d   bust24 %s"
                     (ym t) (count (filter #((:vol rd) % t) units)) n
                     (count (filter #((:primary rd) % t) units)) n
                     (count (filter #(bs/exposure rd % t) units)) n
                     (if (first ((:bust rd) t)) "observed" "missing"))))
  (let [obs (filter #(first ((:bust rd) %)) decs)]
    (println (format "   bust24 observed at %d of %d Decembers; first %s" (count obs) (count decs) (if (seq obs) (ym (first obs)) "never"))))
  (println (str "   commodity_tot lag in months at " (ym end) ": " (show-lags (lags "trade/commodity_tot"))))
  (println (str "   agriculture_share lag: " (show-lags (lags "economy/agriculture_share"))))
  (println (str "   resource_rents_gdp lag: " (show-lags (lags "energy/resource_rents_gdp"))))
  (println (str "   all_index lag: " (some-> (db ["world" "commodities/all_index"]) lag)))
  (let [fc (gi/read-forecasts (str "data/runs/" run "/banking_crisis/forecasts.tsv"))
        t (min end bs/first-origin)
        rows (for [{:keys [place origin] :as r} fc
                   :when (and (= :year (:scale r)) (= 3 (count place)) (= 11 (mod origin 12)) (>= origin bs/train-from) (< origin t))
                   :let [l ((:learning o) place origin)]
                   :when (and l (<= (:known-at l) t))]
               origin)
        by (frequencies rows)]
    (println (format "   learning rows known by %s: %d rows over %d origins (%s to %s)"
                     (ym t) (count rows) (count by)
                     (if (seq by) (ym (apply min (keys by))) "none") (if (seq by) (ym (apply max (keys by))) "none")))
    (println "   counts only; no fit or score printed")))
