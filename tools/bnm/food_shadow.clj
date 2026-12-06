(ns bnm.food-shadow
  "Food waves as a forward-only shadow (docs/CALIBRATION.md, registered 5
  December 2026; bnm-z62). On food price shocks' year country rows at the
  shadow's December origins, with the issued t192-rerank p as offset:
  F1 adds one log-odds shift per origin, d_t = b_oil oil12_t + b_fert
  fert12_t, fitted causally with no intercept, each origin's learning rows
  weighted to sum to one, and Gaussian priors (mean +0.10 and +0.15, sd
  0.25) on the gauges' standardized scale; F2 re-ranks the rows within the
  origin on food imports x fert12 and fuel imports x oil12
  (bnm.market-rerank/rerank, the origin's mean held), then adds F1's d_t.
  Gauges are standardized over the December origins they are observed at
  from `train-from` to t, a missing gauge reading 0; shares across food's
  countries observed at t, a missing share reading 0. Never scored on an
  origin before December 2026."
  (:require [augur.logit :as lgt]
            [augur.math :as m]
            [bnm.growth-shadow :as gs]
            [bnm.lattice-banking :as lb]
            [bnm.market-rerank :as mr]
            [bnm.stocks :as sk]
            [bnm.usability :as us]))

(def first-origin "December 2026, the first shadow origin." (+ (* 12 2026) 11))
(def train-from "December 1980, the first origin learned from." (+ (* 12 1980) 11))
(def priors "F1's registered priors, on the gauges' standardized scale."
  {:mean [0.10 0.15] :sd 0.25})
(def wave-rate "A wave origin's rate: 1.5 x food's 2003-2022 rate, 0.1630." (* 1.5 0.1630))

(def gauge-z
  "[oil12 fert12] at December origin t, each standardized over the December
  origins from `from` to t at which it is observed; nil when missing at t."
  gs/gauge-z)

(defn- clip [p] (min (max (double p) 1e-6) (- 1.0 1e-6)))

(defn- country-year? [{:keys [scale place origin]}]
  (and (= :year scale) (= 3 (count place)) (= 11 (mod (long origin) 12))))

