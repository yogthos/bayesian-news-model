(ns bnm.onset-history-test
  (:require [bnm.onset-history :as oh]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is testing]]))

(deftest history-at-each-december
  (let [known (oh/known-onsets ["coup\tAAA\t2000-03-01\tcoup 1\t2000-03-01\t2000-03-01"
                                "coup\tAAA\t2000-11-01\tcoup 2\t2000-11-01\t2001-02-01"
                                "banking_crisis\tAAA\t2000-01-01\tx\t2000-01-01\t2000-01-01"])
        rows (filter #(= "AAA" (first %)) (oh/history known ["AAA"] 2000 2001))
        at (fn [y n] (last (first (filter #(and (= (str "history/coup_" n) (second %)) (= (str y "-12-31") (nth % 3))) rows))))]
    (testing "an onset counts once it is known: month plus lag, or its own known date if later"
      (is (= "0.0" (at 2000 "since")) "March's coup known in June")
      (is (= "1.0" (at 2000 "count3")) "November's coup known only in February")
      (is (= "2.0" (at 2001 "count3"))))
    (is (= "60.0" (last (first (filter #(= "history/war_onset_since" (second %)) rows)))) "none: 60")
    (is (not-any? #(str/includes? (second %) "banking") rows))))

(deftest the-port-reproduces-the-held-file
  (when (and (.exists (io/file "data/slow/events.tsv")) (.exists (io/file "data/derived/onset-history.tsv")))
    (let [out (str (System/getProperty "java.io.tmpdir") "/bnm-oh-" (System/currentTimeMillis) ".tsv")]
      (oh/-main "data/slow/events.tsv" out)
      (is (= (slurp "data/derived/onset-history.tsv") (slurp out))))))
