;; The slow layer's 194 variables by open status (bnm.open-slow/status), by
;; domain. docs/OPEN-BASELINE.md, reduced scope.
;;
;;   jolt -A:tools -M docs/open/scope_check.clj
(ns scope-check
  (:require [bnm.open-slow :as os]
            [clojure.string :as str]))

(let [rows (for [l (str/split-lines (slurp "data/slow/variables.tsv"))
                 :let [[v d _ _ src] (str/split l #"\t")]]
             [v d (os/status src)])
      ks [:open :replace :agency :pending :blocked]]
  (println "| domain | open | replace | agency | pending | blocked |")
  (println "|---|---|---|---|---|---|")
  (doseq [[d rs] (sort (group-by second rows))]
    (let [f (frequencies (map (comp first #(nth % 2)) rs))]
      (println (str "| " d " | " (str/join " | " (map #(get f % 0) ks)) " |"))))
  (let [f (frequencies (map (comp first #(nth % 2)) rows))]
    (println (str "| all " (count rows) " | " (str/join " | " (map #(get f % 0) ks)) " |"))))
