(ns bnm.growth-shadow
  "Growth regimes as a forward-only shadow (docs/CALIBRATION.md, registered
  4 December 2026; bnm-dmp). Growth collapses' year country rows at the
  shadow's December origins re-ranked by bnm.market-rerank/rerank with the
  issued t192-rerank p as offset, the origin's mean p held. G1: the
  country's logged GDP per head (read 12 months back) and trade openness,
  each standardized across the catalogue's countries observed at t, a
  missing value reading 0. G2: G1 and each times the 12-month changes in the
  US Baa spread and the log VIX (bnm.named/leading), each gauge standardized
  over the December origins it is observed at from `train-from` to t, a
  missing gauge reading 0. Never scored on an origin before December 2026."
  (:require [augur.math :as m]
            [bnm.market-rerank :as mr]
            [bnm.named :as nm]
            [bnm.stocks :as sk]
            [bnm.usability :as us]))

(def variants "The registered term lists." {:G1 [:income :openness]
                                             :G2 [:income :openness :income-x-baa12 :income-x-vix12
                                                  :openness-x-baa12 :openness-x-vix12]})

(def first-origin "December 2026, the first shadow origin." (+ (* 12 2026) 11))
(def train-from "December 1980, the first origin learned from." (+ (* 12 1980) 11))

