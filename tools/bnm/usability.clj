(ns bnm.usability
  "The usability review (docs/CALIBRATION.md, usability review and its
  correction, bnm-15w): per kind, how a run's year node ranks countries and
  how its probabilities stand, on the catalogues the base is scored on.

  Rows: the year node's country rows at December origins `from`-`to`,
  resolved and with the climatology known. Per kind: AUC within origin
  (pooled by onset pairs) and pooled; log skill against climatology,
  bnm.benchmarks' :rate (the past rate over rows resolved by the origin);
  mean p over the rate; lift (the top tenth's rate over the rate); and the
  AUC of history, the count of the country's onsets in the ten years to the
  origin published at it, and the model's AUC less history's. 90% intervals
  over origin years.

    jolt -A:tools -M -m bnm.usability --run t189-fp [--from 2003 --to 2022] [--reps 2000]

  Prints and writes data/runs/<run>/usability.txt."
  (:require [augur.score :as sc]
            [bnm.benchmarks :as bm]
            [bnm.cli :as cli]
            [bnm.kinds :as kinds]
            [bnm.lattice-banking :as lb]
            [bnm.ledger :as lg]
            [bnm.world-run :as wr]
            [clojure.java.io :as io]))

(defn history
  "How many of `place`'s onsets of `cat` fall in the ten years to origin
  `t` and are published at it: (t - 120, published-through], each once."
  [cat place t]
  (count (subseq (lb/onsets-at cat place t) > (- (long t) 120) <= (lb/published-through cat t))))

