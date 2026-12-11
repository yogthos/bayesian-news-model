(ns bnm.world
  "The world model as a library (docs/LIBRARY.md): the base's 13 kinds,
  kept on disk by bnm.world-store, stepped one kind at a time and made
  current only when every kind has reached the month, from the same world,
  built alike.

    (fingerprint)                  what a step is built from: code, toolchain, inputs, command
    (step-kind! root t kind)       KIND's state before month T, from the current world
    (commit! root t)               the world before T, once every kind has stepped
    (forecast root kind)           KIND's latest forecasts, from the committed state alone
    (migrate-kind! root kind)      KIND replayed from 1870 to the current month, under this build
    (commit-migration! root reason)  the replayed world, current, recording what it replaced

  A step refuses a current world built from another fingerprint: moving a
  world to new code, inputs or toolchain is a migration. Migration here is
  a replay from 1870, the baseline rebuild; carrying a live state forward
  onto new vintages is a different operation, not this one."
  (:require [bnm.base :as base]
            [bnm.build-info :as bi]
            [bnm.kinds :as kinds]
            [bnm.lattice :as lt]
            [bnm.market-rerank :as mr]
            [bnm.named :as nm]
            [bnm.recalibrate-intercept :as ri]
            [bnm.slow-train :as st]
            [bnm.snapshot :as snap]
            [bnm.world-run :as wr]
            [bnm.world-store :as ws]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def ^:dynamic *base*
  "The base a world is built on: :t192 (t192-rerank's, the default) or :open
  (bnm.base's open base, selected only explicitly: world-step --base open)."
  :t192)

(defn- command-of [b]
  (case b
    :t192 (base/command "world" 24311)
    :open (base/open-command "world" 24311)))

(defn all-kinds []
  (case *base*
    :t192 (sort (keys kinds/tiers))
    :open (sort (remove base/open-held base/open-kinds))))

(defn base-opts
  "The base's bnm.world-run options (t192-rerank's, or the open base's)."
  []
  (wr/options (command-of *base*)))

(def ^:private kind-scoped
  "Options that name the kinds they apply to, and refuse a kind not run."
  [:aftermath-gauges :direction-gauges :recalibrate-intercept])

(defn kind-opts
  "`opts` for building kind `k` alone: each option that names kinds keeps
  only `k`, and is dropped when it doesn't name it."
  [opts k]
  (reduce (fn [o key]
            (if-let [v (get o key)]
              (let [named (filter #{k} (str/split v #","))]
                (if (seq named) (assoc o key (str/join "," named)) (dissoc o key)))
              o))
          opts kind-scoped))

(defn kind-spec
  "Kind `k`'s spec through month `end`, built alone."
  [opts k end cats]
  ((wr/pipeline-specs (kind-opts opts k) [k] end cats) k))

(defn input-hashes
  "{path SHA-256} of the base's inputs."
  []
  (into (sorted-map) (for [f (case *base* :t192 base/inputs :open (base/open-inputs))] [f (ws/sha256 (io/file base/*dir* f))])))

(defn edition
  "The data edition a world is stepped on: the SHA-256 of its inputs'
  hashes ({path sha256}), whatever their order. Each outcome a step logs
  (deferred labels) carries it, so a label says which editions resolved it."
  [hashes]
  (ws/sha256-text (pr-str (into (sorted-map) hashes))))

(defn fingerprint
  "What a kind's step is built from: this program's code and toolchain
  (bnm.build-info), every input's SHA-256 and the command. Every kind of a
  world must have the same."
  []
  (cond-> (assoc (dissoc (bi/build-identity) :source)
                 :inputs (input-hashes)
                 :command (command-of *base*))
    (= :open *base*) (assoc :base :open)))

(defn allow-dirty? [] (= "true" (System/getenv "BNM_WORLD_ALLOW_DIRTY")))

(def ^:dynamic *reserve-bytes*
  "The free disk a step, migration or transition needs under its root before
  it starts: BNM_WORLD_RESERVE_GB, 3 GB unless set (the current world, the
  one before it and the one being staged, with room to spare)."
  (long (* (or (some-> (System/getenv "BNM_WORLD_RESERVE_GB") parse-double) 3.0) 1024 1024 1024)))

(defn check-base!
  "Refuses a step from world `m` (a manifest, or nil for the first) built
  from another fingerprint than `fp`: moving a world to new code, inputs
  or toolchain is a migration, never a step."
  [m fp]
  (when (and m (not= (:fingerprint m) fp))
    (throw (ex-info "bnm.world: the current world was built from other code, inputs, toolchain or command; migrate it, don't step it"
                    {:world (:t m) :differs (sort (filter #(not= (get (:fingerprint m) %) (get fp %)) (keys fp)))}))))

(defn- staging [root dir] (io/file root "staging" (str dir)))

(defn write-note!
  "Leaves the note of a kind's step under ROOT/staging/DIR/KIND.edn (DIR
  the month, or migrate-<month>)."
  ([root note] (write-note! root (:t note) note))
  ([root dir {:keys [kind] :as note}]
   (.mkdirs (staging root dir))
   (spit (io/file (staging root dir) (str kind ".edn")) (pr-str note))))

(declare post-steps latest outcome-log)

(defn- secs [t0] (/ (- (System/nanoTime) t0) 1e9))

(defn- run-kind!
  "Kind's state stepped from `s0` (or a fresh start when nil) to before `t`
  on its spec, saved; the note to leave, after checking the fingerprint
  held while it ran."
  [root t kind fp from-data note]
  (let [t0 (System/nanoTime)
        opts (base-opts)
        cats (wr/run-catalogues opts)
        spec (assoc (kind-spec opts kind (dec t) cats) :edition (edition (:inputs fp)))
        t-built (secs t0)
        s0 (if from-data (snap/data->state spec from-data) (lt/start spec))
        t-read (secs t0)
        _ (when (> (:t s0) t) (throw (ex-info (str "bnm.world: " kind " is past " t " already") {:t (:t s0)})))
        s (loop [s s0] (if (>= (:t s) t) s (recur (lt/step spec s))))
        t-stepped (secs t0)
        e (assoc (ws/put-kind! root kind (snap/state->data s))
                 :forecast (ws/put-forecast! root kind (latest (post-steps opts kind (:forecasts s) (outcome-log s)))))]
    (when-not (= fp (fingerprint))
      (throw (ex-info (str "bnm.world: the code or inputs changed while " kind " stepped; no note left") {:kind kind})))
    (println (format "%s: built %.0f s, read %.0f s, stepped %d months %.0f s, saved %.0f s, %d bytes"
                     kind t-built (- t-read t-built) (- t (:t s0)) (- t-stepped t-read) (- (secs t0) t-stepped) (:bytes e)))
    (assoc note :t t :kind kind :entry e :fingerprint fp)))

(defn step-kind!
  "Steps kind `kind` of the current world (a fresh start when none) to
  before month `t`, saves it, and leaves its note for commit!. Refuses a
  checkout or build that differs from its commit (unless
  BNM_WORLD_ALLOW_DIRTY=true) and a current world built otherwise."
  [root t kind]
  (ws/check-reserve! root *reserve-bytes*)
  (when-let [why (and (= :open *base*) (base/open-held kind))]
    (throw (ex-info (str "bnm.world: " kind " is held from the open world: " why) {:kind kind})))
  (when-not (some #{kind} (all-kinds))
    (throw (ex-info (str "bnm.world: " kind " is not a kind of the " (name *base*) " base") {:kind kind :base *base*})))
  (let [t (long t)
        fp (fingerprint)
        _ (bi/check! fp (allow-dirty?))
        base (ws/current-path root)
        m (when base (ws/current root))
        _ (check-base! m fp)
        note (run-kind! root t kind fp (when m (ws/read-kind root m kind)) {:base base})]
    (write-note! root note)))

(defn- read-notes
  "Each of `kinds`' note under staging/DIR, checked to be the kind its file
  names; refuses when one is missing."
  [root dir kinds]
  (for [k kinds
        :let [f (io/file (staging root dir) (str k ".edn"))]]
    (if (.exists f)
      (let [n (read-string (slurp f))]
        (when-not (= k (:kind n))
          (throw (ex-info (str "bnm.world: " f " is the note of " (:kind n) "; not committed") {:file (str f)})))
        n)
      (throw (ex-info (str "bnm.world: " k " has no note in " dir "; not committed") {:kind k})))))

(defn- one-fingerprint [notes]
  (let [fps (set (map :fingerprint notes))]
    (when-not (and (= 1 (count fps)) (some? (first fps)))
      (throw (ex-info "bnm.world: the kinds were built from different code, toolchains, inputs or commands; not committed"
                      {:fingerprints (count fps)})))
    (first fps)))

(defn- commit-notes! [root dir meta notes & [opts]]
  (let [m (ws/commit! root meta (into {} (for [n notes] [(:kind n) (:entry n)])) opts)]
    (doseq [f (reverse (file-seq (staging root dir)))] (.delete f))
    (println "committed the world before" (:t m) ":" (count (:kinds m)) "kinds,"
             (reduce + (map :bytes (vals (:kinds m)))) "bytes")
    m))

(defn commit!
  "Makes the world before month `t` current once each of `kinds` has left
  its note: every note of the kind its file names, at `t`, stepped from the
  current world, and every fingerprint the same, which the manifest keeps.
  Otherwise refuses, and the current world stays as it was. `opts` go to
  bnm.world-store/commit! (:status, its status sidecar)."
  ([root t] (commit! root t (all-kinds)))
  ([root t kinds] (commit! root t kinds nil))
  ([root t kinds opts]
   (let [t (long t)
         notes (read-notes root t kinds)
         base (ws/current-path root)]
     (doseq [n notes]
       (when-not (and (= t (:t n)) (= base (:base n)))
         (throw (ex-info (str "bnm.world: " (:kind n) " stepped from another world; not committed")
                         {:kind (:kind n) :current base}))))
     (commit-notes! root t {:t t :fingerprint (one-fingerprint notes)} notes opts))))

(defn- migration-dir [m] (str "migrate-" (:t m)))

(defn migrate-kind!
  "Replays kind `kind` from 1870 to the current world's month under this
  build's fingerprint, and leaves its note for commit-migration!. The
  current world stays current meanwhile."
  [root kind]
  (ws/check-reserve! root *reserve-bytes*)
  (let [fp (fingerprint)
        _ (bi/check! fp (allow-dirty?))
        base (or (ws/current-path root) (throw (ex-info "bnm.world: no current world to migrate" {})))
        m (ws/current root)]
    (write-note! root (migration-dir m) (run-kind! root (:t m) kind fp nil {:migrates base}))))

(defn commit-migration!
  "Makes the replayed world current once each of `kinds` has been replayed
  to the current world's month from it, under one fingerprint; its manifest
  records the world it replaced and `reason`. Otherwise refuses."
  ([root reason] (commit-migration! root reason (all-kinds)))
  ([root reason kinds]
   (when (str/blank? reason) (throw (ex-info "bnm.world: a migration states its reason" {})))
   (let [base (ws/current-path root)
         m (ws/current root)
         dir (migration-dir m)
         notes (read-notes root dir kinds)]
     (doseq [n notes]
       (when-not (and (= (:t m) (:t n)) (= base (:migrates n)))
         (throw (ex-info (str "bnm.world: " (:kind n) " was replayed for another world; not committed") {:kind (:kind n)}))))
     (commit-notes! root dir {:t (:t m) :fingerprint (one-fingerprint notes)
                              :migrated-from base :reason reason}
                    notes))))


;; transition! (docs/ROUND3.md item 8): a new edition of the inputs moves the
;; live world on without a replay. The state is kept, each kind's spec is
;; rebuilt on the new inputs and stepped on from the current origin, and the
;; world changes only at the barrier, whole.

(defn check-transition!
  "The input changes ([{:path :from :to}], by path) from world `m` to a
  build of fingerprint `fp`, when only its inputs differ. Refuses without a
  world, when anything else differs (code, toolchain, command, base: a
  migration), or when no input does (a step)."
  [m fp]
  (when-not m (throw (ex-info "bnm.world: no current world to transition" {})))
  (let [old (:fingerprint m)
        other (sort (filter #(not= (get old %) (get fp %)) (disj (into (set (keys old)) (keys fp)) :inputs)))
        ins (:inputs old) new (:inputs fp)
        changes (vec (for [p (sort (into (set (keys ins)) (keys new)))
                           :when (not= (get ins p) (get new p))]
                       {:path p :from (get ins p) :to (get new p)}))]
    (when (seq other)
      (throw (ex-info "bnm.world: more than the inputs changed; migrate it, don't transition it" {:differs other})))
    (when (empty? changes)
      (throw (ex-info "bnm.world: no input changed; step it, don't transition it" {:world (:t m)})))
    changes))

(defn- transition-dir [t] (str "transition-" t))

(defn transition-kind!
  "Steps kind `kind` of the current world to before month `t` (past the
  world's month) on its spec rebuilt from the new inputs, from its saved
  state, and leaves its note for commit-transition!. The current world
  stays current meanwhile."
  [root t kind]
  (ws/check-reserve! root *reserve-bytes*)
  (when-not (some #{kind} (all-kinds))
    (throw (ex-info (str "bnm.world: " kind " is not a kind of the " (name *base*) " base") {:kind kind :base *base*})))
  (let [t (long t)
        fp (fingerprint)
        _ (bi/check! fp (allow-dirty?))
        base (or (ws/current-path root) (throw (ex-info "bnm.world: no current world to transition" {})))
        m (ws/current root)]
    (check-transition! m fp)
    (when-not (> t (long (:t m)))
      (throw (ex-info "bnm.world: a transition steps at least one month on" {:world (:t m) :t t})))
    (write-note! root (transition-dir t) (run-kind! root t kind fp (ws/read-kind root m kind) {:transitions base}))))

(defn commit-transition!
  "Makes the transitioned world before month `t` current once each of
  `kinds` has stepped to `t` from the current world on one new edition of
  the inputs alone; its manifest records the world it replaced, the input
  changes and `reason`. Otherwise refuses."
  ([root t reason] (commit-transition! root t reason (all-kinds)))
  ([root t reason kinds]
   (when (str/blank? reason) (throw (ex-info "bnm.world: a transition states its reason" {:t t :reason reason})))
   (let [t (long t)
         base (ws/current-path root)
         m (ws/current root)
         notes (read-notes root (transition-dir t) kinds)
         fp (one-fingerprint notes)
         changes (check-transition! m fp)]
     (when-not (> t (long (:t m)))
       (throw (ex-info "bnm.world: a transition steps at least one month on" {:world (:t m) :t t})))
     (doseq [n notes]
       (when-not (and (= t (:t n)) (= base (:transitions n)))
         (throw (ex-info (str "bnm.world: " (:kind n) " was stepped for another world; not committed") {:kind (:kind n)}))))
     (commit-notes! root (transition-dir t) {:t t :fingerprint fp :transitioned-from base
                                             :input-changes changes :reason reason}
                    notes))))

(defn outcome-log
  "A kind's outcome log (bnm.lattice, deferred labels): every node's
  entries; empty for a state stepped without deferred labels."
  [state]
  (vec (mapcat val (sort-by key (fn [a b] (compare (str a) (str b))) (get-in state [:st :outcomes])))))

(defn- post-steps
  "Kind `k`'s raw forecasts with the base's post-steps applied (the
  inflation rolling intercept, the market rerank), as bnm.world-run does
  after a run. With an outcome `log` (deferred labels, docs/ROUND3.md) the
  intercept is fitted on it, and the rows stay as issued: no label."
  ([opts k forecasts] (post-steps opts k forecasts nil))
  ([opts k forecasts log]
  (let [recal (or (wr/recalibrate-intercept-choice opts) #{})]
    (cond-> forecasts
      (and (recal k) (seq log)) (-> (ri/with-outcomes log) (ri/recalibrate 2003)
                                    (->> (mapv #(-> % (dissoc :known-at) (assoc :y nil)))))
      (and (recal k) (empty? log)) (ri/recalibrate 2003)
      (and (= k "market_crash") (wr/market-rerank-choice opts [k]))
      (mr/rerank (mr/options ((wr/run-catalogues opts) "market_crash")
                             (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv")
                                             (wr/series-opts opts))))))))

(defn latest
  "The rows of `forecasts` at each scale's own latest origin, in their order."
  [forecasts]
  (let [last-origin (reduce (fn [acc {:keys [scale origin]}] (update acc scale (fnil max origin) origin)) {} forecasts)]
    (filterv #(= (:origin %) (last-origin (:scale %))) forecasts)))

(defn- current! [root] (or (ws/current root) (throw (ex-info "bnm.world: no current world" {}))))

(defn forecast
  "Kind `k`'s latest forecasts in the current world ({:scale :place :origin
  :p :y}, each scale at its own latest origin): the rows its step wrote
  beside its state, committed with it. A world without them refuses; they
  are never recomputed in their place."
  [root k]
  (ws/read-forecast root (current! root) k))

(defn forecast-from-state
  "The same rows derived again from kind `k`'s committed state and its
  post-steps (no spec built, nothing stepped): what the forecast file must
  equal."
  [root k]
  (let [s (ws/read-kind root (current! root) k)]
    (latest (post-steps (base-opts) k (:forecasts s) (outcome-log s)))))

(defn pending
  "Each kind's deferred-label backlog in the current world: its pending
  rows, those still unresolved and the oldest's age in months (worst over
  its nodes; nil when none waits), its nodes' reports (bnm.lattice/
  pending-report) and its state's size. Rows wait with no time-box, so
  this is what an operator watches against the worker envelope."
  [root]
  (let [m (current! root)]
    (into (sorted-map)
          (for [[k e] (:kinds m)
                :let [r (lt/pending-report (ws/read-kind root m k))
                      ages (keep :oldest-age (vals r))]]
            [k {:rows (reduce + 0 (map :rows (vals r)))
                :unresolved (reduce + 0 (map :unresolved (vals r)))
                :oldest-age (when (seq ages) (reduce max ages))
                :nodes r
                :bytes (:bytes e)}]))))

(defn forecast-line
  "A forecast row as bnm.world-run writes it to forecasts.tsv."
  [{:keys [scale place origin p y]}]
  (str (name scale) "\t" place "\t" origin "\t" p "\t" (if (nil? y) "" y) "\n"))
