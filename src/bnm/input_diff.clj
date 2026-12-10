(ns bnm.input-diff
  "Two editions of a series.tsv-form input (unit variable freq period-end
  available value), compared from the data alone: per variable, rows added
  and removed, values revised (count, median and largest relative change),
  availability moved, and each new observation's change against its unit's
  last old value; per unit and variable, availability shifts in months. The
  input-surprise report of a release, and the record of a correction.

    jolt -A:tools -M -m bnm.input-diff OLD NEW"
  (:require [clojure.java.io :as io]
            [clojure.string :as str]))

(defn rows
  "{[unit variable freq period-end] [available value]} of series lines;
  other lines are skipped."
  [lines]
  (into {} (for [l lines :let [p (str/split l #"\t" -1)] :when (= 6 (count p))]
             [[(p 0) (p 1) (p 2) (p 3)] [(p 4) (p 5)]])))

(defn- month-index [d] (+ (* 12 (parse-long (subs d 0 4))) (dec (parse-long (subs d 5 7)))))

(defn month-shift "Months from date `a` to date `b` (yyyy-mm-dd)." [a b] (- (month-index b) (month-index a)))

(defn- rel [x y]
  (let [x (parse-double x) y (parse-double y)]
    (when (and x y) (if (zero? x) (Math/abs y) (Math/abs (/ (- y x) x))))))

(defn- median [xs] (when (seq xs) (nth (vec (sort xs)) (quot (count xs) 2))))

(defn diff
  "{:vars {variable summary} :shifts {[unit variable] {months rows}}}, only
  what changed."
  [old new]
  (let [last-old (reduce (fn [m [u v f p :as k]] (update m [u v f] #(if (or (nil? %) (pos? (compare p (nth % 3)))) k %))) {} (keys old))
        summary (fn [v]
                  (let [ok (filter #(= v (second %)) (keys old))
                        nk (filter #(= v (second %)) (keys new))
                        added (remove old nk)
                        removed (remove new ok)
                        both (filter new ok)
                        revs (keep #(let [[_ x] (old %) [_ y] (new %)] (when (not= x y) (rel x y))) both)
                        moved (count (filter #(not= (first (old %)) (first (new %))) both))
                        news (keep (fn [[u _ f p]] (when-let [k (last-old [u v f])] (when (neg? (compare (nth k 3) p)) (rel (second (old k)) (second (new [u v f p])))))) added)]
                    {:added (count added) :removed (count removed) :revised (count revs)
                     :revised-median (median revs) :revised-max (when (seq revs) (reduce max revs))
                     :avail-moved moved :new-median (median news) :units-added (set (map first added))}))
        vars (sort (set (map second (concat (keys old) (keys new)))))
        changed (into (sorted-map) (for [v vars :let [s (summary v)]
                                         :when (some pos? ((juxt :added :removed :revised :avail-moved) s))]
                                     [v s]))
        shifts (reduce (fn [m [[u v] n]] (update-in m [[u v] n] (fnil inc 0)))
                       {}
                       (for [[k [a _]] old :let [b (first (new k))] :when (and b (not= a b))]
                         [[(first k) (second k)] (month-shift a b)]))]
    {:vars changed :shifts shifts}))

(defn- read-rows [f] (with-open [r (io/reader f)] (rows (doall (line-seq r)))))

(defn -main [old new]
  (let [{:keys [vars shifts]} (diff (read-rows old) (read-rows new))
        f #(if % (format "%.4g" (double %)) "-")]
    (println "variable\tadded\tremoved\trevised\trevised-median\trevised-max\tavail-moved\tnew-median\tunits-added")
    (doseq [[v s] vars]
      (println (str/join "\t" [v (:added s) (:removed s) (:revised s) (f (:revised-median s)) (f (:revised-max s))
                               (:avail-moved s) (f (:new-median s)) (count (:units-added s))])))
    (println)
    (println "availability shift (months) -> rows:" (into (sorted-map) (apply merge-with + (vals shifts))))
    (println "unit-variables by shift:")
    (doseq [[sh uvs] (sort-by key (group-by (comp vec sort keys val) shifts))]
      (println " " sh (count uvs) "e.g." (str/join " " (map #(str/join ":" %) (take 6 (sort (map key uvs)))))))))
