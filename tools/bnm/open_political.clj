(ns bnm.open-political
  "Writes the open baseline's state table, event catalogues and what is
  read from them (docs/OPEN-BASELINE.md, state entry years; refit plumbing):

    data/derived/open/political-states.csv   iso,from,to (bnm.open-states)
    data/derived/open/political-events.tsv   events.tsv's form: conflict, war, coup
    data/derived/open/political-coverage.tsv kind, last month covered
    data/derived/open/political-excluded.tsv every event left out, and why
    data/derived/open/events.tsv             the open events.tsv: those, and the
                                             GDELT surges (open) from data/slow/events.tsv;
                                             no banking_crisis (held), no market_crash
                                             (pending OECD terms)
    data/derived/open/coverage.tsv           the open coverage.tsv, the same kinds
    data/derived/open/onset-history.tsv      bnm.onset-history of the open events
    data/derived/open/political-long.csv     header only: the pre-1946 catalogues
                                             (COW, Archigos) are dropped

  jolt -A:tools -M -m bnm.open-political"
  (:require [bnm.geo :as geo]
            [bnm.onset-history :as oh]
            [bnm.open-events :as oe]
            [bnm.open-states :as os]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(def dir "data/derived/open/")

(def surges
  "The kinds kept from data/slow/events.tsv as held: GDELT bins (yes-attr)."
  #{"protest_surge" "violence_surge"})

(defn- write-tsv! [path rows]
  (io/make-parents path)
  (spit path (apply str (map #(str (str/join "\t" %) "\n") rows))))

(defn- held-rows [path keep?]
  (with-open [r (io/reader path)]
    (vec (filter #(keep? (first %)) (map #(str/split % #"\t" -1) (line-seq r))))))

(defn -main [& _]
  (let [{:keys [rows]} (os/table (geo/countries) (os/evidence) (os/reviewed))
        {:keys [events excluded coverage]} (oe/build)
        frontier (parse-long (subs (apply max-key #(compare % "") (vals coverage)) 0 4))
        open-events (vec (sort (concat events (held-rows "data/slow/events.tsv" surges))))
        open-coverage (sort (concat coverage (held-rows "data/slow/coverage.tsv" surges)))]
    (os/write-states! (str dir "political-states.csv") rows frontier)
    (write-tsv! (str dir "political-events.tsv") events)
    (write-tsv! (str dir "political-coverage.tsv") (sort coverage))
    (write-tsv! (str dir "political-excluded.tsv")
                (into [["source" "id" "code" "year" "why"]]
                      (map (juxt :source :id :code :year :why) excluded)))
    (write-tsv! (str dir "events.tsv") open-events)
    (write-tsv! (str dir "coverage.tsv") open-coverage)
    (write-tsv! (str dir "onset-history.tsv") (oh/history (oh/known-onsets (map #(str/join "\t" %) open-events)) (oh/units) 1946 2026))
    (spit (str dir "political-long.csv") "kind,iso,year,source\n")
    (println (count rows) "states," (count events) "events," (count excluded) "excluded, frontier" frontier ";"
             (count open-events) "open events," (sort (frequencies (map first open-events))))))
