;; t192-rerank's 3-month-late check (docs/CALIBRATION.md, registered 4
;; December 2026): bnm.market-rerank on the base's market crash forecasts
;; with every input read 3 months before the origin, scored as v2 (within-
;; origin AUC change against the base, 2003-2022), beside the on-time
;; re-rank. At least half the on-time gain kept: "selects countries at
;; risk"; less: "spots crashes under way".
;; jolt -A:tools -M docs/studies/market_rerank_late.clj [run]
(require '[bnm.market-rerank :as mr] '[bnm.usability :as us] '[bnm.world-run :as wr] '[bnm.ledger :as lg]
         '[bnm.named :as nm] '[bnm.slow-train :as st] '[clojure.java.io :as io] '[clojure.string :as str])
(let [run (or (first *command-line-args*) "t191-split")
      dir (str "data/runs/" run "/market_crash")
      opts (wr/options (lg/command "x" 24311))
      cat ((wr/run-catalogues opts) "market_crash")
      db (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv") (wr/series-opts opts))
      fs (with-open [r (io/reader (str dir "/forecasts.tsv"))]
           (vec (for [line (line-seq r) :let [[s place o p] (str/split line #"\t")]]
                  {:scale (keyword s) :place place :origin (parse-long o) :p (parse-double p)})))
      base (mr/options cat db)
      f (:features base)
      p-of (fn [out] (into {} (for [{:keys [scale place origin p]} out :when (= :year scale)] [[place origin] p])))
      on-time (p-of (mr/rerank fs base))
      late (p-of (mr/rerank fs (assoc base :features (fn [u t] (f u (- t 3))))))
      rows (mapv #(assoc % :year (quot (:t %) 12)) (us/year-rows dir cat 2003 2022))
      origins (range 2003 2023)
      ds (us/draws (vec origins) 2000 1)
      q (fn [xs fr] (let [v (vec (sort xs))] (v (int (* fr (dec (count v)))))))
      change (fn [pm] (let [rs (mapv #(assoc % :q (pm [(:place %) (:t %)])) rows)
                            pa (us/origin-pairs rs :q) pb (us/origin-pairs rs :p)]
                        [(- (us/pooled-auc pa origins) (us/pooled-auc pb origins))
                         (keep (fn [ys] (let [x (us/pooled-auc pa ys) y (us/pooled-auc pb ys)] (when (and x y) (- x y)))) ds)]))
      [a da] (change on-time) [b db'] (change late)]
  (println (format "%s market crashes, within-origin AUC change against the base, 2003-2022" run))
  (println (format "   on time        %+.4f [%+.4f %+.4f]" a (q da 0.05) (q da 0.95)))
  (println (format "   3 months late  %+.4f [%+.4f %+.4f]" b (q db' 0.05) (q db' 0.95)))
  (println (format "   kept %.0f%% of the gain: %s" (* 100 (/ b a)) (if (>= (/ b a) 0.5) "selects countries at risk" "spots crashes under way"))))
