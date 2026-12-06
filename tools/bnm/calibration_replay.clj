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

(defn- bin-of [p]
  (let [edges (:edges cal/probability)]
    (or (first (keep-indexed (fn [i e] (when (<= p e) i)) edges)) (dec (count edges)))))

(defn lender
  "The bin whose calibration bin `i` borrows under augur's :neighbour prior,
  given the bins' counts `n`: itself when it has seen at least `populated`,
  else the nearest that has (the lower on a tie); nil when none has."
  [n i populated]
  (let [seen (keep-indexed (fn [j c] (when (>= (double c) populated) j)) n)]
    (cond (>= (double (nth n i)) populated) i
          (seq seen) (apply min-key #(+ (* 2 (Math/abs (long (- % i)))) (if (< % i) 0 1)) seen))))

(def variants
  "The calibrator options each named variant adds to bnm.calibrate/probability
  (docs/studies/CALIBRATION-PRIORS.md); a bare augur prior is itself."
  {:legacy {:prior :raw :bin-prior :query}
   :center {:prior :raw :bin-prior :center}
   :neighbour-center {:prior :neighbour :bin-prior :center}})

(defn- variant [pr] (get variants pr {:prior pr}))

(defn replay
  "{:rows} of `origins` (each a seq of rows as parse-line gives), each row
  with :cal {prior p} under each of `priors`, calibrated by the table the
  earlier origins taught, and :seen, the forecasts its bin had seen."
  [origins priors]
  (loop [os origins table {} out (transient [])]
    (if-let [rows (first os)]
      (let [scored (for [{:keys [channel stratum p] :as r} rows
                         :let [k [channel stratum]]]
                     (assoc r :key k :seen (bin-n table k p) :state (get table k)
                            :cal (into {} (for [pr priors]
                                            [pr (pcal/calibrate table k p (merge cal/probability (variant pr)))]))))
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
                                                       (.listFiles (io/file dir))))
        :let [origin (str/replace (.getName ^java.io.File f) ".tsv" "")]]
    (with-open [r (io/reader f)] (mapv #(assoc % :origin origin) (keep parse-line (line-seq r))))))

(defn- brier [p o] (let [d (- (double p) (if o 1.0 0.0))] (* d d)))
(defn- logl [p o] (let [p (min (- 1.0 1e-6) (max 1e-6 (double p)))] (- (Math/log (if o p (- 1.0 p))))))

(defn diagnose
  "For key `k`'s rows (replay's), by raw-probability bin and by origin:
  rows, outcome rate, mean calibrated p under :raw and :neighbour, the
  paired score differences (neighbour minus raw, summed), the bin that lent
  the neighbour prior with its weighted count and calibration ratio, and the
  rows moved by at least 0.01."
  [rows k]
  (let [rs (filter #(= k (:key %)) rows)
        populated (:shrink cal/probability)
        edges (:edges cal/probability)
        center (fn [i] (/ (+ (if (zero? i) 0.0 (nth edges (dec i))) (nth edges i)) 2.0))
        info (fn [{:keys [p state cal outcome] :as r}]
               (let [b (bin-of p)
                     n (or (:n state) (vec (repeat (count edges) 0.0)))
                     pos (or (:pos state) (vec (repeat (count edges) 0.0)))
                     l (lender n b populated)]
                 (assoc r :bin b :lender l
                        :lender-n (when l (nth n l))
                        :lender-ratio (when (and l (pos? (nth n l))) (/ (/ (nth pos l) (nth n l)) (center l)))
                        :dbrier (- (brier (:neighbour cal) outcome) (brier (:raw cal) outcome))
                        :dlog (- (logl (:neighbour cal) outcome) (logl (:raw cal) outcome))
                        :moved (>= (Math/abs (- (double (:neighbour cal)) (double (:raw cal)))) 0.01))))
        xs (map info rs)
        mean (fn [f g] (when (seq g) (/ (reduce + (map f g)) (double (count g)))))
        summary (fn [g] {:n (count g) :rate (mean #(if (:outcome %) 1.0 0.0) g)
                         :raw (mean #(get-in % [:cal :raw]) g) :neighbour (mean #(get-in % [:cal :neighbour]) g)
                         :dbrier (reduce + (map :dbrier g)) :dlog (reduce + (map :dlog g))
                         :moved (count (filter :moved g))
                         :lenders (frequencies (map :lender (filter #(not= (:lender %) (:bin %)) g)))
                         :lender-n (mean #(or (:lender-n %) 0.0) (filter #(and (:lender %) (not= (:lender %) (:bin %))) g))
                         :lender-ratio (mean #(or (:lender-ratio %) 0.0) (filter #(and (:lender %) (not= (:lender %) (:bin %))) g))})]
    {:by-bin (into (sorted-map) (for [[b g] (group-by :bin xs)] [b (summary g)]))
     :by-origin (->> (group-by :origin xs) (map (fn [[o g]] [o (summary g)])) (sort-by (comp :dbrier second) >) vec)}))

(defn- line [label {:keys [n brier log rate mean]}]
  (format "  %-14s n %8d  brier %.5f  log %.5f  mean p %.4f  rate %.4f" label n brier log mean rate))

(defn- show-diagnosis [run k {:keys [by-bin by-origin]}]
  (let [edges (:edges cal/probability)
        fmt (fn [label {:keys [n rate raw neighbour dbrier dlog moved lenders lender-n lender-ratio]}]
              (format "  %-12s n %6d  rate %.3f  p raw %.3f  nb %.3f  dBrier %+8.3f  dlog %+8.3f  moved %5d  lenders %s  lender n %s  ratio %s"
                      label n rate raw neighbour dbrier dlog moved (pr-str lenders)
                      (if lender-n (format "%.1f" lender-n) "-") (if lender-ratio (format "%.2f" lender-ratio) "-")))]
    (println "Diagnosis of" (pr-str k) "in" run "(differences are neighbour minus raw, summed over rows)")
    (println "By raw-probability bin (upper edge):")
    (doseq [[b m] by-bin] (println (fmt (str "bin " b " <=" (nth edges b)) m)))
    (println "By origin, the largest losses first:")
    (doseq [[o m] (take 12 by-origin)] (println (fmt o m)))
    (println "  ..." (count by-origin) "origins; the largest gains:")
    (doseq [[o m] (take-last 5 by-origin)] (println (fmt o m)))))

(defn -main [run & [channel stratum]]
  (if channel
    (let [k [(keyword channel) (keyword stratum)]
          origins (origin-rows (str "data/runs/" run "/rows"))]
      (show-diagnosis run k (diagnose (:rows (replay origins [:raw :neighbour])) k)))
  (let [priors [:legacy :center :neighbour-center]
        {:keys [rows]} (replay (origin-rows (str "data/runs/" run "/rows")) priors)
        {:keys [overall thin by-key by-stratum]} (metrics rows priors)
        show (fn [title m] (println title) (doseq [p (cons :uncalibrated priors)] (when-let [s (m p)] (println (line (name p) s)))))]
    (show (str "All escalation rows of " run) overall)
    (show "Rows in thin bins (fewer than :shrink forecasts seen)" thin)
    (doseq [[s m] by-stratum] (show (str "Stratum " (name s)) m))
    (doseq [[k m] by-key] (show (str "Key " (pr-str k)) m))
    (let [fin (filter #(and (= [:violence :quiet] (:key %)) (< 0.4 (:p %) 0.5)) rows)]
      (show "Quiet violence rows at raw p 0.4-0.5 (Finland's bin)" (:overall (metrics fin priors)))))))
