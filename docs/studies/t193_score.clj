;; Step 3's gate (docs/CALIBRATION.md, step 3, registered and amended 5
;; December 2026): a t193 run against t192-rerank at the year country
;; nodes, December origins 2003-2022, on the rows both issued and resolved,
;; with the run's labels (so banking under spans is rescored on the arm's
;; spanned rows, amendment A). Prints bnm.links' fold report, the pooled
;; alert cost at 4:1 (bnm.alerts/cost-diff), within-origin AUC pooled by
;; pairs over kinds and origin years, and the gate:
;;   (i) fails the fold rule as amended 18 Nov and dominance (20 Nov)
;;       does not override;
;;   (ii) the pooled alert-cost interval wholly below 0;
;;   (iii) scope, read from runs.sh's same/DIFF lines, judged by hand.
;; jolt -A:tools -M docs/studies/t193_score.clj <run> [bench]
(require '[bnm.links :as links] '[bnm.alerts :as al] '[bnm.paired :as pd] '[bnm.kinds :as kinds]
         '[bnm.usability :as us] '[clojure.java.io :as io])

(let [[run bench] *command-line-args*
      bench (or bench "t192-rerank")
      ks (sort (filter #(.exists (io/file (str "data/runs/" run "/" % "/forecasts.tsv"))) (keys kinds/tiers)))
      rd (fn [r] (into {} (for [k ks] [k (pd/read-lattice (str r "/" k) "year" 2003 2022)])))
      a (rd run) b (rd bench)
      fmt (fn [{:keys [diff lo hi]}] (format "%+.5f [%+.5f %+.5f]" diff lo hi))
      _ (println run "against" bench "at the year nodes, by development fold:")
      _ (doseq [l (links/fold-report run bench ks)] (println l))
      res (vec (for [[x y] (conj links/folds [2003 2022])
                     :let [{:keys [pooled per-kind]} (pd/world-pair run bench ks "year" x y 400 0.1)]]
                 {:brier pooled :pos (reduce + 0 (map :pos (vals per-kind)))}))
      fv (links/fold-verdict {:folds (pop res) :pooled (peek res)})
      dc (al/cost-diff a b 0.2 4.0 400)
      ;; within-origin AUC, each forecast's own rows: paired rows only
      pairs (fn [pick] (apply merge-with (fn [[u n] [u2 n2]] [(+ u u2) (+ n n2)])
                              (for [k ks :let [rows (for [[key [pa y]] (a k) :let [[pb _] (get-in b [k key])] :when pb]
                                                      {:year [k (quot (second key) 12)] :y y :pa pa :pb pb})]]
                                (us/origin-pairs rows pick))))
      auc (fn [per] (us/pooled-auc per (keys per)))
      auc-a (auc (pairs :pa)) auc-b (auc (pairs :pb))
      dv (links/dominance-verdict fv {:pooled (get-in (peek res) [:brier :diff]) :dcost (:diff dc) :auc-gain (- auc-a auc-b)})]
  (println)
  (println (format "   alert cost at 4:1, bench - run (+ = run cheaper): %s" (fmt dc)))
  (println (format "   within-origin AUC pooled by pairs: run %.4f  bench %.4f  gain %+.4f" auc-a auc-b (- auc-a auc-b)))
  (println (format "   (i)  fold rule %s%s" (name (:verdict dv)) (if (= :dominance (:by dv)) " by dominance" "")))
  (println (format "   (ii) alert-cost interval wholly below 0: %s" (neg? (:hi dc))))
  (println (format "   clearly worse on (i)-(ii): %s; (iii) scope from runs.sh"
                   (or (= :fail (:verdict dv)) (neg? (:hi dc))))))
