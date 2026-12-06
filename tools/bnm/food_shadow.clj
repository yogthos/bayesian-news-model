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
  (:require [bnm.forward-shadow :as fw]
            [bnm.market-rerank :as mr]
            [bnm.stocks :as sk]))

(def first-origin "December 2026, the first shadow origin." fw/first-origin)
(def train-from "December 1980, the first origin learned from." fw/train-from)
(def priors "F1's registered priors, on the gauges' standardized scale."
  {:mean [0.10 0.15] :sd 0.25})
(def wave-rate "A wave origin's rate: 1.5 x food's 2003-2022 rate, 0.1630." (* 1.5 0.1630))

(def gauge-z
  "[oil12 fert12] at December origin t, each standardized over the December
  origins from `from` to t at which it is observed; nil when missing at t."
  fw/gauge-z)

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

(defn- level-opts [{:keys [readers train-from] :as opts}] (assoc opts :level-x (z-at readers train-from)))

;; --- F1: the level ---

(defn level-rows
  "F1's learning rows at origin t: food's year country rows at December
  origins from `train-from` whose labels are known by t, x the standardized
  [oil12 fert12] at their origin, the issued log odds as offset, and weight
  1/n at an origin of n rows, so each origin counts once."
  [forecasts opts t]
  (fw/level-rows forecasts (level-opts opts) t))

(defn level-fit
  "F1's two coefficients [b_oil b_fert]: no intercept; the posterior mode
  under the registered priors (the prior means with no rows)."
  ^doubles [rows]
  (fw/level-fit rows priors))

(defn- shifts [forecasts opts] (fw/shifts forecasts (level-opts opts) priors))

(defn f1
  "`forecasts` with food's year country rows at December origins from
  `from` shifted by F1's d_t; every other row as it was."
  [forecasts {:keys [from] :as opts}]
  (fw/shifted (vec forecasts) (shifts forecasts opts) from))

;; --- F2: exposure ranking, then the level ---

(defn exposure-fn
  "(fn [place t]) [imports x fert12, fuel x oil12]: each share standardized
  across `units` observed at t (missing reads 0), times the standardized
  gauge."
  [readers units from]
  (let [z (z-at readers from)
        cross (memoize (fn [t] {:imports (fw/cross-z (:imports readers) units t) :fuel (fw/cross-z (:fuel readers) units t)}))]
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
  (fw/shifted (f2-pre forecasts opts) (shifts forecasts opts) from))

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
  (fw/shadow-rows forecasts {:F1 (f1 forecasts opts) :F2 (f2 forecasts opts)} t))

;; --- the prospective gate (registered; run only when the labels are known) ---

(def require-known! "Throws unless every origin's labels are known by `end`." fw/require-known!)

(defn regimes
  "{year regime} for origins {t rate} at food's wave rate."
  [rates prior-rate]
  (fw/regimes rates prior-rate wave-rate))

(defn gate
  "The registered gate on scored rows ({:origin :place :y :base :F1 :F2}).
  F1 against the base: (a) the pooled log gain's interval above 0, (a2) a
  log gain at two origins or more, (b) the base's within-origin AUC kept
  at every origin, (c) the alert cost interval not wholly below 0, (d)
  calm origins' false-alarm rate not rising (:not-applicable with no calm
  origin). F2 passes only if F1 passes, F2 meets (a), (a2), (c), (d)
  against the base, F2 - F1's pooled within-origin AUC interval lies above
  0 and its log gain's is not wholly below 0. Country-block bootstrap, the
  same draw across origins; 90% intervals conditional on these origins.
  `prior-rate` (fn [t]) the rate at the origin before the first."
  [rows {:keys [draws seed prior-rate] :or {draws 2000 seed 1}}]
  (let [ds (fw/country-draws rows draws seed)
        reg (regimes (fw/origin-rates rows) prior-rate)
        level-checks (fn [r] {:a (fw/lo-above-0? r :log) :a2 (fw/gains-at-two? r :log)
                              :c (fw/not-below-0? r :cost) :d (fw/calm-fa-check r)})
        f1 (let [r (fw/report rows ds :F1 :base reg) ch (assoc (level-checks r) :b (fw/same-order? r))]
             (assoc r :checks ch :pass (fw/passes? ch)))
        f2 (let [r (fw/report rows ds :F2 :base reg) ch (level-checks r)]
             (assoc r :checks ch :pass (fw/passes? ch)))
        vs (fw/compare-on rows ds :F2 :F1)]
    {:regimes reg
     :F1 f1
     :F2 {:alone f2 :vs-F1 vs
          :regimes (:regimes f2)
          :pass (boolean (and (:pass f1) (:pass f2) (fw/lo-above-0? vs :auc) (fw/not-below-0? vs :log)))}}))
