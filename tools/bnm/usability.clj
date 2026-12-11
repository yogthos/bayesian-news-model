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

  Prints and writes data/runs/<run>/usability.txt; under --base open
  usability-open.txt and the gate's decisions, usability-open.edn, which
  bnm.world-status reads."
  (:require [augur.score :as sc]
            [bnm.benchmarks :as bm]
            [bnm.cli :as cli]
            [bnm.kinds :as kinds]
            [bnm.lattice-banking :as lb]
            [bnm.ledger :as lg]
            [bnm.shock-trial :as st]
            [bnm.world :as w]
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

(defn- origin-gain
  "{year [summed gain of :p over :rate under `loss`, rows]}."
  [rows loss]
  (update-vals (group-by :year rows)
               (fn [g] [(reduce + (map #(- (loss (:rate %) (:y %)) (loss (:p %) (:y %))) g)) (count g)])))

(defn origin-loss
  "{year [summed log-loss gain of :p over :rate, rows]}."
  [rows]
  (origin-gain rows ll))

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


(defn bs
  "The Brier score of `p` for outcome `y`."
  [p y] (let [d (- (double p) (if y 1.0 0.0))] (* d d)))

(defn origin-brier
  "{year [summed Brier gain of :p over :rate, rows]}."
  [rows]
  (origin-gain rows bs))

(defn brier-skill
  "The mean per-row Brier gain over climatology of origin years `years`; above
  0 exactly when the pooled Brier skill score, 1 - BS / BS(clim), is."
  [per years]
  (pooled per years))

(defn boot-p
  "The one-sided bootstrap p of a claim above `null`: draws at or below it,
  (k + 1) / (n + 1). An undefined draw (nil: no onset drawn) cannot show
  the claim and counts against it (review, 9 December 2026)."
  [xs null]
  (/ (inc (count (filter #(or (nil? %) (<= % null)) xs))) (double (inc (count xs)))))

(defn holm
  "Holm's step-down over `ps`, a family of `m` claims (m at least the ps
  given; claims not tested count as not shown) at family-wise `alpha`:
  per p, in order given, whether it is shown."
  [ps m alpha]
  (subvec (st/holm (into (vec ps) (repeat (- m (count ps)) 1.0)) alpha) 0 (count ps)))

(def holm-criteria
  "Each gated lower bound: the draws it is read from, its null, and the key
  its Holm decision is reported under."
  [[:aucs 0.5 :auc-ok] [:skills 0.0 :skill-ok] [:briers 0.0 :brier-ok] [:diffs 0.0 :over-history-ok]])

(defn holm-family
  "{kind {:auc-ok :skill-ok :brier-ok :over-history-ok :p {...}}}: each
  criterion's bootstrap p per kind, Holm-adjusted across the kinds of
  `reps` ({kind {:aucs :skills :briers :diffs}}) as a family of `m` at
  family-wise `alpha`, one-sided (OPEN-BASELINE.md, the amended gate)."
  [reps m alpha]
  (let [ks (vec (keys reps))]
    (reduce (fn [acc [draws null ok]]
              (let [ps (mapv #(boot-p (get-in reps [% draws]) null) ks)]
                (reduce (fn [a [k p s]] (-> a (assoc-in [k ok] s) (assoc-in [k :p ok] p)))
                        acc (map vector ks ps (holm ps m alpha)))))
            {} holm-criteria)))

(defn eligibility
  "The amended gate on Holm decisions: the registered grade, and eligible
  when usable as probabilities with Brier skill shown and history beaten."
  [{:keys [auc-ok lift skill-ok ratio brier-ok over-history-ok]}]
  (let [ranking (and auc-ok (>= lift 2.0))
        probs (and ranking skill-ok (<= 0.67 ratio 1.5))
        g (cond (not ranking) "not usable" probs "probabilities" :else "ranking")]
    {:grade (if (and ranking (not over-history-ok)) (str g "; history does as well") g)
     :eligible (boolean (and probs brier-ok over-history-ok))}))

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
        pm (origin-pairs rows :p) ph (origin-pairs rows :hist) pl (origin-loss rows) pb (origin-brier rows)
        ds (draws years reps 1)
        diff (fn [ys] (let [a (pooled-auc pm ys) b (pooled-auc ph ys)] (when (and a b) (- a b))))
        aucs (mapv #(pooled-auc pm %) ds) skills (mapv #(log-skill pl %) ds) briers (mapv #(brier-skill pb %) ds) diffs (mapv diff ds)
        defined (fn [xs] (vec (remove nil? xs)))
        aucs* (defined aucs) skills* (defined skills) briers* (defined briers) diffs* (defined diffs)
        n (count rows) pos (count (filter :y rows)) rate (/ pos (double n))
        r {:n n :pos pos :rate rate
           :auc (pooled-auc pm years) :auc-lo (q aucs* 0.05) :auc-hi (q aucs* 0.95) :auc-defined (count aucs*)
           :auc-pooled (sc/auc (map :p rows) (map :y rows))
           :history (pooled-auc ph years)
           :over-history (diff years) :over-history-lo (q diffs* 0.05) :over-history-hi (q diffs* 0.95) :diff-defined (count diffs*)
           :skill (log-skill pl years) :skill-lo (q skills* 0.05) :skill-hi (q skills* 0.95)
           :brier (brier-skill pb years) :brier-lo (q briers* 0.05) :brier-hi (q briers* 0.95)
           :ratio (/ (/ (reduce + (map :p rows)) n) rate)
           :lift (lift rows)}]
    (assoc r :grade (grade r) :draws {:aucs aucs :skills skills :briers briers :diffs diffs})))

(defn year-rows
  "One kind's year country rows with bnm.benchmarks' :rate, at December
  origins in `from`-`to`, resolved, with the rate known."
  [dir cat from to]
  (filterv #(and (boolean? (:y %)) (some? (:rate %)) (= 11 (mod (:t %) 12)) (<= from (quot (:t %) 12) to))
           (:year (bm/kind-benchmarks dir cat))))

(defn- catalogues
  "The catalogues the base is scored on: t192-rerank's, or under :open the
  open base's (bnm.world/base-opts), read in its overlay."
  [base]
  (if (= :open base)
    (binding [w/*base* :open] (wr/run-catalogues (w/base-opts)))
    (wr/run-catalogues (wr/options (lg/command "x" 24311)))))

(defn gate-lines
  "The amended gate (OPEN-BASELINE.md, the usability gate): per kind of
  `reports` ({kind report}), each lower bound's bootstrap p Holm-adjusted
  across the kinds as a family of `m` (one-sided, family-wise 0.05), the
  grade on those decisions, and whether the kind is development-eligible."
  [reports m]
  (let [hf (holm-family (update-vals reports :draws) m 0.05)]
    (for [[k r] (sort-by key reports)
          :let [h (hf k) {:keys [grade eligible]} (eligibility (merge r h))
                pf (fn [ok] (format "%.4f%s" (get-in h [:p ok]) (if (h ok) "*" " ")))]]
      (format "%-20s %4d %5d/%-5d %+.4f [%+.4f, %+.4f]  %s %s %s %s  %6.2f %5.1f  %-36s %s"
              k (:pos r) (:auc-defined r) (count (get-in r [:draws :aucs])) (:brier r) (:brier-lo r) (:brier-hi r)
              (pf :auc-ok) (pf :skill-ok) (pf :brier-ok) (pf :over-history-ok)
              (:ratio r) (:lift r) grade (if eligible "development-eligible" "research")))))

(defn gate-decisions
  "The amended gate's decision per kind of `reports`, Holm across a family
  of `m`, as bnm.world-status reads it: {kind {:grade :status}}, the status
  :development-eligible or :research."
  [reports m]
  (let [hf (holm-family (update-vals reports :draws) m 0.05)]
    (into (sorted-map)
          (for [[k r] reports :let [{:keys [grade eligible]} (eligibility (merge r (hf k)))]]
            [k {:grade grade :status (if eligible :development-eligible :research)}]))))

(defn gate-edn
  "What usability-open.edn holds: the run and window the open base's gate
  was decided on, the world the run was finished from (its world.edn:
  manifest, SHA-256 and fingerprint), and each kind's decision. Refuses a
  run that names no world."
  [{:keys [run from to family world]} reports]
  (when-not (:fingerprint world)
    (throw (ex-info (str "usability: data/runs/" run "/world.edn names no world; the run was not finished from one, so the gate clears nothing") {:run run})))
  {:base :open :run run :from from :to to :family family :world world :kinds (gate-decisions reports family)})

(defn -main [& args]
  (let [{:keys [run from to reps base family]} (cli/opts args)
        from (or (some-> from parse-long) 2003) to (or (some-> to parse-long) 2022)
        reps (or (some-> reps parse-long) 2000)
        base (keyword (or base "t192"))
        _ (when-not (#{:t192 :open} base) (throw (ex-info (str "usability: no base " (name base)) {:base base})))
        m (or (some-> family parse-long) 13)
        cats (catalogues base)
        ks (sort (filter #(.exists (io/file (str "data/runs/" run "/" % "/forecasts.tsv"))) (keys kinds/tiers)))
        out (StringBuilder.)
        say (cli/say-fn out {:flush false})
        reports (into (sorted-map)
                      (for [k ks :let [rows (year-rows (str "data/runs/" run "/" k) (cats k) from to)] :when (seq rows)]
                        [k (kind-report rows (cats k) reps)]))]
    (say (format "%s: year node, countries, December origins %d-%d; AUC within origin, 90%% over origin years (%d draws, seed 1)" run from to reps))
    (say (format "%-20s %5s %4s %6s  %-22s %6s  %-24s %7s  %-26s %6s %5s  %s"
                 "kind" "rows" "pos" "rate" "AUC" "pooled" "log skill vs clim" "history" "over history" "p/rate" "lift" "grade"))
    (doseq [[k {:keys [n pos rate auc auc-lo auc-hi auc-pooled history over-history over-history-lo over-history-hi
                       skill skill-lo skill-hi ratio lift grade]}] reports]
      (say (format "%-20s %5d %4d %6.3f  %.3f [%.3f, %.3f] %6.3f  %+.4f [%+.4f, %+.4f] %7.3f  %+.3f [%+.3f, %+.3f] %6.2f %5.1f  %s"
                   k n pos rate auc auc-lo auc-hi auc-pooled skill skill-lo skill-hi history
                   over-history over-history-lo over-history-hi ratio lift grade)))
    (when (= :open base)
      (say "")
      (say (format "Amended gate: one-sided bootstrap p per lower bound, Holm across a family of %d at 0.05 (* shown); an undefined draw (no onset drawn) counts as not shown; AUC draws = defined/all" m))
      (say (format "%-20s %4s %-11s %-28s  %-7s %-7s %-7s %-7s  %6s %5s  %-36s %s"
                   "kind" "pos" "AUC draws" "Brier skill vs clim [90%]" "p AUC" "p log" "p Brier" "p hist" "p/rate" "lift" "grade (Holm)" "status"))
      (doseq [l (gate-lines reports m)] (say l))
      (let [f (io/file "data/runs" run "world.edn")]
        (say (if (.exists f)
               "Gate decisions written to usability-open.edn, with the world the run was finished from"
               "No world.edn: the run wasn't finished from a world, so no gate decisions are written"))))
    (spit (str "data/runs/" run "/usability" (when (= :open base) "-open") ".txt") (str out))
    (let [f (io/file "data/runs" run "world.edn")]
      (when (and (= :open base) (.exists f))
        (spit (str "data/runs/" run "/usability-open.edn")
              (pr-str (gate-edn {:run run :from from :to to :family m :world (read-string (slurp f))} reports)))))))
