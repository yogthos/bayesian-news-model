(ns bnm.aftermath
  "What a kind's past onsets do to its next one (reports/Crisis aftermath
  and trend reversal.md, rank 3; docs/CALIBRATION.md t133): onset
  kernels, summed over past onsets as a Hawkes process sums them, read by
  the year node as a gauge group of its own. A country's own onsets
  halving each year (fast) and every four (slow), each net of the
  countries' mean so a global wave is not read as the country's own; the
  world's fast mean; the other kinds' onsets, fast. Only onsets known at
  the origin, each kind after its catalogue's publication lag. The node
  fits the group with its other gauges, each averaged model with its own
  intercept, so whether a recent onset raises the next one's chance
  (relapse, the coup trap) or lowers it (a refractory spell) is the
  data's to say, kind by kind, and what the node already knows from its
  history gauges is not counted twice.

  t130-t132's layer, fit beside the node and added through :offset-add,
  is withdrawn (bnm.world-run/withdrawn-check)."
  (:require [bnm.year-gauges :as yg]))

(def ^:private fast-months 12.0)
(def ^:private slow-months 48.0)

(defn- kernel
  "Sum over the onsets at or before t of 2^(-(t - m)/h)."
  [ms t h]
  (reduce (fn [acc m] (if (<= m t) (+ acc (Math/pow 0.5 (/ (- t m) h))) acc)) 0.0 ms))

(defn known-row
  "(fn [unit origin]) -> [own fast - world fast, own slow - world slow,
  world fast, others fast] over the onsets known at the
  origin: an onset dated m is known at m plus its kind's publication lag
  (`lags`, {kind months}), the rule the year node's own history gauges
  read (docs/CALIBRATION.md t133)."
  ([onsets lags kind kinds countries]
   (known-row onsets lags kind kinds countries (fn [k u _] (get-in onsets [k u]))))
  ([onsets lags kind kinds countries listed]
   ;; `listed` (fn [kind unit t]): the onsets the catalogue showed at t, as
   ;; its editions listed them (bnm.lattice-banking/onsets-at; code review,
   ;; 2 December 2026); the final catalogue in the five-argument form
   (let [known (fn [k u t] (let [c (if (fn? lags) (lags k t) (- t (get lags k 0)))] (filter #(<= % c) (listed k u t))))
         others (remove #{kind} kinds)
         n (double (count countries))
         world (memoize (fn [t h] (/ (reduce + 0.0 (map #(kernel (known kind % t) t h) countries)) n)))]
     (fn [u t]
       (let [own (known kind u t)
             wf (world t fast-months)
             ws (world t slow-months)]
         [(- (kernel own t fast-months) wf)
          (- (kernel own t slow-months) ws)
          wf
          (reduce + 0.0 (map #(kernel (known % u t) t fast-months) others))])))))

(def added-names "The year gauges `with-gauges` adds." [:own-fast-net :own-slow-net :world-fast :others-fast])

(defn with-gauges
  "`sp` with `row`'s columns (`known-row`) after its year node's gauges, a
  gauge group of their own (:aftermath; bnm.year-gauges/with-group), so
  the node fits them with the rest (t133). `gauge-std` :stable or nil."
  [sp row gauge-std]
  (yg/with-group sp row (count added-names) :aftermath added-names gauge-std))