(defn origin-pairs
  "{year [U pairs]}: per origin year, the Mann-Whitney sum of `score` over
  rows ({:year :y}) with an onset against those without (ties half), and
  the number of such pairs; origins without both outcomes left out."
  [rows score]
  (into {} (for [[yr g] (group-by :year rows)
                 :let [pos (count (filter :y g)) neg (- (count g) pos)
                       a (sc/auc (map #(double (score %)) g) (map :y g))]
                 :when a]
             [yr [(* a pos neg) (* pos neg)]])))

(defn- pooled
  "Origin years `years`' summed values over their summed counts ({year
  [sum n]}); a draw may repeat a year."
  [per years]
  (let [ps (keep per years) n (reduce + (map second ps))]
    (when (pos? n) (/ (reduce + (map first ps)) (double n)))))

(defn pooled-auc
  "The AUC of origin years `years` (a draw may repeat one) pooled by pairs."
  [per years]
  (pooled per years))

(defn ll
  "The log loss of `p` for outcome `y`, p clipped to [1e-9, 1 - 1e-9]."
  [p y] (let [p (min (max (double p) 1e-9) (- 1.0 1e-9))] (- (Math/log (if y p (- 1.0 p))))))

(defn origin-loss
  "{year [summed log-loss gain of :p over :rate, rows]}."
  [rows]
  (update-vals (group-by :year rows)
               (fn [g] [(reduce + (map #(- (ll (:rate %) (:y %)) (ll (:p %) (:y %))) g)) (count g)])))

(defn log-skill
  "The mean per-row log-loss gain over climatology of origin years `years`."
  [per years]
  (pooled per years))

(defn lift
  "The onset rate of the top tenth of `rows` by :p over their rate."
  [rows]
  (let [n (count rows) rate (/ (count (filter :y rows)) (double n))
        top (take (max 1 (quot n 10)) (sort-by (comp - :p) rows))]
    (when (pos? rate) (/ (/ (count (filter :y top)) (double (count top))) rate))))

(defn grade
  "The registered grade: a ranking if the within-origin AUC's lower bound
  is above 0.5 and lift at least 2; probabilities if also the log skill's
  lower bound is above 0 and p/rate within 0.67-1.5; a usable kind whose
  AUC over history has its lower bound at or below 0 is noted."
  [{:keys [auc-lo lift skill-lo ratio over-history-lo]}]
  (let [ranking (and (> auc-lo 0.5) (>= lift 2.0))
        g (cond (not ranking) "not usable"
                (and (> skill-lo 0.0) (<= 0.67 ratio 1.5)) "probabilities"
                :else "ranking")]
    (if (and ranking (<= over-history-lo 0.0)) (str g "; history does as well") g)))

(defn draws
  "`reps` draws of `years` with replacement, seeded."
  [years reps seed]
  (let [rng (java.util.Random. (long seed)) v (vec years) n (count v)]
    (vec (repeatedly reps (fn [] (vec (repeatedly n #(v (.nextInt rng n)))))))))

(defn- q [xs f] (let [v (vec (sort xs))] (v (int (* f (dec (count v)))))))

(defn kind-report
  "The review's figures for one kind's year rows ({:place :t :p :y :rate})."
  [rows cat reps]
  (let [rows (mapv #(assoc % :year (quot (:t %) 12) :hist (history cat (:place %) (:t %))) rows)
        years (sort (distinct (map :year rows)))
        pm (origin-pairs rows :p) ph (origin-pairs rows :hist) pl (origin-loss rows)
        ds (draws years reps 1)
        diff (fn [ys] (let [a (pooled-auc pm ys) b (pooled-auc ph ys)] (when (and a b) (- a b))))
        aucs (keep #(pooled-auc pm %) ds) skills (keep #(log-skill pl %) ds) diffs (keep diff ds)
        n (count rows) pos (count (filter :y rows)) rate (/ pos (double n))
        r {:n n :pos pos :rate rate
           :auc (pooled-auc pm years) :auc-lo (q aucs 0.05) :auc-hi (q aucs 0.95)
           :auc-pooled (sc/auc (map :p rows) (map :y rows))
           :history (pooled-auc ph years)
           :over-history (diff years) :over-history-lo (q diffs 0.05) :over-history-hi (q diffs 0.95)
           :skill (log-skill pl years) :skill-lo (q skills 0.05) :skill-hi (q skills 0.95)
           :ratio (/ (/ (reduce + (map :p rows)) n) rate)
           :lift (lift rows)}]
    (assoc r :grade (grade r))))

(defn year-rows
  "One kind's year country rows with bnm.benchmarks' :rate, at December
  origins in `from`-`to`, resolved, with the rate known."
  [dir cat from to]
  (filterv #(and (boolean? (:y %)) (some? (:rate %)) (= 11 (mod (:t %) 12)) (<= from (quot (:t %) 12) to))
           (:year (bm/kind-benchmarks dir cat))))

(defn -main [& args]
  (let [{:keys [run from to reps]} (cli/opts args)
        from (or (some-> from parse-long) 2003) to (or (some-> to parse-long) 2022)
        reps (or (some-> reps parse-long) 2000)
        cats (wr/run-catalogues (wr/options (lg/command "x" 24311)))
        ks (sort (filter #(.exists (io/file (str "data/runs/" run "/" % "/forecasts.tsv"))) (keys kinds/tiers)))
        out (StringBuilder.)
        say (cli/say-fn out {:flush false})]
    (say (format "%s: year node, countries, December origins %d-%d; AUC within origin, 90%% over origin years (%d draws, seed 1)" run from to reps))
    (say (format "%-20s %5s %4s %6s  %-22s %6s  %-24s %7s  %-26s %6s %5s  %s"
                 "kind" "rows" "pos" "rate" "AUC" "pooled" "log skill vs clim" "history" "over history" "p/rate" "lift" "grade"))
    (doseq [k ks :let [rows (year-rows (str "data/runs/" run "/" k) (cats k) from to)] :when (seq rows)
            :let [{:keys [n pos rate auc auc-lo auc-hi auc-pooled history over-history over-history-lo over-history-hi
                          skill skill-lo skill-hi ratio lift grade]} (kind-report rows (cats k) reps)]]
      (say (format "%-20s %5d %4d %6.3f  %.3f [%.3f, %.3f] %6.3f  %+.4f [%+.4f, %+.4f] %7.3f  %+.3f [%+.3f, %+.3f] %6.2f %5.1f  %s"
                   k n pos rate auc auc-lo auc-hi auc-pooled skill skill-lo skill-hi history
                   over-history over-history-lo over-history-hi ratio lift grade)))
    (spit (str "data/runs/" run "/usability.txt") (str out))))
