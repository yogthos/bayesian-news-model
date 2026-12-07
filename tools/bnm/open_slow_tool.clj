(ns bnm.open-slow-tool
  "Writes the open baseline's slow layer (bnm.open-slow):

    data/derived/open/series.tsv     series.tsv's form, open and replaced variables
    data/derived/open/variables.tsv  variables.tsv's form, sources rewritten
    data/derived/open/slow-status.tsv every variable's status and why

  jolt -A:tools -M -m bnm.open-slow-tool"
  (:require [bnm.open-slow :as os]
            [clojure.java.io :as io]
            [clojure.string :as str]))

(defn- write! [path rows]
  (io/make-parents path)
  (with-open [w (io/writer path)]
    (doseq [r rows] (.write w (str (str/join "\t" r) "\n")))))

(defn -main [& _]
  (let [{:keys [series variables report]} (os/build)]
    (write! "data/derived/open/series.tsv" series)
    (write! "data/derived/open/variables.tsv" variables)
    (write! "data/derived/open/slow-status.tsv" (cons ["variable" "status" "why" "source"] (map #(update % 1 name) report)))
    (println (count variables) "of" (count report) "variables," (count series) "rows;"
             (into (sorted-map) (frequencies (map (comp name second) report))))))
