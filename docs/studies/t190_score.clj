;; t190-pub against the base rescored on its target (docs/CALIBRATION.md,
;; t190-pub, registered 4 December 2026): each kind's country year rows at
;; December origins 2003-2022 resolved under t190-pub's at-risk test, its
;; labels, and the base's p on the same rows (issued for every row, scored
;; or not). Paired as bnm.paired/world-pair: per kind and pooled, 90%.
;; jolt -A:tools -M docs/studies/t190_score.clj <run> <bench>
(require '[augur.score :as sc] '[bnm.paired :as pd] '[bnm.kinds :as kinds] '[bnm.usability :as us]
         '[bnm.world-run :as wr] '[bnm.ledger :as lg]
         '[clojure.java.io :as io] '[clojure.string :as str])

(defn- issued
  "{[place origin] p} of a run's year country rows at December origins
  `from`-`to`, whether scored or not."
  [dir from to]
  (with-open [r (io/reader (str dir "/forecasts.tsv"))]
    (into {} (for [line (line-seq r)
                   :let [[s place o p] (str/split line #"\t") o (parse-long o)]
                   :when (and (= s "year") (= 3 (count place)) (= 11 (mod o 12)) (<= from (quot o 12) to))]
               [[place o] (parse-double p)]))))

(let [[run bench] *command-line-args*
      ks (sort (filter #(.exists (io/file (str "data/runs/" run "/" % "/forecasts.tsv"))) (keys kinds/tiers)))
      rows-of (fn [k] (let [a (pd/read-lattice (str run "/" k) "year" 2003 2022)
                            b (issued (str "data/runs/" bench "/" k) 2003 2022)]
                        (for [[key [pa y]] a :let [pb (b key)] :when pb] [(quot (second key) 12) pa pb y (first key) k])))
      all (vec (mapcat rows-of ks))
      opts {:reps 400 :seed 1 :alpha 0.1 :per-block 1}
      fmt (fn [{:keys [diff lo hi]}] (format "%+.5f [%+.5f %+.5f]%s" diff lo hi (if (pos? lo) " GAIN" (if (neg? hi) " LOSS" ""))))]
  (println (format "%s against %s rescored on %s's rows (year, countries, December origins 2003-2022); above 0 %s is better" run bench run run))
  (println (format "   pooled  n=%d  Brier %s  log %s" (count all) (fmt (sc/paired-loss-2way all pd/brier opts)) (fmt (sc/paired-loss-2way all pd/log-loss opts))))
  (doseq [k ks :let [rs (filterv #(= k (nth % 5)) all)] :when (seq rs)]
    (println (format "   %-20s n=%5d pos=%4d  Brier %s  log %s" k (count rs) (count (filter #(nth % 3) rs))
                     (fmt (sc/paired-loss-2way rs pd/brier opts)) (fmt (sc/paired-loss-2way rs pd/log-loss opts)))))
  (println)
  (println (format "bnm.usability on %s's rows: %s's forecasts, then %s's on the same rows" run run bench))
  (let [cats (wr/run-catalogues (wr/options (lg/command "x" 24311)))
        f (fn [{:keys [auc skill ratio lift grade]}] (format "AUC %.3f  log skill %+.4f  p/rate %.2f  lift %.1f  %s" auc skill ratio lift grade))]
    (doseq [k ks :let [rows (us/year-rows (str "data/runs/" run "/" k) (cats k) 2003 2022)
                       b (issued (str "data/runs/" bench "/" k) 2003 2022)] :when (seq rows)]
      (println (format "   %-20s %s" k (f (us/kind-report rows (cats k) 2000))))
      (println (format "   %-20s %s" "" (f (us/kind-report (mapv #(assoc % :p (b [(:place %) (:t %)])) rows) (cats k) 2000)))))))
