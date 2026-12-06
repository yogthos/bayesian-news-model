(ns bnm.calibration-replay
  "Replays the escalation calibration over a training run's resolved
  forecasts, in time order, under different augur.calibrate priors, and
  scores each on the same rows: every origin is calibrated by the table
  learned from the origins before it, then teaches it its outcomes, as the
  live model does (bnm.track). For deciding whether a prior is better
  without retraining.

    jolt -A:tools -M -m bnm.calibration-replay v6-q"
  (:require [augur.calibrate :as pcal]
            [bnm.calibrate :as cal]
            [bnm.eval :as ev]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def horizon "The training run's period, in weekly bins." 13)

(defn parse-line
  "An escalation row of a rows file (bnm.train/write-rows!) as {:id :level
  :channel :stratum :p :outcome}, or nil for one the calibration doesn't
  learn from (bnm.eval/outcomes)."
  [line]
  (let [[id level ch stratum last actual _ _ _ _ p] (str/split line #"\t")
        level (keyword (subs level 1))
        channel (keyword ch)]
    (when (and (some #{channel} ev/escalation-channels) (not (#{:region :world} level)))
      {:id id :level level :channel channel :stratum (keyword stratum) :p (parse-double p)
       :outcome (boolean (ev/escalated? (parse-double actual) (parse-double last) horizon))})))

(defn- bin-n
  "How many forecasts the table had seen in p's bin of key `k`."
  [table k p]
  (let [edges (:edges cal/probability)
        i (or (first (keep-indexed (fn [i e] (when (<= p e) i)) edges)) (dec (count edges)))]
    (double (nth (get-in table [k :n]) i 0.0))))

(defn replay
  "{:rows} of `origins` (each a seq of rows as parse-line gives), each row
  with :cal {prior p} under each of `priors`, calibrated by the table the
  earlier origins taught, and :seen, the forecasts its bin had seen."
  [origins priors]
  (loop [os origins table {} out (transient [])]
    (if-let [rows (first os)]
      (let [scored (for [{:keys [channel stratum p] :as r} rows
                         :let [k [channel stratum]]]
                     (assoc r :key k :seen (bin-n table k p)
                            :cal (into {} (for [pr priors]
                                            [pr (pcal/calibrate table k p (assoc cal/probability :prior pr))]))))
            table (pcal/learn table (for [{:keys [key p outcome]} scored] {:key key :p p :outcome outcome})
                              cal/probability)]
        (recur (rest os) table (reduce conj! out scored)))
      {:rows (persistent! out)})))

(defn- score
  "{:n :brier :log :rate :mean} of probabilities `ps` against `outcomes`."
  [ps outcomes]
  (let [n (count ps)
        clip #(min (- 1.0 1e-6) (max 1e-6 (double %)))]
    (when (pos? n)
      {:n n
       :brier (/ (reduce + (map (fn [p o] (let [d (- (double p) (if o 1.0 0.0))] (* d d))) ps outcomes)) n)
       :log (/ (reduce + (map (fn [p o] (- (Math/log (if o (clip p) (- 1.0 (clip p)))))) ps outcomes)) n)
       :rate (/ (count (filter identity outcomes)) (double n))
       :mean (/ (reduce + (map double ps)) n)})))

(defn metrics
  "Scores of `rows` (replay's) under each of `priors` and :uncalibrated:
  overall, by key, by stratum, and in thin bins (those that had seen fewer
  than :shrink forecasts when the row was calibrated)."
  [rows priors]
  (let [shrink (:shrink cal/probability)
        of (fn [rs] (let [os (map :outcome rs)]
                      (into {:uncalibrated (score (map :p rs) os)}
                            (for [pr priors] [pr (score (map #(get-in % [:cal pr]) rs) os)]))))]
    {:overall (of rows)
     :thin (of (filter #(< (:seen %) shrink) rows))
     :by-key (into (sorted-map) (for [[k rs] (group-by :key rows)] [k (of rs)]))
     :by-stratum (into (sorted-map) (for [[s rs] (group-by :stratum rows)] [s (of rs)]))}))

(defn- origin-rows [dir]
  (for [f (sort-by #(.getName ^java.io.File %) (filter #(str/ends-with? (.getName ^java.io.File %) ".tsv")
                                                       (.listFiles (io/file dir))))]
    (with-open [r (io/reader f)] (vec (keep parse-line (line-seq r))))))

(defn- line [label {:keys [n brier log rate mean]}]
  (format "  %-14s n %8d  brier %.5f  log %.5f  mean p %.4f  rate %.4f" label n brier log mean rate))

(defn -main [run & _]
  (let [priors [:raw :neighbour]
        {:keys [rows]} (replay (origin-rows (str "data/runs/" run "/rows")) priors)
        {:keys [overall thin by-key by-stratum]} (metrics rows priors)
        show (fn [title m] (println title) (doseq [p (cons :uncalibrated priors)] (when-let [s (m p)] (println (line (name p) s)))))]
    (show (str "All escalation rows of " run) overall)
    (show "Rows in thin bins (fewer than :shrink forecasts seen)" thin)
    (doseq [[s m] by-stratum] (show (str "Stratum " (name s)) m))
    (doseq [[k m] by-key] (show (str "Key " (pr-str k)) m))
    (let [fin (filter #(and (= [:violence :quiet] (:key %)) (< 0.4 (:p %) 0.5)) rows)]
      (show "Quiet violence rows at raw p 0.4-0.5 (Finland's bin)" (:overall (metrics fin priors))))))
