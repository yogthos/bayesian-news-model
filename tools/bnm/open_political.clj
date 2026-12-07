(ns bnm.open-political
  "Writes the open baseline's state table and conflict, war and coup
  catalogues (docs/OPEN-BASELINE.md, state entry years):

    data/derived/open/political-states.csv   iso,from,to (bnm.open-states)
    data/derived/open/political-events.tsv   events.tsv's form, these kinds
    data/derived/open/political-coverage.tsv kind, last month covered
    data/derived/open/political-excluded.tsv every event left out, and why

  jolt -A:tools -M -m bnm.open-political"
  (:require [bnm.geo :as geo]
            [bnm.open-events :as oe]
            [bnm.open-states :as os]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def dir "data/derived/open/")

(defn- write-tsv! [path rows]
  (io/make-parents path)
  (spit path (apply str (map #(str (str/join "\t" %) "\n") rows))))

(defn -main [& _]
  (let [{:keys [rows]} (os/table (geo/countries) (os/evidence) (os/reviewed))
        {:keys [events excluded coverage]} (oe/build)
        frontier (parse-long (subs (apply max-key #(compare % "") (vals coverage)) 0 4))]
    (os/write-states! (str dir "political-states.csv") rows frontier)
    (write-tsv! (str dir "political-events.tsv") events)
    (write-tsv! (str dir "political-coverage.tsv") (sort coverage))
    (write-tsv! (str dir "political-excluded.tsv")
                (into [["source" "id" "code" "year" "why"]]
                      (map (juxt :source :id :code :year :why) excluded)))
    (println (count rows) "states," (count events) "events," (count excluded) "excluded, frontier" frontier)))