(defn- standardize [vs]
  (let [xs (vals vs) n (count xs)]
    (when (> n 1)
      (let [mu (/ (reduce + xs) n) sd (Math/sqrt (/ (reduce + (map #(let [d (- % mu)] (* d d)) xs)) n))]
        (when (pos? sd) (update-vals vs #(/ (- % mu) sd)))))))

(defn readers
  "The registered reads from the slow series `db` (with bnm.named/load-food2's
  series merged in): 12-month changes in log Brent (stale 30) and in the log
  Pink Sheet fertiliser index (stale 4), and the food and fuel imports
  shares (stale 30)."
  [db]
  {:gauges (memoize (fn [t] [(some-> (db ["world" "energy/oil_brent"]) (sk/change t 12 {:stale 30}))
                             (some-> (db ["world" "pinksheet/fertiliser"]) (sk/change t 12 {:stale 4}))]))
   :imports (fn [u t] (some-> (db [u "food/imports_share"]) (sk/value t {:stale 30})))
   :fuel (fn [u t] (some-> (db [u "energy/fuel_imports_share"]) (sk/value t {:stale 30})))})

(defn- z-at [readers from] (memoize (fn [t] (mapv #(double (or % 0.0)) (gauge-z (:gauges readers) from t)))))

;; --- F1: the level ---

(defn level-rows
  "F1's learning rows at origin t: food's year country rows at December
  origins from `train-from` whose labels are known by t, x the standardized
  [oil12 fert12] at their origin, the issued log odds as offset, and weight
  1/n at an origin of n rows, so each origin counts once."
  [forecasts {:keys [learning readers train-from]} t]
  (let [z (z-at readers train-from)
        rows (for [{:keys [place origin p] :as r} forecasts
                   :when (and (country-year? r) (>= origin train-from) (< origin t))
                   :let [l (learning place origin)]
                   :when (and l (<= (:known-at l) t))]
               {:origin origin :place place :x (z origin) :y (:y l) :o (m/logit (clip p))})
        n (frequencies (map :origin rows))]
    (mapv #(assoc % :w (/ 1.0 (n (:origin %)))) rows)))

(defn level-fit
  "F1's two coefficients [b_oil b_fert]: no intercept; the posterior mode
  under the registered priors (the prior means with no rows)."
  ^doubles [rows]
  (let [{:keys [mean sd]} priors]
    (lgt/fit rows 2 {:prior (/ 1.0 (* sd sd)) :intercept false :raw #{0 1} :prior-mean mean})))

(defn- shifts
  "(fn [t]) F1's log-odds shift at origin t."
  [forecasts {:keys [readers train-from] :as opts}]
  (let [z (z-at readers train-from)]
    (memoize (fn [t] (let [b (level-fit (level-rows forecasts opts t)) [o f] (z t)]
                       (+ (* (aget b 0) o) (* (aget b 1) f)))))))

(defn- shifted [rows d from]
  (mapv (fn [{:keys [origin p] :as r}]
          (let [x (when (and (country-year? r) (>= origin from)) (double (d origin)))]
            ;; a zero shift leaves the row exactly as issued
            (if (and x (not (zero? x))) (assoc r :p (m/expit (+ (m/logit (clip p)) x))) r)))
        rows))

(defn f1
  "`forecasts` with food's year country rows at December origins from
  `from` shifted by F1's d_t; every other row as it was."
  [forecasts {:keys [from] :as opts}]
  (shifted (vec forecasts) (shifts forecasts opts) from))

;; --- F2: exposure ranking, then the level ---

(defn exposure-fn
  "(fn [place t]) [imports x fert12, fuel x oil12]: each share standardized
  across `units` observed at t (missing reads 0), times the standardized
  gauge."
  [readers units from]
  (let [z (z-at readers from)
        cross (memoize (fn [t] (let [s (fn [f] (or (standardize (into {} (keep #(when-let [v (f % t)] [% (double v)]) units))) {}))]
                                 {:imports (s (:imports readers)) :fuel (s (:fuel readers))})))]
    (fn [place t]
      (let [{:keys [imports fuel]} (cross t) [o f] (z t)]
        [(* (double (get imports place 0.0)) f) (* (double (get fuel place 0.0)) o)]))))

(defn f2-pre
  "F2 before the shift: the exposure rerank, the origin's mean p held."
  [forecasts {:keys [learning readers units from train-from]}]
  (mr/rerank forecasts {:learning learning :features (exposure-fn readers units train-from)
                        :from from :train-from train-from :prior 1.0}))

(defn f2
  "F2: the exposure rerank, then F1's own d_t (fitted on the base's offsets)."
  [forecasts {:keys [from] :as opts}]
  (shifted (f2-pre forecasts opts) (shifts forecasts opts) from))

(defn options
  "The registered options on food's catalogue `cat` and slow series `db`."
  [cat db]
  {:learning (mr/learning cat) :readers (readers db) :units (sort (keys (:onsets cat)))
   :from first-origin :train-from train-from})

(defn shadow-rows
  "The shadow's rows at December origin `t` (>= the first origin): every
  year country row issued at t, sorted by place, with the base's p (:base),
  F1's and F2's."
  [forecasts opts t]
  (when-not (and (>= t first-origin) (= 11 (mod t 12)))
    (throw (ex-info "bnm.food-shadow: the origin must be a December from 2026" {:t t})))
  (let [at? (fn [r] (and (country-year? r) (= t (:origin r))))
        base (sort-by :place (filter at? forecasts))
        by (fn [rs] (into {} (for [r rs :when (at? r)] [(:place r) (:p r)])))
        a (by (f1 forecasts opts)) b (by (f2 forecasts opts))]
    (when (empty? base) (throw (ex-info "bnm.food-shadow: no year country rows at the origin" {:t t})))
    (mapv (fn [{:keys [place p]}] {:place place :base p :F1 (a place) :F2 (b place)}) base)))

;; --- the prospective gate (registered; run only when the labels are known) ---

(defn require-known!
  "Throws unless lb/label-known-at on `cat` says every origin in `years`
  has its labels known by month `end`."
  [cat years end]
  (doseq [y years :let [t (+ (* 12 y) 11) k (lb/label-known-at cat (+ t 24))]]
    (when (> k end)
      (throw (ex-info (format "labels for December %d are known only from month %d (end %d)" y k end) {:year y :known k :end end})))))

(defn regimes
  "{year regime} for origins {t rate}: :wave at a rate of at least
  `wave-rate`, :post-wave the year after a wave that is not one, else
  :calm. `prior-rate` (fn [t]) gives the rate of the origin before the
  first."
  [rates prior-rate]
  (into (sorted-map)
        (for [[t r] rates
              :let [prev (if (contains? rates (- t 12)) (rates (- t 12)) (prior-rate t))]]
          [(quot t 12) (cond (>= r wave-rate) :wave
                             (and prev (>= prev wave-rate)) :post-wave
                             :else :calm)])))

(defn- ll [p y] (let [p (clip p)] (- (Math/log (if y p (- 1.0 p))))))
(defn- br [p y] (let [d (- (double p) (if y 1.0 0.0))] (* d d)))
(defn- auc-of [rows k] (us/pooled-auc (us/origin-pairs (map #(assoc % :year (:origin %)) rows) k) (distinct (map :origin rows))))
(defn- cost [rows k] (/ (+ (* 4.0 (count (filter #(and (:y %) (< (k %) 0.2)) rows)))
                           (count (filter #(and (not (:y %)) (>= (k %) 0.2)) rows)))
                        (count rows)))
(defn- rate [rows k pos?] (let [g (filter #(= pos? (boolean (:y %))) rows)]
                            (when (seq g) (/ (count (filter #(>= (k %) 0.2) g)) (double (count g))))))

(def ^:private stats
  "Each difference with positive better: AUC candidate - base; log score,
  Brier, alert cost and false-alarm rate base - candidate."
  {:auc (fn [rs c b] (let [x (auc-of rs c) y (auc-of rs b)] (when (and x y) (- x y))))
   :log (fn [rs c b] (/ (reduce + (map #(- (ll (b %) (:y %)) (ll (c %) (:y %))) rs)) (count rs)))
   :brier (fn [rs c b] (/ (reduce + (map #(- (br (b %) (:y %)) (br (c %) (:y %))) rs)) (count rs)))
   :cost (fn [rs c b] (- (cost rs b) (cost rs c)))
   :fa (fn [rs c b] (let [x (rate rs b false) y (rate rs c false)] (when (and x y) (- x y))))})

(defn- quantile [xs f] (let [v (vec (sort xs))] (when (seq v) (v (int (* f (dec (count v))))))))

(defn- country-draws [rows n seed]
  (let [by (group-by :place rows) ps (vec (sort (keys by))) k (count ps) g (m/rng seed)]
    (vec (repeatedly n (fn [] (vec (mapcat (fn [_] (by (ps (long (* k (m/next-double! g)))))) (range k))))))))

(defn- compare-on [rows draws c b]
  (into {} (for [[nm f] stats]
             (let [ds (keep #(f % c b) draws)]
               [nm {:diff (f rows c b) :lo (quantile ds 0.05) :hi (quantile ds 0.95)}]))))

(defn- origin-rates [rows] (into {} (for [[t g] (group-by :origin rows)] [t (/ (count (filter :y g)) (double (count g)))])))

(defn- judge
  "The registered checks of candidate `c` against `b`: (a) the pooled log
  gain's interval above 0; (a2) a log gain at two origins or more; (b) the
  base's within-origin AUC kept at every origin (F1 only); (c) the alert
  cost interval not wholly below 0; (d) calm origins' false-alarm rate not
  rising, :not-applicable with no calm origin."
  [rows draws c b reg {:keys [keep-order?]}]
  (let [r (compare-on rows draws c b)
        by-t (group-by :origin rows)
        per (into (sorted-map) (for [[t g] by-t] [(quot t 12) {:log ((:log stats) g c b) :auc ((:auc stats) g c b)}]))
        cell (fn [k] (let [g (filter #(= k (reg (quot (:origin %) 12))) rows)]
                       (if (empty? g) :not-applicable
                           {:auc ((:auc stats) g c b) :log ((:log stats) g c b) :cost ((:cost stats) g c b)
                            :origins (count (distinct (map :origin g)))})))
        calm (filter #(= :calm (reg (quot (:origin %) 12))) rows)
        checks (cond-> {:a (boolean (some-> (get-in r [:log :lo]) pos?))
                        :a2 (>= (count (filter #(some-> (:log %) pos?) (vals per))) 2)
                        :c (boolean (some-> (get-in r [:cost :hi]) (>= 0.0)))
                        :d (if (empty? calm) :not-applicable (boolean (some-> ((:fa stats) calm c b) (>= 0.0))))}
                 keep-order? (assoc :b (every? #(some-> (:auc %) Math/abs (< 1e-12)) (vals per))))]
    (assoc r :per-origin per :checks checks :pass (every? #(or (true? %) (= :not-applicable %)) (vals checks))
           :regimes {:wave (cell :wave) :post-wave (cell :post-wave) :calm (cell :calm)}
           :hit {:base (rate rows b true) :candidate (rate rows c true)}
           :fa-rate {:base (rate rows b false) :candidate (rate rows c false)}
           :mean-p (into (sorted-map) (for [[t g] by-t] [(quot t 12) {:rate (/ (count (filter :y g)) (double (count g)))
                                                                       :base (/ (reduce + (map b g)) (count g))
                                                                       :candidate (/ (reduce + (map c g)) (count g))}])))))

(defn gate
  "The registered gate on scored rows ({:origin :place :y :base :F1 :F2}).
  F1 against the base by (a), (a2), (b), (c), (d). F2 passes only if F1
  passes, F2 meets (a), (a2), (c), (d) against the base, F2 - F1's pooled
  within-origin AUC interval lies above 0 and its log gain's is not wholly
  below 0. Country-block bootstrap, the same draw across origins; 90%
  intervals conditional on these origins. `prior-rate` (fn [t]) the rate
  at the origin before the first, for the post-wave rule."
  [rows {:keys [draws seed prior-rate] :or {draws 2000 seed 1}}]
  (let [ds (country-draws rows draws seed)
        reg (regimes (origin-rates rows) prior-rate)
        f1 (judge rows ds :F1 :base reg {:keep-order? true})
        f2 (judge rows ds :F2 :base reg {})
        vs (compare-on rows ds :F2 :F1)]
    {:regimes reg
     :F1 f1
     :F2 {:alone f2 :vs-F1 vs
          :regimes (:regimes f2)
          :pass (boolean (and (:pass f1) (:pass f2)
                              (some-> (get-in vs [:auc :lo]) pos?)
                              (some-> (get-in vs [:log :hi]) (>= 0.0))))}}))
