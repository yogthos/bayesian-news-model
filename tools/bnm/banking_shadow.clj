(ns bnm.banking-shadow
  "Banking crises' commodity exposure as a forward-only shadow
  (docs/CALIBRATION.md, registered 6 December 2026; bnm-dpw). On banking
  crises' year country rows at the shadow's December origins (December
  2026 to 2030), with the issued t192-rerank p as offset and no span, both
  variants re-rank the rows within the origin (bnm.market-rerank/rerank,
  the origin's mean held). B1 reads exposure, the 24-month volatility of
  the country's log commodity terms of trade times the primary share of
  output (bnm.named/primary-share), standardized across the catalogue's
  countries observed at t, a missing value reading 0. B2 adds exposure
  times bust24, minus the 24-month change in the log IMF all-commodities
  index, standardized over the December origins it is observed at to t.
  Eberhardt & Presbitero 2021. Never scored on an origin before December
  2026."
  (:require [bnm.forward-shadow :as fw]
            [bnm.market-rerank :as mr]
            [bnm.named :as nm]
            [bnm.signals :as sg]
            [bnm.stocks :as sk]))

(def first-origin "December 2026, the first shadow origin." fw/first-origin)
(def train-from "December 1980, the first origin learned from." fw/train-from)
(def last-origin "December 2030, the last of the five origins." (+ (* 12 2030) 11))
(def wave-rate "A wave origin's rate: 1.5 x banking's audit rate, 0.0315." (* 1.5 0.0315))

(defn vol24
  "The population sd of the monthly changes in `s` (logs) over the 24
  months to the latest month published at t (stale 9): the changes between
  successive months both present, at least 18 of them, else nil."
  [s t]
  (let [known (sk/known s t)]
    (when-let [[l] (peek known)]
      (when (or sk/*keep-stale* (<= (- t l) 9))
        (let [by (into {} (filter #(> (first %) (- l 25))) known)
              ds (keep #(when-let [a (by %)] (when-let [b (by (dec %))] (- a b))) (range (- l 23) (inc l)))
              n (count ds)]
          (when (>= n 18)
            (let [mu (/ (reduce + ds) n)]
              (Math/sqrt (/ (reduce + (map #(let [d (- % mu)] (* d d)) ds)) n)))))))))

(defn readers
  "The registered reads from the slow series `db`: vol24 of
  trade/commodity_tot, the primary share as bnm.named reads it, and
  [bust24] from the world commodities/all_index (stale 3)."
  [db]
  {:vol (fn [u t] (some-> (db [u "trade/commodity_tot"]) (vol24 t)))
   :primary (fn [u t] (sg/eval-signal db nm/primary-share u t))
   :bust (memoize (fn [t] [(some-> (db ["world" "commodities/all_index"]) (sk/change t 24 {:stale 3}) -)]))})

(defn exposure
  "vol24 x primary for `u` at t; nil when either is missing."
  [{:keys [vol primary]} u t]
  (when-let [v (vol u t)] (when-let [p (primary u t)] (* (double v) (double p)))))

(defn feature-fn
  "(fn [place t]) the variant's terms: :B1 [exposure], :B2 [exposure,
  exposure x bust24], exposure standardized across `units` observed at t
  (missing reads 0) and bust24 over the December origins from `from` to t
  (missing reads 0)."
  [readers units variant from]
  (let [cross (memoize (fn [t] (fw/cross-z #(exposure readers %1 %2) units t)))
        gz (memoize (fn [t] (double (or (first (fw/gauge-z (:bust readers) from t)) 0.0))))]
    (fn [place t]
      (let [e (double (get (cross t) place 0.0))]
        (case variant
          :B1 [e]
          :B2 [e (* e (gz t))])))))

(defn- rerank [forecasts {:keys [learning readers units from train-from]} variant]
  (mr/rerank forecasts {:learning learning :features (feature-fn readers units variant train-from)
                        :from from :train-from train-from :prior 1.0}))

(defn b1 "B1: the exposure rerank, the origin's mean p held." [forecasts opts] (rerank forecasts opts :B1))
(defn b2 "B2: exposure and exposure x bust24, the origin's mean p held." [forecasts opts] (rerank forecasts opts :B2))

(defn options
  "The registered options on banking's catalogue `cat` (the base run's, no
  span added) and slow series `db`."
  [cat db]
  {:learning (mr/learning cat) :readers (readers db) :units (sort (keys (:onsets cat)))
   :from first-origin :train-from train-from})

(defn shadow-rows
  "The shadow's rows at December origin `t` (2026 to 2030): base, B1 and B2
  p by place."
  [forecasts opts t]
  (when (> t last-origin)
    (throw (ex-info "bnm.banking-shadow: the last origin is December 2030" {:t t})))
  (fw/shadow-rows forecasts {:B1 (b1 forecasts opts) :B2 (b2 forecasts opts)} t))

;; --- the prospective gate (registered; run only when the labels are known) ---

(def require-known! "Throws unless every origin's labels are known by `end`." fw/require-known!)

(defn regimes "{year regime} at banking's wave rate." [rates prior-rate] (fw/regimes rates prior-rate wave-rate))

(defn- checks [r]
  {:a (fw/lo-above-0? r :auc) :a2 (fw/gains-at? r :auc 3) :b (fw/not-below-0? r :log)
   :c (fw/not-below-0? r :cost) :d (fw/calm-fa-check r)})

(defn gate
  "The registered gate on scored rows ({:origin :place :y :base :B1 :B2}),
  five origins. B1 against the base: (a) the pooled within-origin AUC
  change's interval above 0, (a2) an AUC gain at three origins or more,
  (b) the log change not wholly below 0, (c) the alert cost change over all
  rows not wholly below 0, (d) the false-alarm rate on calm origins not
  rising (:not-applicable without one). B2 passes only if B1 passes, B2
  meets (a)-(d) against the base, and B2 - B1's pooled within-origin AUC
  change has its interval above 0. Country-block bootstrap, the same draw
  across origins; 90% intervals conditional on these origins.
  `prior-rate` (fn [t]) the rate before the first origin."
  [rows {:keys [draws seed prior-rate] :or {draws 2000 seed 1}}]
  (let [ds (fw/country-draws rows draws seed)
        reg (regimes (fw/origin-rates rows) prior-rate)
        a (fw/report rows ds :B1 :base reg)
        ca (checks a)
        b1r (assoc a :checks ca :pass (fw/passes? ca))
        vb (fw/report rows ds :B2 :base reg)
        vs (fw/report rows ds :B2 :B1 reg)
        cb (assoc (checks vb) :b1 (:pass b1r) :vs-B1 (fw/lo-above-0? vs :auc))]
    {:regimes reg
     :B1 b1r
     :B2 (assoc vb :vs-B1 vs :checks cb :pass (fw/passes? cb))}))
