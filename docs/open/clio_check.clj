(ns clio-check
  "Zero/coverage evidence for V-Dem e_miinterc (Clio/Brecke internal armed
  conflict, V-Dem's recode) as the pre-1946 conflict_onset long catalogue."
  (:require [clojure.string :as str]))

(def root "/Users/yogthos/src/bayesian-news-model/")

(defn csv-rows [path]
  (map #(str/split % #"," -1) (rest (str/split-lines (slurp path)))))

(defn unquote* [s] (str/replace s "\"" ""))

;; {code {year 0|1}}; only observed (non-NA) years
(def series
  (reduce (fn [acc [code _name year v _cw]]
            (let [code (unquote* code) v (unquote* v)]
              (if (str/blank? v) acc
                  (assoc-in acc [code (parse-long (unquote* year))] (long (parse-double v))))))
          {} (map (fn [r] (if (> (count r) 5)
                            ;; country names with commas
                            (let [n (count r)] [(first r) nil (nth r (- n 3)) (nth r (- n 2)) (nth r (- n 1))])
                            r))
                  (csv-rows "/private/tmp/claude-501/s/640246919859/scratchpad/clio/vdem-conflict.csv"))))

(defn onsets
  "Years y with 1 and an observed 0 at y-1."
  [ys]
  (sort (for [[y v] ys :when (and (= 1 v) (= 0 (get ys (dec y))))] y)))

(defn not-onsets
  "1s that start a run without an observed preceding zero: the first observed
  1, or a 1 after an unknown gap."
  [ys]
  (sort (for [[y v] ys :when (and (= 1 v) (nil? (get ys (dec y))))] y)))

(defn gaps
  "Interior unobserved years between the first and last observed year."
  [ys]
  (let [ks (sort (keys ys))]
    (if (seq ks)
      (count (remove ys (range (first ks) (inc (last ks)))))
      0)))

(def states
  (into {} (for [[iso from to] (csv-rows (str root "data/derived/political-states.csv"))]
             [iso [(parse-long from) (parse-long to)]])))

(def cow
  (reduce (fn [acc [kind iso year _]]
            (if (= kind "conflict_onset") (update acc iso (fnil conj #{}) (parse-long year)) acc))
          {} (csv-rows (str root "data/derived/political-long.csv"))))

(def ucdp
  (reduce (fn [acc l]
            (let [[kind iso date] (str/split l #"\t")]
              (if (= kind "conflict_onset") (update acc iso (fnil conj #{}) (parse-long (subs date 0 4))) acc)))
          {} (str/split-lines (slurp (str root "data/slow/events.tsv")))))

(defn near? [s y] (some #(contains? s %) [(dec y) y (inc y)]))

(defn agreement [a b lo hi]
  "Onsets of a in [lo, hi] matched by b within a year, over countries in both."
  (let [pairs (for [iso (keys a) :let [xs (filter #(<= lo % hi) (a iso))] x xs] [iso x])]
    {:n (count pairs) :matched (count (filter (fn [[iso x]] (near? (get b iso #{}) x)) pairs))}))

(defn -main [& _]
  (let [codes (sort (keys series))
        clio (into {} (for [c codes] [c (set (onsets (series c)))]))
        in-states (filter states codes)
        not-in (remove states codes)
        span (fn [lo hi m] (into {} (for [[k s] m] [k (set (filter #(<= lo % hi) s))])))]
    (println "countries with any observed year:" (count codes)
             "| in political-states:" (count in-states) "| not:" (count not-in) (vec not-in))
    (println "states with no Clio series at all:" (count (remove series (keys states)))
             (vec (sort (remove series (keys states)))))
    (println "observed country-years:" (reduce + (map (comp count series) codes))
             "| interior gaps:" (reduce + (map (comp gaps series) codes)))
    (println "series start years (min/median/max):"
             (let [s (sort (map #(apply min (keys (series %))) codes))] [(first s) (nth s (quot (count s) 2)) (last s)])
             "| end years:" (frequencies (map #(apply max (keys (series %))) codes)))
    (let [os (mapcat (fn [c] (map #(vector c %) (onsets (series c)))) in-states)
          pre (filter #(<= 1816 (second %) 1945) os)
          rejected (mapcat (fn [c] (map #(vector c %) (not-onsets (series c)))) in-states)]
      (println "onsets (observed 0 then 1), states:" (count os) "| 1816-1945:" (count pre))
      (println "1s with no observed preceding 0 (not onsets):" (count rejected)
               "| of them 1816-1945:" (count (filter #(<= 1816 (second %) 1945) rejected)))
      (println "countries with repeated onsets 1816-1945:"
               (count (filter #(> % 1) (vals (frequencies (map first pre)))))))
    (println "COW 1816-1945 onsets matched by Clio within a year:" (agreement (span 1816 1945 cow) clio 1816 1945))
    (println "Clio 1816-1945 onsets matched by COW within a year:" (agreement (span 1816 1945 (select-keys clio in-states)) cow 1816 1945))
    (println "UCDP 1946-2000 onsets matched by Clio within a year:" (agreement (span 1946 2000 ucdp) clio 1946 2000))
    (println "Clio 1946-2000 onsets matched by UCDP within a year:" (agreement (span 1946 2000 (select-keys clio in-states)) ucdp 1946 2000))))

(-main)