(defn- standardize
  "{k x} with each x as (x - mean) / population sd over the map; nil when
  fewer than two values or no spread."
  [vs]
  (let [xs (vals vs) n (count xs)]
    (when (> n 1)
      (let [mu (/ (reduce + xs) n) sd (Math/sqrt (/ (reduce + (map #(let [d (- % mu)] (* d d)) xs)) n))]
        (when (pos? sd) (update-vals vs #(/ (- % mu) sd)))))))

(defn gauge-z
  "[baa12 vix12] at December origin t, each standardized by its mean and
  population sd over the December origins from `from` to t it is observed
  at; nil for a gauge missing at t. `gauges` (fn [t]) gives the raw pair."
  [gauges from t]
  (let [ts (range from (inc t) 12)]
    (mapv (fn [j] (let [vs (into {} (keep #(when-let [v (nth (gauges %) j)] [% (double v)]) ts))]
                    (when (contains? vs t) (get (standardize vs) t))))
          [0 1])))

(defn feature-fn
  "(fn [place t]) the term vector of `variant` (:G1 or :G2). `readers`:
  {:income (fn [u t]) GDP per head as read at t, :openness (fn [u t]),
  :gauges (fn [t]) [baa12 vix12]}; `units` the catalogue's countries."
  [{:keys [income openness gauges]} units variant from]
  (let [cross (memoize (fn [t] (let [z (fn [f] (or (standardize (into {} (keep #(when-let [v (f % t)] [% (double v)]) units))) {}))]
                                 {:income (z (fn [u t] (when-let [v (income u t)] (when (pos? v) (Math/log v)))))
                                  :openness (z openness)})))
        gz (memoize (fn [t] (gauge-z gauges from t)))]
    (fn [place t]
      (let [{:keys [income openness]} (cross t)
            i (double (get income place 0.0)) o (double (get openness place 0.0))
            [b v] (mapv #(double (or % 0.0)) (gz t))]
        (case variant
          :G1 [i o]
          :G2 [i o (* i b) (* i v) (* o b) (* o v)])))))

(defn readers
  "The registered reads from the slow series `db`: GDP per head at t - 12
  and openness at t (stale 30), and nm/leading's :baa12 and :vix12."
  [db]
  (let [[lnames lrow] (nm/leading db)
        ix (zipmap lnames (range))]
    {:income (fn [u t] (some-> (db [u "economy/gdp_per_capita"]) (sk/value (- t 12) {:stale 30})))
     :openness (fn [u t] (some-> (db [u "trade/openness"]) (sk/value t {:stale 30})))
     :gauges (memoize (fn [t] (let [l (lrow "USA" t)] [(nth l (ix :baa12)) (nth l (ix :vix12))])))}))

(defn options
  "bnm.market-rerank/rerank's options for `variant` on growth collapses'
  catalogue `cat` and slow series `db`: from the first shadow origin,
  learning from December 1980."
  [cat db variant]
  {:learning (mr/learning cat)
   :features (feature-fn (readers db) (sort (keys (:onsets cat))) variant train-from)
   :from first-origin :train-from train-from :prior 1.0})

(defn shadow-rows
  "The shadow's rows at December origin `t` (>= the first origin): every
  year country row issued at t, sorted by place, with the base's p (:base)
  and each variant's ({variant rerank-options})."
  [forecasts opts-by-variant t]
  (when-not (and (>= t first-origin) (= 11 (mod t 12)))
    (throw (ex-info "bnm.growth-shadow: the origin must be a December from 2026" {:t t})))
  (let [at? (fn [{:keys [scale place origin]}] (and (= :year scale) (= 3 (count place)) (= t origin)))
        base (sort-by :place (filter at? forecasts))
        by-v (into {} (for [[v o] opts-by-variant]
                        [v (into {} (for [r (mr/rerank forecasts o) :when (at? r)] [(:place r) (:p r)]))]))]
    (when (empty? base) (throw (ex-info "bnm.growth-shadow: no year country rows at the origin" {:t t})))
    (mapv (fn [{:keys [place p]}] (into {:place place :base p} (for [[v m] by-v] [v (m place)]))) base)))

;; --- the prospective gate (registered; run only when the labels are known) ---

(defn- ll [p y] (let [p (min (max (double p) 1e-9) (- 1.0 1e-9))] (- (Math/log (if y p (- 1.0 p))))))

(defn- auc-of [rows k] (us/pooled-auc (us/origin-pairs (map #(assoc % :year (:origin %)) rows) k)
                                      (distinct (map :origin rows))))

(defn- cost [rows k] (/ (+ (* 4.0 (count (filter #(and (:y %) (< (k %) 0.2)) rows)))
                           (count (filter #(and (not (:y %)) (>= (k %) 0.2)) rows)))
                        (count rows)))

(defn- rate [rows k pos?] (let [g (filter #(= pos? (boolean (:y %))) rows)]
                            (when (seq g) (/ (count (filter #(>= (k %) 0.2) g)) (double (count g))))))

(def ^:private stats
  "Each difference with positive better: AUC candidate - base; log score,
  alert cost and false-alarm rate base - candidate."
  {:auc (fn [rs c b] (let [x (auc-of rs c) y (auc-of rs b)] (when (and x y) (- x y))))
   :log (fn [rs c b] (/ (reduce + (map #(- (ll (b %) (:y %)) (ll (c %) (:y %))) rs)) (count rs)))
   :cost (fn [rs c b] (- (cost rs b) (cost rs c)))
   :fa (fn [rs c b] (let [x (rate rs b false) y (rate rs c false)] (when (and x y) (- x y))))})

(defn- quantile [xs f] (let [v (vec (sort xs))] (when (seq v) (v (int (* f (dec (count v))))))))

(defn- country-draws
  "`n` country-block resamples of `rows`: each draw takes countries with
  replacement and every row of a drawn country, at all origins alike."
  [rows n seed]
  (let [by (group-by :place rows) ps (vec (sort (keys by))) k (count ps) g (m/rng seed)]
    (vec (repeatedly n (fn [] (vec (mapcat (fn [_] (by (ps (long (* k (m/next-double! g)))))) (range k))))))))

(defn- compare-on [rows draws c b]
  (into {} (for [[nm f] stats]
             (let [ds (keep #(f % c b) draws)]
               [nm {:diff (f rows c b) :lo (quantile ds 0.05) :hi (quantile ds 0.95)}]))))

(defn- judge
  "The registered checks (a) to (d) of candidate `c` against the base."
  [rows draws c]
  (let [r (compare-on rows draws c :base)
        per (into (sorted-map) (for [[t g] (group-by :origin rows)] [(quot t 12) ((:auc stats) g c :base)]))
        checks {:a (boolean (some-> (get-in r [:auc :lo]) pos?))
                :a2 (>= (count (filter #(and % (pos? %)) (vals per))) 2)
                :b (boolean (some-> (get-in r [:log :hi]) (>= 0.0)))
                :c (boolean (some-> (get-in r [:cost :hi]) (>= 0.0)))
                :d (boolean (some-> (get-in r [:fa :diff]) (>= 0.0)))}]
    (assoc r :per-origin per :checks checks :pass (every? true? (vals checks))
           :hit {:base (rate rows :base true) :candidate (rate rows c true)}
           :fa-rate {:base (rate rows :base false) :candidate (rate rows c false)})))

(defn gate
  "The registered gate on scored rows ({:origin :place :y :base :G1 :G2}):
  G1 against the base by (a) to (d); G2 alone by the same, and passing only
  if G1 passes and G2 - G1's pooled AUC interval lies above 0. Country-block
  bootstrap, the same draw across origins; the intervals (90%) are
  conditional on these origins."
  [rows {:keys [draws seed] :or {draws 2000 seed 1}}]
  (let [ds (country-draws rows draws seed)
        g1 (judge rows ds :G1)
        g2 (judge rows ds :G2)
        vs (:auc (compare-on rows ds :G2 :G1))]
    {:G1 g1
     :G2 {:alone g2 :vs-G1 vs
          :pass (boolean (and (:pass g1) (:pass g2) (some-> (:lo vs) pos?)))}}))
