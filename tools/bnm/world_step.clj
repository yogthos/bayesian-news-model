(ns bnm.world-step
  "The world stepped one kind at a time (docs/LIBRARY.md), so no process
  holds more than one kind's spec and state, and committed only once every
  kind has reached the month: never a world of kinds at different origins.

    jolt -A:tools -M -m bnm.world-step step ROOT T KIND  ; KIND's state before month T, from the current world
    jolt -A:tools -M -m bnm.world-step commit ROOT T     ; the world before T, once every kind has stepped
    jolt -A:tools -M -m bnm.world-step finish ROOT OUT   ; the current world's outputs, as bnm.world-run writes them

  `step` writes the kind's new state to its own file (bnm.world-store) and
  a note of it under ROOT/staging/T, which nothing reads as a world;
  `commit` checks every kind's note names the same base world, the current
  one, and the same month, then commits. A step that dies leaves the
  current world as it was. The specs are bnm.ledger's command's (the
  base's, t192-rerank with --market-rerank true), each kind's built alone."
  (:require [bnm.aftermath]
            [bnm.kinds :as kinds]
            [bnm.lattice :as lt]
            [bnm.ledger :as ledger]
            [bnm.market-rerank :as mr]
            [bnm.named :as nm]
            [bnm.recalibrate-intercept :as ri]
            [bnm.slow-train :as st]
            [bnm.snapshot :as snap]
            [bnm.world-run :as wr]
            [bnm.world-store :as ws]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn all-kinds [] (sort (keys kinds/tiers)))

(defn base-opts
  "The base's options, with the market rerank (t192-rerank)."
  []
  (wr/options (conj (ledger/command "world-step" 24311) "--market-rerank" "true")))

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

(defn- secs [t0] (/ (- (System/nanoTime) t0) 1e9))

(defn- staging [root t] (io/file root "staging" (str t)))

(defn fingerprint
  "What a kind's step is built from: the code (its commit, and whether the
  checkout differs from it), the toolchain, every input's SHA-256 and the
  command. Every kind of a world must have the same."
  []
  (let [git #(str/trim (:out (apply clojure.java.shell/sh "git" %&)))]
    {:code (git "rev-parse" "HEAD")
     :dirty (boolean (seq (git "status" "--porcelain" "--" "src" "tools" "resources" "deps.edn")))
     :toolchain (ledger/installed-toolchain)
     :inputs (ledger/hashes ledger/inputs)
     :command (ledger/command "world-step" 24311)}))

(defn check-base!
  "Refuses a step from world `m` (a manifest, or nil for the first) built
  from another fingerprint than `fp`: moving a world to new code, inputs
  or a new toolchain is an explicit migration, never a step."
  [m fp]
  (when (and m (not= (:fingerprint m) fp))
    (throw (ex-info "bnm.world-step: the current world was built from other code, inputs, toolchain or command; migrate it, don't step it"
                    {:world (:t m) :differs (sort (filter #(not= (get (:fingerprint m) %) (get fp %)) (keys fp)))}))))

(defn check-clean!
  "Refuses a fingerprint whose checkout differs from its commit, unless
  `allow-dirty?` (development, BNM_WORLD_ALLOW_DIRTY=true): its code would
  not be reproducible from the commit it names."
  [fp allow-dirty?]
  (when (and (:dirty fp) (not allow-dirty?))
    (throw (ex-info "bnm.world-step: src, tools, resources or deps.edn differ from the commit; commit first" {}))))

(defn write-note!
  "Leaves the note of a kind's step under ROOT/staging/T/KIND.edn."
  [root {:keys [t kind] :as note}]
  (.mkdirs (staging root t))
  (spit (io/file (staging root t) (str kind ".edn")) (pr-str note)))

(defn step!
  [root t kind]
  (let [t (long t)
        t0 (System/nanoTime)
        fp (fingerprint)
        _ (check-clean! fp (= "true" (System/getenv "BNM_WORLD_ALLOW_DIRTY")))
        _ (check-base! (ws/current root) fp)
        opts (base-opts)
        cats (wr/run-catalogues opts)
        spec (kind-spec opts kind (dec t) cats)
        t-built (secs t0)
        base (ws/current-path root)
        m (when base (ws/current root))
        s0 (if m (snap/data->state spec (ws/read-kind root m kind)) (lt/start spec))
        t-read (secs t0)
        _ (when (> (:t s0) t) (throw (ex-info (str "bnm.world-step: " kind " is past " t " already") {:t (:t s0)})))
        s (loop [s s0] (if (>= (:t s) t) s (recur (lt/step spec s))))
        t-stepped (secs t0)
        e (ws/put-kind! root kind (snap/state->data s))]
    ;; the inputs and checkout as they were when the step began, or nothing
    (when-not (= fp (fingerprint))
      (throw (ex-info (str "bnm.world-step: the code or inputs changed while " kind " stepped; no note left") {:kind kind})))
    (write-note! root {:t t :kind kind :base base :entry e :fingerprint fp})
    (println (format "%s: built %.0f s, read %.0f s, stepped %d months %.0f s, saved %.0f s, %d bytes"
                     kind t-built (- t-read t-built) (- t (:t s0)) (- t-stepped t-read) (- (secs t0) t-stepped) (:bytes e)))))

(defn commit!
  "Makes the world before month `t` current once each of `kinds` has left
  its note: every note of the kind its file names, at `t`, stepped from the
  current world, and every fingerprint the same, which the manifest keeps.
  Otherwise refuses, and the current world stays as it was."
  ([root t] (commit! root t (all-kinds)))
  ([root t kinds]
   (let [t (long t)
         notes (for [k kinds
                     :let [f (io/file (staging root t) (str k ".edn"))]]
                 (if (.exists f)
                   (let [n (read-string (slurp f))]
                     (when-not (= k (:kind n))
                       (throw (ex-info (str "bnm.world-step: " f " is the note of " (:kind n) "; not committed") {:file (str f)})))
                     n)
                   (throw (ex-info (str "bnm.world-step: " k " has not stepped to " t "; not committed") {:kind k}))))
         base (ws/current-path root)
         fps (set (map :fingerprint notes))]
     (doseq [n notes]
       (when-not (and (= t (:t n)) (= base (:base n)))
         (throw (ex-info (str "bnm.world-step: " (:kind n) " stepped from another world; not committed")
                         {:kind (:kind n) :current base}))))
     (when-not (and (= 1 (count fps)) (some? (first fps)))
       (throw (ex-info "bnm.world-step: the kinds were built from different code, toolchains, inputs or commands; not committed"
                       {:fingerprints (count fps)})))
     (let [fp (first fps)
           m (ws/commit! root {:t t :fingerprint fp}
                         (into {} (for [n notes] [(:kind n) (:entry n)])))]
       (doseq [f (reverse (file-seq (staging root t)))] (.delete f))
       (println "committed the world before" t ":" (count (:kinds m)) "kinds,"
                (reduce + (map :bytes (vals (:kinds m)))) "bytes")
       m))))

(defn finish!
  "The current world's outputs under data/runs/OUT, as bnm.world-run writes
  them: each kind finished, its post-steps applied, written, one at a time."
  [root out]
  (let [opts (base-opts)
        cats (wr/run-catalogues opts)
        m (ws/current root)
        end (dec (:t m))
        dir (str "data/runs/" out)
        recal (or (wr/recalibrate-intercept-choice opts) #{})
        rerank (delay (mr/options (cats "market_crash")
                                  (nm/load-series "data/slow/series.tsv" (st/read-variables "data/slow/variables.tsv")
                                                  (wr/series-opts opts))))
        principal (java.io.StringWriter.)]
    (doseq [k (all-kinds)]
      (let [spec (kind-spec opts k end cats)
            r (cond-> (lt/finish (snap/data->state spec (ws/read-kind root m k)))
                (recal k) (update :forecasts ri/recalibrate 2003)
                (and (= k "market_crash") (wr/market-rerank-choice opts [k])) (update :forecasts mr/rerank @rerank))]
        (#'wr/write-kind (str dir "/" k) k r)
        (doseq [[[s p] byo] (:book r) :when (and (= s :year) (= 3 (count p)))
                [o e] byo :when (:principal e)
                :let [[g c] (:principal e)]]
          (.write principal (str k "\t" p "\t" (quot o 12) "\t" (if (namespace g) (str (namespace g) "/" (name g)) (name g)) "\t" c "\n")))
        (println "finished" k)))
    (spit (str dir "/principal.tsv") (str principal))
    (println "wrote" dir)))

(defn -main [cmd & args]
  (case cmd
    "step" (let [[root t kind] args] (step! root (parse-long t) kind))
    "commit" (let [[root t] args] (commit! root (parse-long t)))
    "finish" (let [[root out] args] (finish! root out)))
  (shutdown-agents))
