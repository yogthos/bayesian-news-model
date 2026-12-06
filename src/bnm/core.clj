(ns bnm.core
  "The library's surface, for a host like newsroom.

    (def m (or (bnm/load store) (bnm/create)))   ; store: a bnm.store/ModelStore
    (def m (bnm/add-events m \"newsroom\" events)) ; any time, in any amounts
    (def m (bnm/save! store m))                  ; writes only what changed
    (bnm/outlook m {:horizon 13})                ; what is likely next
    (bnm/drivers store \"UKR:OPP\" :protest)       ; one node, read from the store

  Events are normalized maps (see `bnm.events`):
    {:date \"20261014\" :a1 \"ISR\" :s1 \"MIL\" :a2 \"LBN\" :s2 \"REB\" :adm \"LBN.06\"
     :type :assault :mode :did :n 1}
  with places as ISO alpha-3 codes, sectors from `bnm.geo/sectors` and
  provinces as `bnm.geo` province ids (both optional). `bnm.extract` builds the
  LLM prompt that codes articles into this shape.

  The model learns in weekly bins. Events are buffered until their bin is
  over (a later bin's events arrive), then learned from; so a bin's data can
  trickle in over its week. Events older than the last learned bin are
  dropped: the model has moved on.

  The structure (which dyads have leaves of their own, who neighbours whom)
  is rebuilt from recent volumes by `restructure`; call it now and then (say
  monthly), or let `add-events` do it every `:restructure-every` bins."
  (:refer-clojure :exclude [load])
  (:require [augur.calibrate :as pcal]
            [bnm.calibrate :as cal]
            [bnm.events :as ev]
            [bnm.eval :as eval]
            [bnm.geo :as geo]
            [augur.math :as math]
            [bnm.model :as model]
            [bnm.ontology :as ont]
            [bnm.series :as series]
            [bnm.store :as store]
            [bnm.structure :as structure]
            [bnm.time :as t]
            [bnm.track :as track]
            [clojure.string :as str]))

(defn create
  "An empty model. `config` overrides `bnm.model/defaults`, plus
  :structure-opts for `bnm.structure/build` and :restructure-every (bins)."
  ([] (create {}))
  ([config]
   (-> (model/create (structure/build (structure/volumes) (:structure-opts config {})) config)
       (assoc :pending {})
       series/with-routes)))

(defn- bin-days [m] (get-in m [:config :bin-days]))

(defn restructure
  "Rebuilds the structure from recent volumes, keeping what was learned."
  [m]
  (-> (model/restructure m (structure/build (series/volumes m)
                                            (get-in m [:config :structure-opts] {})))
      (assoc :pending (:pending m) :track (:track m))
      series/with-routes))

(defn- scale-records [recs k]
  (mapv (fn [r] (assoc r 6 (* k (double (nth r 6))))) recs))

(defn- covered
  "A bin's input `by-source` read through the days each source covered,
  `coverage` {source #{day}}: a source covering every day as it is, one
  covering fewer than `min-days` absent, and one between with its counts
  scaled up by the days it missed. A source with no coverage given is
  taken to cover every day."
  [by-source coverage bin-days min-days]
  (reduce-kv (fn [acc source days]
               (let [n (count days)]
                 (cond (>= n bin-days) acc
                       (< n min-days) (dissoc acc source)
                       (contains? acc source) (update acc source scale-records (/ (double bin-days) n))
                       :else acc)))
             by-source (or coverage {})))

(defn- learn-bin [m b]
  (let [raw (get-in m [:pending b] {})
        by-source (covered (dissoc raw :coverage) (:coverage raw) (bin-days m)
                           (get-in m [:config :min-coverage-days] 3))
        [m obs] (series/observe-bin! m b by-source)
        m (-> m (update :pending dissoc b) (track/observe b obs))
        every (get-in m [:config :restructure-every] 4)]
    (if (and (pos? every) (zero? (mod (inc (get-in m [:stats :bins])) every)))
      (restructure m)
      m)))

(declare outlook register period-eve?)

(defn- forecast-on-eve
  "On a period's eve, the model keeping its outlook for the period to score
  when it is over (`bnm.track`), so live use goes on recalibrating it as
  training did; otherwise the model as it was."
  [m]
  (if (period-eve? m)
    ;; every node and channel, quiet ones too, as the backtest scores them
    (register m (outlook m {:horizon (track/period-bins m)
                            :sims (get-in m [:config :register-sims] 100)
                            :seed (:bin m)
                            :min-rate 0.0}))
    m))

(defn- advance
  "Learns every complete bin before `b`, empty ones included, forecasting
  each period on its eve as it passes it."
  [m b]
  (let [start (if (:bin m)
                (inc (:bin m))
                (or (some-> (:pending m) keys seq (->> (apply min))) b))]
    (reduce (fn [m bin] (forecast-on-eve (learn-bin m bin))) m (range start b))))

(defn add-events
  "Adds a batch of normalized events from `source`. Returns the model."
  [m source events]
  (let [bd (bin-days m)
        last-bin (:bin m)
        sector #(when (contains? geo/sectors %) %)
        m (reduce (fn [m {:keys [date a1 s1 a2 s2 adm n] :as e}]
                    (let [b (t/bin-of (t/day date) bd)
                          c (ev/channel e)]
                      (if (or (nil? c) (nil? a1) (and last-bin (<= b last-bin)))
                        m
                        (update-in (cond-> m
                                     ;; an event of a day the week's coverage leaves out:
                                     ;; the week is read as it was before coverage
                                     (when-let [cov (get-in m [:pending b :coverage source])]
                                       (not (contains? cov date)))
                                     (update-in [:pending b :coverage] dissoc source))
                                   [:pending b source] (fnil conj [])
                                   [a1 (sector s1) a2 (sector s2)
                                    (when (and adm (geo/province? adm)) adm)
                                    c (double (or n 1))]))))
                  m events)
        newest (some->> (keys (:pending m)) seq (apply max))]
    (if newest (advance m newest) m)))

(defn add-coverage
  "Records that `source` covered `days` (yyyymmdd): a live source that reads
  only some days of a week has its week's counts read per covered day, and
  is absent from a week it covered on fewer than :min-coverage-days (3 by
  default). A covered day moves time on as an event does, so event-free
  covered weeks close the ones before. Give a day's coverage before its
  events: a week already holding the source's events with no coverage
  (read before coverage was kept) keeps the legacy reading, and so does a
  covered week that is given an event of a day it doesn't cover. Days in
  a bin already learned are ignored, like late events, and recording a
  day twice is recording it once. Returns the model."
  [m source days]
  (let [bd (bin-days m)
        last-bin (:bin m)
        m (reduce (fn [m d]
                    (let [b (t/bin-of (t/day d) bd)
                          legacy? (and (seq (get-in m [:pending b source]))
                                       (nil? (get-in m [:pending b :coverage source])))]
                      (if (or (and last-bin (<= b last-bin)) legacy?)
                        m
                        (update-in m [:pending b :coverage source] (fnil conj (sorted-set)) d))))
                  m days)
        newest (some->> (keys (:pending m)) seq (apply max))]
    (if newest (advance m newest) m)))

(defn flush-bins
  "Learns from every buffered bin, including the newest, incomplete one.
  For backfills that end on a bin boundary; live, prefer to let bins close."
  [m]
  (if-let [newest (some->> (keys (:pending m)) seq (apply max))]
    (advance m (inc newest))
    m))

;; --- what the model expects ---------------------------------------------------------------

(defn label
  "A readable name for node `id`: \"Ukraine\", \"Ukraine: opposition\",
  \"Ukraine: Kyiv City\", or the id itself."
  [id]
  (cond (geo/country? id) (geo/country-name id)
        (geo/actor? id) (str (geo/country-name (geo/country-of id)) ": "
                             (first (str/split (geo/sectors (subs id 4)) #":")))
        (geo/province? id) (str (geo/country-name (geo/country-of id)) ": "
                                (or (geo/province-name id) (subs id 4)))
        :else id))

(defn outlook
  "A forecast summarized for reading: for each node and channel the expected
  total over the horizon, its 80% range, and the probability of escalating
  (see `bnm.eval/escalated?`) from :last, the last period's total, or the
  node's typical total over the horizon (:recent) when it has no history.
  The probability is given raw (:p-escalate) and calibrated by the model's
  record (:p-cal), beside the benchmarks a backtest scores it against: the
  climatology of its kind, channel and :stratum (:p-clim), and its own
  history of escalating (:p-hist). Each row has the :bin it was made after
  and its :horizon; one made for a whole period can be kept to be scored
  once the period is over (see `register`).
  Options: :horizon (bins, default 13: a quarter), :sims, :seed, :levels
  (level names, default everything above the leaves), :min-rate (skip
  quieter nodes)."
  [m {:keys [horizon sims seed levels min-rate]
      :or {horizon 13 sims 50 seed 1 levels #{:local :country :subregion :region :world}
           min-rate 0.5}}]
  (let [fc (model/forecast m {:horizon horizon :sims sims :seed seed})
        nodes (:nodes m)
        tr (:track m)]
    (vec
     (for [[i id] (map-indexed vector (:ids fc))
           :let [node (nodes i)]
           :when (levels (geo/level-names (:level node)))
           [c ch] (map-indexed vector ont/channels)
           :let [recent (* horizon (aget ^doubles (:ybar node) c))
                 raw (double-array (for [s (range sims)] (model/total fc i s c)))
                 _ (java.util.Arrays/sort raw)
                 {:keys [last stratum p-clim p-hist]} (track/baseline tr id c horizon recent)
                 xs (vec (cal/widen-by (get-in m [:config :spread-mode]) (:spread m) [(geo/kind id) ch stratum] raw))
                 mean (/ (reduce + xs) sims)]
           :when (>= (max recent mean) min-rate)
           :let [p (eval/escalation-p (double-array xs) last horizon)]]
       {:node id
        :name (label id)
        :kind (geo/kind id)
        :level (geo/level-names (:level node))
        :channel ch
        :recent recent
        :last last
        :expected mean
        ;; the quantiles as the backtest takes them (bnm.eval/rows), which
        ;; the ranges' calibration learns from
        :low (math/quantile (double-array xs) 0.1)
        :median (math/quantile (double-array xs) 0.5)
        :high (math/quantile (double-array xs) 0.9)
        :stratum stratum
        :p-escalate p
        :sims sims
        :p-cal (pcal/calibrate (:calibration m) [ch stratum] p cal/probability)
        :p-clim p-clim
        :p-hist p-hist
        :bin (:bin m)
        :horizon horizon}))))

(defn register
  "The model keeping `outlook` as the forecast of the period it covers, to
  score it once the period is over, when it covers exactly one: made on the
  period's eve for :period-bins bins (a quarter by default). Otherwise the
  model as it was. See `bnm.track`."
  [m outlook]
  (track/register m outlook))

(defn period-eve?
  "Whether the model's last learned bin is the eve of a period, when an
  outlook for :period-bins bins covers the next period exactly, and none has
  been registered for it yet."
  [m]
  (boolean (when-let [b (:bin m)]
             (and (zero? (mod (inc b) (track/period-bins m)))
                  (not (track/registered? m b))))))

(defn record
  "How the model's registered forecasts have scored once their periods were
  over, by node kind and channel, pooled over the last periods: the Brier
  scores of its raw (:brier-model) and calibrated (:brier-cal)
  probabilities beside the climatology's (:brier-clim) and each node's
  history's (:brier-hist), with how many forecasts and escalations they
  cover."
  [m]
  (track/record m))

(defn risks
  "The outlook's `n` likeliest escalations in `channel` (default violence),
  by calibrated probability."
  [outlook & {:keys [channel n] :or {channel :violence n 20}}]
  (->> outlook
       (filter #(= channel (:channel %)))
       (sort-by #(- (or (:p-cal %) (:p-escalate %))))
       (take n)
       vec))

(defn connections
  "What drives node `id`'s activity in `channel`: the strongest sources and
  the share of its typical rate each accounts for."
  [m id channel & {:keys [n] :or {n 10}}]
  (vec (take n (model/connections m id (ont/channel-index channel)))))

;; --- persistence --------------------------------------------------------------------------

(defn load
  "The model kept in `store` (a `bnm.store/ModelStore`), or nil when it is
  empty. Buffered events come back with it."
  [store]
  (some-> (store/load-model store) series/with-routes))

(defn save!
  "Saves `m` to `store` and returns it marked saved. Cheap between closed
  bins (only the buffered events are written); after a bin closes, every
  node is."
  [store m]
  (store/save-model! store m))

(defn drivers
  "What drives node `id`'s activity in `channel`, read from `store` without
  loading the model: the strongest sources and the share of its typical rate
  each accounts for."
  [store id channel & {:keys [n] :or {n 10}}]
  (vec (take n (store/node-drivers store id (ont/channel-index channel)))))
