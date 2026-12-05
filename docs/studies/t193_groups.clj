;; Step 3, group-class diagnostics for bnm-1hu (docs/CALIBRATION.md,
;; registered 5 December 2026 before any t193 result): from the weights.tsv
;; traces of a run and its bench at the year country nodes. Attribution only.
;;   jolt -A:tools -M docs/studies/t193_groups.clj [run] [bench]
;; Prints per kind: each group's class and first-live origin, old and new
;; weights with overlap counts at the selected Decembers, and the largest
;; log-weight changes over December origins 2003-2022 by class. Writes the
;; full overlap matrices to data/runs/logs/<run>-overlaps.tsv.
(require '[bnm.kinds :as kinds] '[clojure.java.io :as io] '[clojure.string :as str])

(def structural #{"up" "down" "contradiction" "turn" "exposure" "feedback"})
(def selected [2003 2008 2013 2018 2022])
;; weights.tsv keys the year node by its origin year (December); a year
;; origin's label is known a year on
(def horizon 1)

(defn weights
  "{origin {group w}} of a run's year country node for kind k."
  [run k]
  (with-open [r (io/reader (str "data/runs/" run "/" k "/weights.tsv"))]
    (reduce (fn [m line]
              (let [[s lvl o g w] (str/split line #"\t")]
                (if (and (= s "year") (= lvl "country")) (assoc-in m [(parse-long o) g] (parse-double w)) m)))
            (sorted-map) (line-seq r))))

(defn first-live [ws g] (some (fn [[o m]] (when (pos? (get m g 0.0)) o)) ws))

(defn classify [ws g]
  (cond (= g "base") :base
        (= g "all") :mixed
        (structural g) :structural
        (= (first-live ws g) (ffirst ws)) :live-throughout
        :else :source-late))

(defn overlap
  "Origins with labels known by t at which both g and h were live."
  [ws g h t]
  (count (for [[o m] ws :when (and (<= (+ o horizon) t) (pos? (get m g 0.0)) (pos? (get m h 0.0)))] o)))

(defn yr [o] (if o (str o) "never"))

(let [[run bench] *command-line-args*
      run (or run "t193-1hu") bench (or bench "t192-rerank")
      ks (sort (filter #(and (.exists (io/file (str "data/runs/" run "/" % "/weights.tsv")))
                             (.exists (io/file (str "data/runs/" bench "/" % "/weights.tsv"))))
                       (keys kinds/tiers)))
      ovf (str "data/runs/logs/" run "-overlaps.tsv")]
  (with-open [ow (io/writer ovf)]
    (.write ow "kind\torigin\tgroup\tother\toverlap\n")
    (doseq [k ks
            :let [new (weights run k) old (weights bench k)
                  gs (sort (keys (val (first new))))
                  cls (into {} (for [g gs] [g (classify new g)]))]]
      (println (format "\n== %s  (node's first origin %s)" k (yr (ffirst new))))
      (println "   classes:" (str/join "  " (for [[c xs] (sort-by key (group-by cls gs))]
                                                (str (name c) " " (str/join "," (for [g xs] (str g "@" (yr (first-live new g)))))))))
      (doseq [t selected :when (new t)
              :let [nw (new t) ow' (old t) top (key (apply max-key val nw))]]
        (println (format "   %s  top weight (proxy, not the leader): %s" (yr t) top))
        (doseq [g gs :let [a (get ow' g 0.0) b (get nw g 0.0)] :when (or (pos? a) (pos? b))]
          (println (format "      %-14s %-15s old %.3e  new %.3e  overlap: base %3d, %s %3d"
                           g (name (cls g)) a b (overlap new g "base" t) top (overlap new g top t))))
        (doseq [g gs, h gs :when (not= g h)]
          (.write ow (str k "\t" t "\t" g "\t" h "\t" (overlap new g h t) "\n"))))
      (let [ch (for [[t nw] new :when (<= 2003 t 2022)
                     g gs :let [a (get-in old [t g] 0.0) b (get nw g 0.0)] :when (and (pos? a) (pos? b))]
                 {:g g :t t :d (- (Math/log b) (Math/log a)) :c (cls g)})]
        (doseq [c [:structural :source-late :live-throughout :mixed :base]
                :let [top (take 3 (sort-by #(- (Math/abs (double (:d %)))) (filter #(= c (:c %)) ch)))] :when (seq top)]
          (println (format "   largest log-weight changes, %s: %s" (name c)
                           (str/join "; " (for [{:keys [g t d]} top] (format "%s %s %+.2f" g (yr t) d)))))))))
  (println "\noverlap matrices:" ovf))
