(ns bnm.end-independence
  "Whether a kind's spec built to month E reads every month up to E as the
  same spec built to a later month does (docs/LIBRARY.md, parity check 2):
  the premise of rebuilding the specs each month instead of building them
  once to a run's end. Compares, at sampled origins t <= E, for every scale
  and every place, what :target, :gauges, :offset, :offset-add, :exposure,
  :state and :resolutions give, as printed text.

    jolt -A:tools -M -m bnm.end-independence E K [kinds]   ; E+K the later end"
  (:require [bnm.kinds]
            [bnm.ledger :as ledger]
            [bnm.world-run :as wr]
            [clojure.string :as str]))

(defn- call [f & args]
  (try (pr-str (apply f args)) (catch Throwable e (str "threw: " (ex-message e)))))

(defn origins
  "The months compared: every 37th from `start`, and the last 30 to `end`."
  [start end]
  (sort (distinct (concat (range start (inc end) 37) (range (max start (- end 29)) (inc end))))))

(defn compare-specs
  "The differences between specs `a` and `b` at months `ts`: [what scale
  place t a's b's], up to `limit`, and how many readings were compared."
  [a b ts limit]
  (let [n (volatile! 0)
        diffs (volatile! [])]
    (doseq [{scale :name} (:scales a)
            [_ places] (:levels a)
            place places
            t ts
            :while (< (count @diffs) limit)]
      (doseq [k [:target :gauges :offset :offset-add :exposure]
              :let [fa (k a) fb (k b)]
              :when (or fa fb)]
        (vswap! n inc)
        (let [x (if fa (call fa scale place t) "absent")
              y (if fb (call fb scale place t) "absent")]
          (when (not= x y) (vswap! diffs conj [k scale place t x y]))))
      (when-let [fa (:state a)]
        (let [g ((:gauges a) scale place t)]
          (vswap! n inc)
          (let [x (call fa scale place t g) y (call (:state b) scale place t g)]
            (when (not= x y) (vswap! diffs conj [:state scale place t x y]))))))
    (doseq [[_ places] (:levels a) place places
            :when (:resolutions a)]
      (vswap! n inc)
      (let [x (call (:resolutions a) place) y (call (:resolutions b) place)]
        (when (not= x y) (vswap! diffs conj [:resolutions nil place nil x y]))))
    {:compared @n :diffs @diffs}))

(defn -main [e k & [kinds]]
  (let [e (parse-long e)
        later (+ e (parse-long k))
        opts (wr/options (conj (ledger/command "end-independence" later) "--market-rerank" "true"))
        cats (wr/run-catalogues opts)
        ks (if kinds (str/split kinds #",") (sort (keys bnm.kinds/tiers)))
        timed (fn [end] (let [t0 (System/nanoTime)
                              specs (wr/pipeline-specs opts ks end cats)]
                          [specs (/ (- (System/nanoTime) t0) 1e9)]))
        [sa ta] (timed e)
        [sb tb] (timed later)]
    (println (format "built to %d in %.0f s, to %d in %.0f s" e ta later tb))
    (doseq [kind ks]
      (let [a (sa kind) b (sb kind)
            {:keys [compared diffs]} (compare-specs a b (origins (:start a) e) 20)]
        (println kind "compared" compared (if (empty? diffs) "identical" (str (count diffs) "+ differ")))
        (doseq [[what scale place t x y] (take 5 diffs)]
          (println "  " what scale place t "\n     to E:  " (subs x 0 (min 160 (count x)))
                   "\n     later: " (subs y 0 (min 160 (count y)))))))
    (shutdown-agents)))
