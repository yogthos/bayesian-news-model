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

(defn step!
  [root t kind]
  (let [t (long t)
        t0 (System/nanoTime)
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
        e (ws/put-kind! root kind (snap/state->data s))
        note {:t t :kind kind :base base :entry e}]
    (.mkdirs (staging root t))
    (spit (io/file (staging root t) (str kind ".edn")) (pr-str note))
    (println (format "%s: built %.0f s, read %.0f s, stepped %d months %.0f s, saved %.0f s, %d bytes"
                     kind t-built (- t-read t-built) (- t (:t s0)) (- t-stepped t-read) (- (secs t0) t-stepped) (:bytes e)))))

(defn commit!
  [root t]
  (let [t (long t)
        notes (for [k (all-kinds)
                    :let [f (io/file (staging root t) (str k ".edn"))]]
                (if (.exists f)
                  (read-string (slurp f))
                  (throw (ex-info (str "bnm.world-step: " k " has not stepped to " t "; not committed") {:kind k}))))
        base (ws/current-path root)]
    (doseq [n notes]
      (when-not (and (= t (:t n)) (= base (:base n)))
        (throw (ex-info (str "bnm.world-step: " (:kind n) " stepped from another world; not committed")
                        {:note n :current base}))))
    (let [m (ws/commit! root {:t t :code (str/trim (:out (clojure.java.shell/sh "git" "rev-parse" "HEAD")))
                              :toolchain (ledger/installed-toolchain)
                              :command (ledger/command "world-step" 24311)}
                        (into {} (for [n notes] [(:kind n) (:entry n)])))]
      (doseq [f (reverse (file-seq (staging root t)))] (.delete f))
      (println "committed the world before" t ":" (count (:kinds m)) "kinds,"
               (reduce + (map :bytes (vals (:kinds m)))) "bytes"))))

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
