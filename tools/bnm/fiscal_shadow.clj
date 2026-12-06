(ns bnm.fiscal-shadow
  "Fiscal consolidations as a forward-only shadow (docs/CALIBRATION.md,
  registered 5 December 2026; bnm-rjz). On fiscal consolidations' year
  country rows at the shadow's December origins, with the issued
  t192-rerank p as offset: S1 re-ranks the rows within the origin
  (bnm.market-rerank/rerank, the origin's mean held) on the 24-month
  changes in general government expenditure and in the balance, % of GDP
  (GMD, read at availability, stale 30), each standardized across the
  catalogue's countries observed at t, a missing value reading 0. S2 adds
  to S1 one log-odds shift per origin, b u_t, u_t the median raw 24-month
  expenditure change across the countries observed at t, standardized over
  the December origins it is observed at from `train-from` to t; fitted
  causally with no intercept, each origin's learning rows weighted to sum
  to one, prior N(+0.10, 0.25^2) (a weak design prior). Never scored on an
  origin before December 2026."
  (:require [bnm.forward-shadow :as fw]
            [bnm.market-rerank :as mr]
            [bnm.stocks :as sk]))

(def first-origin "December 2026, the first shadow origin." fw/first-origin)
(def train-from "December 1980, the first origin learned from." fw/train-from)
(def priors "S2's registered prior, on u's standardized scale." {:mean [0.10] :sd 0.25})
(def wave-rate "A wave origin's rate: 1.5 x fiscal's 2003-2022 rate, 0.2378." (* 1.5 0.2378))

(defn readers
  "The registered reads from the fiscal series `db` (data/derived/
  fiscal-series.tsv): 24-month changes in expenditure and the balance, % of
  GDP, at availability, stale 30."
  [db]
  {:exp (fn [u t] (some-> (db [u "fiscal/expenditure_gdp"]) (sk/change t 24 {:stale 30})))
   :bal (fn [u t] (some-> (db [u "fiscal/balance_gdp"]) (sk/change t 24 {:stale 30})))})

(defn feature-fn
  "(fn [place t]) S1's [exp24 bal24], each standardized across `units`
  observed at t (missing reads 0)."
  [readers units]
  (let [cross (memoize (fn [t] {:exp (fw/cross-z (:exp readers) units t) :bal (fw/cross-z (:bal readers) units t)}))]
    (fn [place t]
      (let [{:keys [exp bal]} (cross t)]
        [(double (get exp place 0.0)) (double (get bal place 0.0))]))))

(defn level-input
  "(fn [t]) [u_t]: the median raw exp24 across `units` observed at t; nil
  with none observed."
  [readers units]
  (memoize (fn [t] (let [v (vec (sort (keep #((:exp readers) % t) units))) n (count v)]
                     [(when (pos? n) (if (odd? n) (v (quot n 2)) (/ (+ (v (dec (quot n 2))) (v (quot n 2))) 2.0)))]))))

(defn level-x
  "(fn [t]) [u_t standardized over the December origins from `from` to t at
  which it is observed], 0 when missing."
  [readers units from]
  (let [u (level-input readers units)]
    (memoize (fn [t] (mapv #(double (or % 0.0)) (fw/gauge-z u from t))))))

(defn- level-opts [{:keys [readers units train-from] :as opts}] (assoc opts :level-x (level-x readers units train-from)))

(defn level-rows
  "S2's learning rows at origin t (bnm.forward-shadow/level-rows)."
  [forecasts opts t]
  (fw/level-rows forecasts (level-opts opts) t))

(defn level-fit
  "S2's one coefficient: no intercept; +0.10 with no rows."
  ^doubles [rows]
  (fw/level-fit rows priors))

(defn s1
  "S1: the reversal rerank, the origin's mean p held."
  [forecasts {:keys [learning readers units from train-from]}]
  (mr/rerank forecasts {:learning learning :features (feature-fn readers units)
                        :from from :train-from train-from :prior 1.0}))

(defn s2
  "S2: S1, then the level's shift (fitted on the base's offsets)."
  [forecasts {:keys [from] :as opts}]
  (fw/shifted (s1 forecasts opts) (fw/shifts forecasts (level-opts opts) priors) from))

(defn options
  "The registered options on fiscal's catalogue `cat` and fiscal series `db`."
  [cat db]
  {:learning (mr/learning cat) :readers (readers db) :units (sort (keys (:onsets cat)))
   :from first-origin :train-from train-from})

(defn shadow-rows
  "The shadow's rows at December origin `t`: base, S1 and S2 p by place."
  [forecasts opts t]
  (fw/shadow-rows forecasts {:S1 (s1 forecasts opts) :S2 (s2 forecasts opts)} t))

;; --- the prospective gate (registered; run only when the labels are known) ---

(def require-known! "Throws unless every origin's labels are known by `end`." fw/require-known!)

(defn regimes "{year regime} at fiscal's wave rate." [rates prior-rate] (fw/regimes rates prior-rate wave-rate))

(defn gate
  "The registered gate on scored rows ({:origin :place :y :base :S1 :S2}).
  S1 against the base: (a) the pooled within-origin AUC change's interval
  above 0, (a2) an AUC gain at two origins or more, (b) the log change not
  wholly below 0, (c) the alert cost change not wholly below 0, (d) the
  false-alarm rate not rising. S2 passes only if S1 passes, S2 - S1's
  pooled log gain lies above 0 with a gain at two origins or more, S2 keeps
  S1's within-origin AUC at every origin, and S2 against the base meets
  (c) and (d) on calm origins (:not-applicable without one). Country-block
  bootstrap, the same draw across origins; 90% intervals conditional on
  these origins. `prior-rate` (fn [t]) the rate before the first origin."
  [rows {:keys [draws seed prior-rate] :or {draws 2000 seed 1}}]
  (let [ds (fw/country-draws rows draws seed)
        reg (regimes (fw/origin-rates rows) prior-rate)
        a (fw/report rows ds :S1 :base reg)
        ca {:a (fw/lo-above-0? a :auc) :a2 (fw/gains-at-two? a :auc) :b (fw/not-below-0? a :log)
            :c (fw/not-below-0? a :cost) :d (boolean (some-> (get-in a [:fa :diff]) (>= 0.0)))}
        s1 (assoc a :checks ca :pass (fw/passes? ca))
        vs (fw/report rows ds :S2 :S1 reg)
        vb (fw/report rows ds :S2 :base reg)
        cb {:s1 (:pass s1) :log (fw/lo-above-0? vs :log) :log2 (fw/gains-at-two? vs :log) :same-order (fw/same-order? vs)
            :c (fw/not-below-0? vb :cost) :d (fw/calm-fa-check vb)}]
    {:regimes reg
     :S1 s1
     :S2 (assoc vb :vs-S1 vs :checks cb :pass (fw/passes? cb))}))
