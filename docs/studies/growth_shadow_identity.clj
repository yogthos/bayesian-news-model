;; Growth regimes shadow: identity and coverage check on real data (registered: no score). Origin December 2025, never issued.
(require '[bnm.growth-shadow :as gs] '[bnm.growth-shadow-issue :as gi] '[bnm.market-rerank :as mr]
         '[bnm.ledger :as lg] '[bnm.named :as nm] '[bnm.slow-train :as st] '[bnm.world-run :as wr])
(let [t (+ (* 12 2025) 11)
      opts (wr/options (lg/command "t192-rerank" 24311))
      cat ((wr/run-catalogues opts) "growth_collapse")
      db (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (wr/series-opts opts))
      rd (gs/readers db) units (sort (keys (:onsets cat)))
      fs (gi/read-forecasts "data/runs/t192-rerank/growth_collapse/forecasts.tsv")
      at (filter #(and (= :year (:scale %)) (= 3 (count (:place %))) (= t (:origin %))) fs)
      f2 (gs/feature-fn rd units :G2 gs/train-from)]
  (println "rows at Dec 2025" (count at) "catalogue units" (count units))
  (println "gauge z at Dec 2025" (gs/gauge-z (:gauges rd) gs/train-from t)
           "gauges observed Decembers 1980-2025" (count (filter #(some? (first ((:gauges rd) %))) (range gs/train-from (inc t) 12)))
           (count (filter #(some? (second ((:gauges rd) %))) (range gs/train-from (inc t) 12))))
  (println "income observed" (count (filter #(some-> ((:income rd) (:place %) t) pos?) at))
           "openness observed" (count (filter #((:openness rd) (:place %) t) at)))
  (doseq [v [:G1 :G2]]
    (let [o (assoc (gs/options cat db v) :from t)
          out (filter #(and (= :year (:scale %)) (= 3 (count (:place %))) (= t (:origin %))) (mr/rerank fs o))
          m (fn [rs] (/ (reduce + (map :p rs)) (count rs)))]
      (println v "mean held" (< (Math/abs (- (m at) (m out))) 1e-9) "all finite" (every? #(Double/isFinite (:p %)) out)
               "changed rows" (count (filter true? (map #(not= (:p %1) (:p %2)) at out)))))))
