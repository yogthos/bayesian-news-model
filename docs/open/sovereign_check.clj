;; BoC-BoE sovereign default onsets (yes-attr) against the current
;; sovereign_default catalogue (LV2018, RR, GMD; all no or unclear), from
;; data/derived/econ-events.csv and sovereign-boc.csv. A match is the same
;; country within a year. docs/OPEN-BASELINE.md, fiscal record.
;;
;;   jolt -A:tools -M docs/open/sovereign_check.clj
(ns sovereign-check
  (:require [clojure.string :as str]))

(defn- onsets [path]
  (set (for [l (rest (str/split-lines (slurp path)))
             :let [[k iso m] (str/split l #",")] :when (= k "sovereign_default")]
         [iso (quot (parse-long m) 12)])))

(defn- near [s [iso y]] (some #(contains? s [iso %]) [(dec y) y (inc y)]))

(let [cur (onsets "data/derived/econ-events.csv")
      boc (onsets "data/derived/sovereign-boc.csv")
      from (apply min (map second boc))
      cur* (set (filter #(>= (second %) from) cur))
      both (filter #(near boc %) cur*)
      cur-only (remove #(near boc %) cur*)
      boc-only (remove #(near cur* %) boc)]
  (println "current onsets:" (count cur) (str "(" (apply min (map second cur)) "-" (apply max (map second cur)) ")")
           "; BoC-BoE onsets:" (count boc) (str "(" from "-" (apply max (map second boc)) ")"))
  (println "current before" from ":" (- (count cur) (count cur*)))
  (println "from" from ": current" (count cur*) ", matched by BoC-BoE" (count both)
           ", current only" (count cur-only) ", BoC-BoE only" (count boc-only))
  (println "current only:" (sort cur-only))
  (println "BoC-BoE only:" (sort boc-only)))
