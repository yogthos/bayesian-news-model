(ns bnm.open-global-test
  (:require [bnm.open-global :as og]
            [bnm.open-econ :as oe]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is]]))

(deftest the-dollar-index-from-ws-eer
  (let [h "FREQ:Frequency,EER_TYPE:Type,EER_BASKET:Basket,REF_AREA:Area,TIME_PERIOD:Time,OBS_VALUE:Value"
        rows (oe/csv-maps (str/join "\n" [h "M: Monthly,N: Nominal,N: Narrow,US: United States,1964-01,118.4"
                                          "M: Monthly,R: Real,N: Narrow,US: United States,1964-01,90"
                                          "M: Monthly,N: Nominal,B: Broad,US: United States,1964-01,80"
                                          "M: Monthly,N: Nominal,N: Narrow,GB: United Kingdom,1964-01,70"
                                          "M: Monthly,N: Nominal,N: Narrow,US: United States,1964-02,"]))]
    (is (= {[1964 1] 118.4} (og/us-eer rows))))
  (is (= ["world" "global/usd_eer" "m" "1964-12-31" "1965-01-31" "1.5"] (og/line "global/usd_eer" 1964 12 1.5))))

(deftest the-port-matches-the-held-dollar-rows
  (when (.exists (io/file "data/derived/global-monthly.tsv"))
    (let [held (filterv #(str/includes? % "\tglobal/usd_eer\t") (str/split-lines (slurp "data/derived/global-monthly.tsv")))]
      (is (= held (mapv #(str/join "\t" %) (og/rows)))))))
