(ns states-check
  "Entry years from V-Dem v2svindep against data/derived/political-states.csv."
  (:require [clojure.string :as str]))

(def root "/Users/yogthos/src/bayesian-news-model/")

(defn rows [path sep]
  (map #(mapv (fn [s] (str/replace s "\"" "")) (str/split % sep -1)) (rest (str/split-lines (slurp path)))))

;; {code {year 0|1}}
(def indep
  (reduce (fn [acc [code year v]]
            (if (str/blank? v) acc (assoc-in acc [code (parse-long year)] (long (parse-double v)))))
          {} (rows "/private/tmp/claude-501/s/640246919859/scratchpad/clio/vdem-indep.csv" #",")))

(defn current-run-start
  "The first year of the independent run that reaches the series' last year,
  or nil when the polity is not independent at its last year."
  [ys]
  (let [last-y (apply max (keys ys))]
    (when (and (>= last-y 2024) (= 1 (ys last-y)))
      (loop [y last-y] (if (= 1 (get ys (dec y))) (recur (dec y)) y)))))

(def gw (into {} (for [[iso a b] (rows (str root "data/derived/political-states.csv") #",")] [iso [(parse-long a) (parse-long b)]])))

(def event-units
  (reduce (fn [acc l] (let [[k iso] (str/split l #"\t")]
                        (if (#{"conflict_onset" "war_onset" "coup"} k) (update acc iso (fnil conj #{}) k) acc)))
          {} (str/split-lines (slurp (str root "data/slow/events.tsv")))))

(defn -main [& _]
  (let [vd (into {} (keep (fn [[c ys]] (when-let [s (current-run-start ys)] [c s])) indep))
        ended (sort (remove vd (keys indep)))
        both (filter vd (keys gw))
        eff (fn [y] (max 1946 y))
        diff (sort-by first (for [c both :let [a (eff (first (gw c))) b (eff (vd c))] :when (not= a b)] [c a b]))]
    (println "V-Dem polities:" (count indep) "| independent at their last year:" (count vd))
    (println "V-Dem polities not independent at their last year (historical or dependent):" (vec ended))
    (println "in GW file, not V-Dem current:" (vec (sort (remove vd (keys gw)))))
    (println "V-Dem current, not in GW file:" (vec (sort (remove gw (keys vd)))))
    (println "on overlap" (count both) "| entry year (from 1946) differs:" (count diff))
    (doseq [d diff] (println "  " d))
    (println "event units (conflict/war/coup) in neither:" (vec (sort (remove #(or (vd %) (gw %)) (keys event-units)))))
    (println "event units only in V-Dem current:" (vec (sort (filter #(and (vd %) (not (gw %))) (keys event-units)))))))

(-main)
