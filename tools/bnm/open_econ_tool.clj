(ns bnm.open-econ-tool
  "Writes the open baseline's currency and inflation crisis catalogues
  (bnm.open-econ) in bnm.economic-events' forms:

    data/derived/open/econ-events.csv
    data/derived/open/econ-coverage.csv
    data/derived/open/econ-gaps.csv

  jolt -A:tools -M -m bnm.open-econ-tool"
  (:require [bnm.open-econ :as oe]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn- write! [path header rows]
  (io/make-parents path)
  (spit path (apply str header "\n" (map #(str (str/join "," %) "\n") rows))))

(defn -main [& _]
  (let [{:keys [events coverage gaps]} (oe/build)]
    (write! "data/derived/open/econ-events.csv" "kind,iso,month,busy" events)
    (write! "data/derived/open/econ-coverage.csv" "kind,iso,from,through" coverage)
    (write! "data/derived/open/econ-gaps.csv" "kind,iso,from,through" gaps)
    (doseq [k ["currency_crisis" "inflation_crisis" "growth_collapse"]]
      (println k (count (filter #(= k (first %)) events)) "onsets in"
               (count (set (map second (filter #(= k (first %)) events)))) "countries,"
               (count (filter #(= k (first %)) coverage)) "covered,"
               (count (filter #(= k (first %)) gaps)) "gap runs"))))
