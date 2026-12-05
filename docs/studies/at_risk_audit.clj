;; At-risk rows read from data published after the origin (bnm-09t,
;; docs/CALIBRATION.md, registered 4 December 2026). A year row is scored
;; only when an onset was possible in its window (bnm.lattice-banking/
;; onset-in?): no busy month in the year to the origin and, under the
;; catalogue's rule, the refractory gap and inflation's barred months. Here
;; each of those is also read as published at the origin (lb/published-
;; through), and the rows the final reading drops but the published one
;; keeps are counted, with their onsets and the model's p, then added as
;; non-onsets and the kind rescored with bnm.usability.
;; jolt -A:tools -M docs/studies/at_risk_audit.clj <run>
(require '[bnm.lattice-banking :as lb] '[bnm.usability :as us] '[bnm.benchmarks :as bm]
         '[bnm.world-run :as wr] '[bnm.ledger :as lg] '[clojure.string :as str] '[clojure.java.io :as io])

(defn- at-risk?
  "onset-in?'s at-risk test without coverage: no busy month in (t-11, lo]
  and, with a grid, a month the rule can date an onset in."
  [{:keys [busy grid] :as cat} u t lo hi]
  (and (empty? (subseq (get busy u (sorted-set)) >= (- t 11) <= lo))
       (or (nil? grid) (lb/possible-onset? cat u lo hi))))

(defn- published
  "`cat` as published at origin t for unit u: busy months and onsets to
  lb/published-through (onsets as lb/known-onsets gives them), and barred
  months whose year (a bar at January of yr+1 reads yr's inflation) ends by
  then."
  [cat u t]
  (let [pt (lb/published-through cat t)]
    (cond-> (-> cat
                (assoc-in [:busy u] (into (sorted-set) (subseq (get-in cat [:busy u] (sorted-set)) <= pt)))
                (assoc-in [:onsets u] (into (sorted-set) (lb/known-onsets cat u t))))
      (:barred cat) (assoc-in [:barred u] (set (filter #(<= (dec %) pt) (get-in cat [:barred u] #{})))))))

(let [run (or (first *command-line-args*) "t189-fp")
      cats (wr/run-catalogues (wr/options (lg/command "x" 24311)))
      {:keys [offset horizon]} (first (filter #(= :year (:name %)) lb/scales))]
  (println (format "%s: year rows, countries, December origins 2003-2022; rows the final at-risk test drops and the published one keeps" run))
  (println (format "%-20s %6s %6s %8s %6s %7s  %s" "kind" "scored" "dropped" "affected" "onsets" "mean p" "rescored with them as non-onsets"))
  (doseq [k (sort (keys cats))
          :let [dir (str "data/runs/" run "/" k)]
          :when (.exists (io/file dir "forecasts.tsv"))
          :let [cat (cats k)
                all (:year (bm/kind-benchmarks dir cat))
                rate-at (into {} (for [r all :when (:rate r)] [(:t r) (:rate r)]))
                test (filter #(and (= 3 (count (:place %))) (= 11 (mod (:t %) 12)) (<= 2003 (quot (:t %) 12) 2022)) all)
                scored (filterv #(and (boolean? (:y %)) (:rate %)) test)
                dropped (filter #(and (nil? (:y %)) (rate-at (:t %))) test)
                covered? (fn [u lo hi] (and ((:from cat) u) (<= ((:from cat) u) (inc lo)) (<= hi ((:through cat) u))))
                affected (vec (for [{u :place t :t :as r} dropped
                                    :let [lo (+ t offset) hi (+ t offset horizon)]
                                    :when (and (covered? u lo hi) (not (at-risk? cat u t lo hi))
                                               (at-risk? (published cat u t) u t lo hi))]
                                (assoc r :y false :rate (rate-at t)
                                       :onset (boolean (seq (subseq (get-in cat [:onsets u] (sorted-set)) > lo <= hi))))))
                fmt (fn [{:keys [auc skill ratio grade]}] (format "AUC %.3f  log skill %+.4f  p/rate %.2f  %s" auc skill ratio grade))]]
    (println (format "%-20s %6d %6d %8d %6d %7s  %s" k (count scored) (count dropped) (count affected)
                     (count (filter :onset affected))
                     (if (seq affected) (format "%.3f" (/ (reduce + (map :p affected)) (count affected))) "-")
                     (if (seq affected) (fmt (us/kind-report (into scored (map #(dissoc % :onset) affected)) cat 2000)) "")))
    (when (seq affected)
      (when (some :onset affected)
        ;; amendment after the counts (docs/CALIBRATION.md): the rows with an
        ;; onset in the window labelled with it
        (println (format "%-20s %s" "" (str "  labelled with their onsets: "
                                            (fmt (us/kind-report (into scored (map #(-> % (assoc :y (:onset %)) (dissoc :onset)) affected)) cat 2000))))))
      (println (format "%-20s %s" "" (str "  as scored now: " (fmt (us/kind-report scored cat 2000))))))))
