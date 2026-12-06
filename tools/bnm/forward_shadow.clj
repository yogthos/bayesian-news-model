(ns bnm.forward-shadow
  "The forward-only shadows' shared machinery (docs/CALIBRATION.md, step 4:
  food bnm-z62, fiscal bnm-rjz): a common log-odds level fitted causally
  with no intercept and each origin weighted to sum to one, the regime
  split, the label refusal, the country-block comparison and the issue
  writer. No shadow is scored on an origin before December 2026."
  (:require [augur.logit :as lgt]
            [augur.math :as m]
            [bnm.lattice-banking :as lb]
            [bnm.ledger :as lg]
            [bnm.usability :as us]
            [bnm.world-run :as wr]
            [clojure.java.io :as io]
            [clojure.java.shell :as sh]
            [clojure.pprint :as pp]
            [clojure.string :as str]))

(def first-origin "December 2026, the first shadow origin." (+ (* 12 2026) 11))
(def train-from "December 1980, the first origin learned from." (+ (* 12 1980) 11))

(defn clip [p] (min (max (double p) 1e-6) (- 1.0 1e-6)))

(defn country-year? [{:keys [scale place origin]}]
  (and (= :year scale) (= 3 (count place)) (= 11 (mod (long origin) 12))))

(defn standardize
  "{k x} with each x as (x - mean) / population sd over the map; nil when
  fewer than two values or no spread."
  [vs]
  (let [xs (vals vs) n (count xs)]
    (when (> n 1)
      (let [mu (/ (reduce + xs) n) sd (Math/sqrt (/ (reduce + (map #(let [d (- % mu)] (* d d)) xs)) n))]
        (when (pos? sd) (update-vals vs #(/ (- % mu) sd)))))))

(defn gauge-z
  "The gauges at December origin t, each standardized by its mean and
  population sd over the December origins from `from` to t at which it is
  observed; nil for a gauge missing at t. `gauges` (fn [t]) gives the raw
  vector, of the same length at every t."
  [gauges from t]
  (let [ts (range from (inc t) 12)]
    (mapv (fn [j] (let [vs (into {} (keep #(when-let [v (nth (gauges %) j)] [% (double v)]) ts))]
                    (when (contains? vs t) (get (standardize vs) t))))
          (range (count (gauges t))))))

(defn cross-z
  "{unit z} of (f unit t) standardized across `units` observed at t."
  [f units t]
  (or (standardize (into {} (keep #(when-let [v (f % t)] [% (double v)]) units))) {}))

;; --- the level: no intercept, each origin once ---

(defn level-rows
  "The level's learning rows at origin t: year country rows at December
  origins from `train-from` whose labels are known by t, x (level-x
  origin), the issued log odds as offset, and weight 1/n at an origin of n
  rows, so each origin counts once."
  [forecasts {:keys [learning level-x train-from]} t]
  (let [rows (for [{:keys [place origin p] :as r} forecasts
                   :when (and (country-year? r) (>= origin train-from) (< origin t))
                   :let [l (learning place origin)]
                   :when (and l (<= (:known-at l) t))]
               {:origin origin :place place :x (level-x origin) :y (:y l) :o (m/logit (clip p))})
        n (frequencies (map :origin rows))]
    (mapv #(assoc % :w (/ 1.0 (n (:origin %)))) rows)))

(defn level-fit
  "The level's coefficients: no intercept, the posterior mode under
  independent Gaussian priors {:mean [..] :sd s} on the inputs' own
  (standardized) scale; the prior means with no rows."
  ^doubles [rows {:keys [mean sd]}]
  (lgt/fit rows (count mean) {:prior (/ 1.0 (* sd sd)) :intercept false :raw (set (range (count mean))) :prior-mean mean}))

(defn shifts
  "(fn [t]) the level's log-odds shift at origin t, fitted on `forecasts`
  (the base's offsets) under `priors`."
  [forecasts {:keys [level-x] :as opts} priors]
  (memoize (fn [t] (let [b (level-fit (level-rows forecasts opts t) priors)]
                     (reduce + (map * (seq b) (level-x t)))))))

(defn shifted
  "`rows` with the year country rows at December origins from `from` moved
  by (d origin) in log odds; a zero shift leaves a row exactly as issued."
  [rows d from]
  (mapv (fn [{:keys [origin p] :as r}]
          (let [x (when (and (country-year? r) (>= origin from)) (double (d origin)))]
            (if (and x (not (zero? x))) (assoc r :p (m/expit (+ (m/logit (clip p)) x))) r)))
        rows))

(defn shadow-rows
  "The rows at December origin `t` (>= the first origin): every year
  country row issued at t, sorted by place, with the base's p (:base) and
  each variant's ({key forecasts-after-the-variant})."
  [forecasts variants t]
  (when-not (and (>= t first-origin) (= 11 (mod t 12)))
    (throw (ex-info "bnm.forward-shadow: the origin must be a December from 2026" {:t t})))
  (let [at? (fn [r] (and (country-year? r) (= t (:origin r))))
        base (sort-by :place (filter at? forecasts))
        by (into {} (for [[k rs] variants] [k (into {} (for [r rs :when (at? r)] [(:place r) (:p r)]))]))]
    (when (empty? base) (throw (ex-info "bnm.forward-shadow: no year country rows at the origin" {:t t})))
    (mapv (fn [{:keys [place p]}] (into {:place place :base p} (for [[k m] by] [k (m place)]))) base)))

;; --- the issue ---

(defn write-origin!
  "Writes `rows` (columns place then `cols`) to `dir`/shadow.tsv and
  `manifest` (the output's sha256 and the row count added) to
  `dir`/manifest.edn; returns the manifest's sha256. Refuses when `dir`
  exists: an issued origin is never rewritten."
  [dir cols rows manifest]
  (when (.exists (io/file dir)) (throw (ex-info (str dir " exists: an issued origin is never rewritten") {:dir dir})))
  (let [out (str dir "/shadow.tsv") mpath (str dir "/manifest.edn")]
    (io/make-parents out)
    (spit out (apply str (str/join "\t" (cons "place" (map name cols))) "\n"
                     (for [r rows] (str (str/join "\t" (cons (:place r) (map r cols))) "\n"))))
    (spit mpath (with-out-str (pp/pprint (assoc manifest :outputs (lg/hashes [out]) :rows (count rows)))))
    (lg/sha256-big mpath)))

(defn read-forecasts
  "A run's forecasts.tsv as {:scale :place :origin :p} rows."
  [path]
  (with-open [r (io/reader path)]
    (vec (for [line (line-seq r) :let [[s place o p] (str/split line #"\t")]]
           {:scale (keyword s) :place place :origin (parse-long o) :p (parse-double p)}))))

(defn issue!
  "Issues a shadow at December `year` on base run `run` (its command at
  month `end`): (rows-fn run-options forecasts t) gives the rows, every file
  it reads recorded; writes shadow/`dir`/<YYYY>-12/ with columns `cols` and
  a manifest (`shadow`, origin, time, code commit and whether src, tools or
  deps.edn are dirty, `specification`, base run and command, every input
  read and every output with its sha256). Refuses an existing origin;
  prints the manifest's sha256 and returns it."
  [{:keys [run year end kind dir cols shadow specification rows-fn]}]
  (let [t (+ (* 12 (parse-long year)) 11)
        dir (format "shadow/%s/%s-12" dir year)
        _ (when (.exists (io/file dir)) (throw (ex-info (str dir " exists: an issued origin is never rewritten") {:dir dir})))
        cmd (lg/command run (parse-long end))
        [rows read] (lg/recording #(rows-fn (wr/options cmd) (read-forecasts (str "data/runs/" run "/" kind "/forecasts.tsv")) t))
        sha (write-origin! dir cols rows
                           {:shadow shadow :origin t :origin-month (str year "-12")
                            :created (str (java.time.Instant/now))
                            :code-commit (str/trim (:out (sh/sh "git" "rev-parse" "HEAD")))
                            :code-dirty (not (str/blank? (:out (sh/sh "git" "status" "--porcelain" "--" "src" "tools" "deps.edn"))))
                            :specification specification
                            :base-run run :offset (str "the base run's " kind " year country p") :base-command cmd
                            :inputs (lg/hashes (sort (distinct read)))})]
    (println (format "%s: %d rows; manifest %s/manifest.edn sha256 %s" dir (count rows) dir sha))
    sha))

;; --- the gate's parts (run only when the labels are known) ---

(defn require-known!
  "Throws unless lb/label-known-at on `cat` says every origin in `years`
  has its labels known by month `end` (windows to t + 24)."
  [cat years end]
  (doseq [y years :let [t (+ (* 12 y) 11) k (lb/label-known-at cat (+ t 24))]]
    (when (> k end)
      (throw (ex-info (format "labels for December %d are known only from month %d (end %d)" y k end) {:year y :known k :end end})))))

(defn regimes
  "{year regime} for origins {t rate}: :wave at a rate of at least
  `wave-rate`, :post-wave the year after a wave that is not one, else
  :calm. `prior-rate` (fn [t]) gives the rate of the origin before the
  first."
  [rates prior-rate wave-rate]
  (into (sorted-map)
        (for [[t r] rates
              :let [prev (if (contains? rates (- t 12)) (rates (- t 12)) (prior-rate t))]]
          [(quot t 12) (cond (>= r wave-rate) :wave
                             (and prev (>= prev wave-rate)) :post-wave
                             :else :calm)])))

(defn origin-rates [rows] (into {} (for [[t g] (group-by :origin rows)] [t (/ (count (filter :y g)) (double (count g)))])))

(defn- ll [p y] (let [p (clip p)] (- (Math/log (if y p (- 1.0 p))))))
(defn- br [p y] (let [d (- (double p) (if y 1.0 0.0))] (* d d)))
(defn auc-of [rows k] (us/pooled-auc (us/origin-pairs (map #(assoc % :year (:origin %)) rows) k) (distinct (map :origin rows))))
(defn cost [rows k] (/ (+ (* 4.0 (count (filter #(and (:y %) (< (k %) 0.2)) rows)))
                           (count (filter #(and (not (:y %)) (>= (k %) 0.2)) rows)))
                        (count rows)))
(defn rate [rows k pos?] (let [g (filter #(= pos? (boolean (:y %))) rows)]
                           (when (seq g) (/ (count (filter #(>= (k %) 0.2) g)) (double (count g))))))

(def stats
  "Each difference with positive better: AUC candidate - base; log score,
  Brier, alert cost and false-alarm rate base - candidate."
  {:auc (fn [rs c b] (let [x (auc-of rs c) y (auc-of rs b)] (when (and x y) (- x y))))
   :log (fn [rs c b] (/ (reduce + (map #(- (ll (b %) (:y %)) (ll (c %) (:y %))) rs)) (count rs)))
   :brier (fn [rs c b] (/ (reduce + (map #(- (br (b %) (:y %)) (br (c %) (:y %))) rs)) (count rs)))
   :cost (fn [rs c b] (- (cost rs b) (cost rs c)))
   :fa (fn [rs c b] (let [x (rate rs b false) y (rate rs c false)] (when (and x y) (- x y))))})

(defn quantile [xs f] (let [v (vec (sort xs))] (when (seq v) (v (int (* f (dec (count v))))))))

(defn country-draws
  "`n` country-block resamples of `rows`: each draw takes countries with
  replacement and every row of a drawn country, at all origins alike."
  [rows n seed]
  (let [by (group-by :place rows) ps (vec (sort (keys by))) k (count ps) g (m/rng seed)]
    (vec (repeatedly n (fn [] (vec (mapcat (fn [_] (by (ps (long (* k (m/next-double! g)))))) (range k))))))))

(defn compare-on
  "{stat {:diff :lo :hi}} of candidate `c` against `b` for each of `stats`
  (`stats` by default), 90% intervals over `draws`."
  ([rows draws c b] (compare-on stats rows draws c b))
  ([stats rows draws c b]
   (into {} (for [[nm f] stats]
              (let [ds (keep #(f % c b) draws)]
                [nm {:diff (f rows c b) :lo (quantile ds 0.05) :hi (quantile ds 0.95)}])))))

(defn report
  "`compare-on` plus each origin's log and AUC change, the regime cells
  (:not-applicable when empty, no claim of evidence), the calm origins'
  false-alarm change, hit and false-alarm rates, and each origin's mean p
  against its rate. `reg` {year regime}."
  [rows draws c b reg]
  (let [r (compare-on rows draws c b)
        by-t (group-by :origin rows)
        cell (fn [k] (let [g (filter #(= k (reg (quot (:origin %) 12))) rows)]
                       (if (empty? g) :not-applicable
                           {:auc ((:auc stats) g c b) :log ((:log stats) g c b) :cost ((:cost stats) g c b)
                            :origins (count (distinct (map :origin g)))})))
        calm (filter #(= :calm (reg (quot (:origin %) 12))) rows)]
    (assoc r
           :per-origin (into (sorted-map) (for [[t g] by-t] [(quot t 12) {:log ((:log stats) g c b) :auc ((:auc stats) g c b)}]))
           :calm-fa (if (empty? calm) :not-applicable ((:fa stats) calm c b))
           :regimes {:wave (cell :wave) :post-wave (cell :post-wave) :calm (cell :calm)}
           :hit {:base (rate rows b true) :candidate (rate rows c true)}
           :fa-rate {:base (rate rows b false) :candidate (rate rows c false)}
           :mean-p (into (sorted-map) (for [[t g] by-t] [(quot t 12) {:rate (/ (count (filter :y g)) (double (count g)))
                                                                       :base (/ (reduce + (map b g)) (count g))
                                                                       :candidate (/ (reduce + (map c g)) (count g))}])))))

(defn lo-above-0? [r k] (boolean (some-> (get-in r [k :lo]) pos?)))
(defn not-below-0? [r k] (boolean (some-> (get-in r [k :hi]) (>= 0.0))))
(defn gains-at? [r k n] (>= (count (filter #(some-> (get % k) pos?) (vals (:per-origin r)))) n))
(defn gains-at-two? [r k] (gains-at? r k 2))
(defn same-order? [r] (every? #(some-> (:auc %) Math/abs (< 1e-12)) (vals (:per-origin r))))
(defn calm-fa-check [r] (let [x (:calm-fa r)] (if (= :not-applicable x) x (boolean (some-> x (>= 0.0))))))
(defn passes? [checks] (every? #(or (true? %) (= :not-applicable %)) (vals checks)))
