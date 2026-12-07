;; Exclusion and assignment review (docs/OPEN-BASELINE.md): old events.tsv
;; against bnm.open-events, by unit and kind, and every exclusion.
;; jolt -A:tools -M docs/open/exclusion_review.clj
(require '[bnm.open-events :as oe] '[clojure.string :as str])
(let [{:keys [events excluded]} (oe/build)
      kinds #{"conflict_onset" "war_onset" "coup"}
      old (for [l (str/split-lines (slurp "data/slow/events.tsv")) :let [r (str/split l #"\t")] :when (kinds (first r))] r)
      cnt (fn [rs] (frequencies (map (juxt second first) rs)))
      o (cnt old) n (cnt events)
      yr (fn [r] (parse-long (subs (nth r 2) 0 4)))
      since (fn [rs y] (frequencies (map (juxt second first) (filter #(>= (yr %) y) rs))))
      o90 (since old 1990) n90 (since events 1990)
      keys* (sort (into (set (keys o)) (keys n)))]
  (println "| unit | kind | old | open | old since 1990 | open since 1990 |")
  (println "|---|---|---|---|---|---|")
  (doseq [k keys* :let [a (o k 0) b (n k 0)] :when (not= a b)]
    (println "|" (first k) "|" (second k) "|" a "|" b "|" (o90 k 0) "|" (n90 k 0) "|"))
  (println)
  (println "Units whose events since 1990 changed:" (vec (sort (distinct (map first (filter #(not= (o90 % 0) (n90 % 0)) keys*))))))
  (println)
  (println "| source | id | code | year | reason |")
  (println "|---|---|---|---|---|")
  (doseq [e (sort-by (juxt :code :year) excluded)]
    (println "|" (:source e) "|" (:id e) "|" (:code e) "|" (:year e) "|" (:why e) "|")))
