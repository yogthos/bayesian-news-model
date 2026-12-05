(ns bnm.world-score
  "Trials 42 and 43's first test on a world run (bnm.world-run): each kind's year node with relations against the same world without
     them, origins 2003-2022, on its own outcomes; per kind and pooled with
     the kinds weighed equally (bnm.paired/world-pair), over the kinds the
     graph links (--graph; every kind without one); a kind with no parent
     should match the bench exactly, and its largest difference is printed.
  The joint-forecast and placebo tests went with the links (bnm.world-run
  `streamlined`).

    jolt -A:tools -M -m bnm.world-score --run world --bench world-norel [--reps 400]
                                        [--graph path] [--ews path] [--states path]

  Prints and writes data/runs/<run>/world-score.txt."
  (:require [bnm.cli :as cli]
            [bnm.kinds :as kinds]
            [bnm.paired :as pd]
            [clojure.java.io :as io]))

(defn linked-kinds
  "The kinds with any relation input: the graph's children, the kinds
  warned (bnm.ews-diag) and those with stock-flow states (bnm.state-diag);
  nil without a graph."
  [graph ews states]
  (when graph
    (-> (set (map second (keys graph)))
        (into (keys (:warnings ews)))
        (into (keys (:states states))))))

(defn -main [& args]
  (let [{:keys [run bench reps graph ews states]} (cli/opts args)
        reps (or (some-> reps parse-long) 400)
        all-ks (sort (filter #(.exists (io/file (str "data/runs/" run "/" % "/forecasts.tsv"))) (keys kinds/tiers)))
        ;; the kinds with any relation input: the graph's children and the kinds warned
        _ (when (and (or ews states) (not graph)) (throw (ex-info "bnm.world-score: --ews and --states need --graph" {})))
        linked (when graph (linked-kinds (read-string (slurp graph)) (some-> ews slurp read-string) (some-> states slurp read-string)))
        ks (if linked (filter linked all-ks) all-ks)
        out (StringBuilder.)
        say (cli/say-fn out {:flush false})
        fmt (fn [{:keys [diff lo hi]}] (format "%+.5f [%+.5f %+.5f]%s" diff lo hi (if (pos? lo) " GAIN" "")))
        {:keys [per-kind pooled]} (pd/world-pair run bench ks "year" 2003 2022 reps 0.1)]
    (say (format "1. %s against %s, year nodes on their own outcomes, origins 2003-2022" run bench))
    (say (format "   pooled (kinds equally)  Brier %s  log %s" (fmt pooled) (fmt (:log pooled))))
    (doseq [[k {:keys [brier log n pos]}] (sort-by key per-kind)]
      (say (format "   %-20s n=%5d pos=%4d  Brier %s  log %s" k n pos (fmt brier) (fmt log))))
    (doseq [k (remove (set ks) all-ks)
            :let [a (pd/read-lattice (str run "/" k) "year" 1870 2022)
                  b (pd/read-lattice (str bench "/" k) "year" 1870 2022)
                  d (reduce max 0.0 (for [[key [pa _]] a :let [[pb _] (b key)] :when pb] (Math/abs (- (double pa) (double pb)))))]]
      (say (format "   %-20s no parent: largest difference from %s %.2e%s" k bench d (if (< d 1e-12) "" "  MISMATCH"))))
    (spit (str "data/runs/" run "/world-score.txt") (str out))))
