(ns bnm.golden
  "The availability layer's gate (bnm-7yg.8.3.6, A0): every input the
  lattice reads at its boundary, hashed per kind, scale and origin, in run
  order, for a world-run command. Porting a reader to the known-at view must
  leave these hashes unchanged under :legacy.

    jolt -A:tools -M -m bnm.golden --golden-out FILE [--golden-kinds a,b]
                                   [--golden-from YEAR] <world-run args>

  Each line: kind scale origin hash places. The hash covers, for every place
  of the scale's levels, :gauges, :target, :exposure, :offset, :world-offset
  and :offset-add at (scale place origin); a fn that throws reads as its
  exception's message. A final line per kind hashes :resolutions over its
  places. No learning runs: the specs are pipeline-specs' as -main builds
  them (with --without-relations true)."
  (:require [bnm.kinds :as kinds]
            [bnm.world-run :as wr]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def boundary-fns
  "The spec's fns of (scale place origin) the lattice reads."
  [:gauges :target :exposure :offset :world-offset :offset-add])

(defn- safe [f & args]
  (try (apply f args) (catch Exception e [:threw (ex-message e)])))

(defn origin-hash
  "The hash of every boundary read of `spec` at (scale, origin) over `places`."
  [spec scale places t]
  (hash (pr-str (vec (for [p places]
                       (vec (for [k boundary-fns :let [f (get spec k)]]
                              (when (fn? f) (safe f scale p t)))))))))

(defn places-of [spec] (vec (mapcat second (:levels spec))))

(defn kind-lines
  "[[scale origin hash] ...] for `spec` from month `from` (its :start
  without) to `end`, scales due as bnm.lattice/step has them."
  [spec end from]
  (let [start (:start spec) places (places-of spec)]
    (vec (for [t (range start (inc end))
               :when (>= t (or from start))
               sc (:scales spec)
               :when (zero? (mod (inc (- t start)) (:per sc)))]
           [(:name sc) t (origin-hash spec (:name sc) places t)]))))

(defn resolutions-hash [spec]
  (let [f (:resolutions spec)]
    (hash (pr-str (vec (for [p (places-of spec)] (when f (vec (or (safe f p) [])))))))))

(defn split-args
  "[golden opts, the rest] from the command line."
  [args]
  (loop [[a b & more :as xs] args g {} rest []]
    (cond (empty? xs) [g rest]
          (#{"--golden-out" "--golden-kinds" "--golden-from"} a) (recur more (assoc g (keyword (subs a 2)) b) rest)
          :else (recur (next xs) g (conj rest a)))))

(defn -main [& args]
  (let [[g wargs] (split-args args)
        opts (wr/options wargs)
        end (or (some-> (:end opts) parse-long) (+ (* 12 2025) 11))
        cats (wr/run-catalogues opts)
        ks (sort (keys kinds/tiers))
        fresh (wr/fresh-kinds (:fresh-frailty opts) ks cats)
        specs (wr/pipeline-specs opts ks end cats {:fresh fresh :nq #{} :nq-cats nil})
        only (some-> (:golden-kinds g) (str/split #",") set)
        from (some-> (:golden-from g) parse-long (* 12))
        rows (into {} (pmap (fn [k] [k (kind-lines (specs k) end from)])
                            (filter #(or (nil? only) (only %)) (sort (keys specs)))))]
    (with-open [w (io/writer (:golden-out g))]
      (doseq [[k ls] (sort-by key rows)]
        (doseq [[sc t h] ls] (.write w (str k "\t" (name sc) "\t" t "\t" h "\n")))
        (.write w (str k "\tresolutions\t-\t" (resolutions-hash (specs k)) "\n"))))
    (println "wrote" (:golden-out g) (reduce + (map count (vals rows))) "lines")
    (shutdown-agents)))
