(ns bnm.world-step
  "bnm.world from the command line: one kind per process, so no process
  holds more than one kind's spec and state (docs/LIBRARY.md).

    world-step step ROOT T KIND             KIND's state before month T, from the current world
    world-step commit ROOT T [--status GATE]  the world before T, once every kind has stepped,
                                            with its status sidecar from usability-open.edn GATE
    world-step status ROOT GATE            the current world's status sidecar, from GATE
    world-step forecast ROOT OUT            each kind's latest forecasts, to OUT/<kind>/latest.tsv
    world-step forecast-from-state ROOT OUT the same rows derived again from each state, to OUT/<kind>/latest.tsv
    world-step migrate ROOT KIND            KIND replayed from 1870 to the current month, this build
    world-step commit-migration ROOT REASON the replayed world, current
    world-step transition ROOT T KIND       KIND stepped to T on a new edition of the inputs alone, from its state
    world-step commit-transition ROOT T REASON  the transitioned world, current, with its input changes
    world-step finish ROOT OUT              the current world's full outputs, as bnm.world-run writes them
    world-step pending ROOT                 each kind's deferred-label backlog: rows, unresolved, oldest age, bytes
    world-step prune ROOT [PREVIOUS]       keeps the current world, the one before it and every forecast; removes the rest

  world-step is `jolt -A:tools -M -m bnm.world-step`, or the binary
  `jolt -A:tools -M -m bnm.build-binary bnm.world-step OUT` builds."
  (:require [bnm.lattice :as lt]
            [bnm.world :as w]
            [bnm.world-run :as wr]
            [bnm.world-status :as status]
            [bnm.world-store :as ws]
            [clojure.java.io :as io]))

(defn forecast!
  "Each kind's latest forecasts under OUT/<kind>/latest.tsv, in forecasts.tsv's
  format, and how long each took: `read` w/forecast (the committed rows) or
  w/forecast-from-state."
  [root out read]
  (doseq [k (w/all-kinds)]
    (let [t0 (System/nanoTime)
          rows (read root k)
          f (io/file out k "latest.tsv")]
      (io/make-parents f)
      (with-open [wr (io/writer f)] (doseq [r rows] (.write wr (w/forecast-line r))))
      (println (format "%s: %d rows, %.1f s" k (count rows) (/ (- (System/nanoTime) t0) 1e9))))))

(defn write-outcomes!
  "A deferred run's outcome `log` under `dir`/outcomes.tsv: scale, place,
  origin, label and when it was known, per resolved entry (forecasts.tsv
  keeps the rows as issued, unlabelled)."
  [dir log]
  (with-open [wr (io/writer (str dir "/outcomes.tsv"))]
    (doseq [{:keys [scale place origin y known-at] :as e} log :when (contains? e :y)]
      (.write wr (str (name scale) "\t" place "\t" origin "\t" y "\t" known-at "\n")))))

(defn provenance
  "The current world a finished run comes from: {:manifest :sha256
  :fingerprint}, which finish! writes as the run's world.edn and the
  usability gate copies, so a status clears only worlds built alike."
  [root]
  (let [cur (ws/current-path root) m (ws/current root)]
    {:manifest cur :sha256 (ws/sha256 (io/file root cur)) :fingerprint (:fingerprint m)}))

(defn finish!
  "The current world's outputs under data/runs/OUT, as bnm.world-run writes
  them: each kind finished, its post-steps applied, written, one at a time.
  A diagnostic of the whole history, not the forecast path."
  [root out]
  (let [m (ws/current root)
        dir (str "data/runs/" out)
        principal (java.io.StringWriter.)]
    (doseq [k (w/all-kinds)]
      (let [d (ws/read-kind root m k)
            r (update (lt/finish d) :forecasts #(#'w/post-steps (w/base-opts) k % (w/outcome-log d)))]
        (#'wr/write-kind (str dir "/" k) k r)
        (when-let [log (not-empty (w/outcome-log d))] (write-outcomes! (str dir "/" k) log))
        (doseq [[[s p] byo] (:book r) :when (and (= s :year) (= 3 (count p)))
                [o e] byo :when (:principal e)
                :let [[g c] (:principal e)]]
          (.write principal (str k "\t" p "\t" (quot o 12) "\t" (if (namespace g) (str (namespace g) "/" (name g)) (name g)) "\t" c "\n")))
        (println "finished" k)))
    (spit (str dir "/principal.tsv") (str principal))
    (spit (str dir "/world.edn") (pr-str (provenance root)))
    (println "wrote" dir)))

(defn status!
  "Writes the current world's status sidecar (bnm.world-status) from the
  usability gate at `gate`, reading the inputs under `dir`, and says so."
  [root gate dir]
  (let [cur (ws/current-path root)
        m (or (ws/current root) (throw (ex-info "world-step: no current world; no status written" {:root root})))
        s ((status/writer gate dir) cur m)
        p (ws/put-status! root (:t m) s)]
    (println (str "wrote " p " for " cur ": "
                  (count (filter #(= :development-eligible (:status %)) (:eligible s))) " kind development-eligible"))))

(defn prune!
  "bnm.world-store/prune! on `root`, `previous` naming the world before the
  current one when its manifest names no parent; says what it kept and removed."
  [root previous]
  (let [{:keys [current manifests notes kinds] :as r} (ws/prune! root (if previous {:previous previous} {}))]
    (println (str "kept " current " and " (or (:previous r) "no previous world") "; removed "
                  manifests " manifests, " notes " notes, " kinds " kind files"))))

(defn -main [& argv]
  ;; --base open first selects the open base (bnm.base), never a default
  (let [[b argv] (if (= "--base" (first argv)) [(keyword (second argv)) (drop 2 argv)] [:t192 argv])
        [cmd & args] argv]
    (when-not (#{:t192 :open} b) (throw (ex-info (str "world-step: no base " (name b)) {:base b})))
    (binding [w/*base* b]
  (case cmd
    "step" (let [[root t kind] args] (w/step-kind! root (parse-long t) kind))
    "commit" (let [[root t flag gate] args]
               (when (and flag (not= "--status" flag)) (throw (ex-info (str "world-step commit: unknown option " flag) {})))
               (w/commit! root (parse-long t) (w/all-kinds) (when gate {:status (status/writer gate ".")})))
    "status" (let [[root gate] args] (status! root gate "."))
    "forecast" (let [[root out] args] (forecast! root out w/forecast))
    "forecast-from-state" (let [[root out] args] (forecast! root out w/forecast-from-state))
    "migrate" (let [[root kind] args] (w/migrate-kind! root kind))
    "commit-migration" (let [[root reason] args] (w/commit-migration! root reason))
    "transition" (let [[root t kind] args] (w/transition-kind! root (parse-long t) kind))
    "commit-transition" (let [[root t reason] args] (w/commit-transition! root (parse-long t) reason))
    "finish" (let [[root out] args] (finish! root out))
    "prune" (let [[root previous] args] (prune! root previous))
    "pending" (let [[root] args]
                (doseq [[k {:keys [rows unresolved oldest-age bytes]}] (w/pending root)]
                  (println (str k "\t" rows "\t" unresolved "\t" (or oldest-age "") "\t" bytes))))))
  (shutdown-agents)))
