(ns bnm.open-fast-test
  (:require [bnm.open-fast :as of]
            [bnm.open-econ :as oe]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is]]))

(deftest a-redenomination-is-spliced-away
  (let [l (Math/log 1e6)
        s (of/splice [[2021 8 (+ l 1.0)] [2021 9 (+ l 1.1)] [2021 10 0.2]])]
    (is (< (Math/abs (- 0.1 (- (get-in s [1 2]) (get-in s [0 2])))) 1e-9) "earlier changes kept")
    (is (< (Math/abs (- (get-in s [2 2]) (get-in s [1 2]))) 1e-9) "the break month reads no change")))

(deftest fx-rows-end-of-month-without-the-us
  (let [h "FREQ:F,REF_AREA:A,COLLECTION:C,TIME_PERIOD:T,OBS_VALUE:V"
        rows (oe/csv-maps (str/join "\n" [h "M: M,GB: UK,E: End,2000-01,0.6" "M: M,GB: UK,A: Avg,2000-01,0.7"
                                          "M: M,US: US,E: End,2000-01,1" "A: A,GB: UK,E: End,2000,0.6"]))]
    (is (= [["GBR" "fast/fx" "m" "2000-01-31" "2000-02-29" (str (Math/log 0.6))]]
           (vec (of/fx-rows rows {"GB" "GBR" "US" "USA"}))))))

(deftest the-port-matches-the-held-fx-rows
  (when (and (.exists (io/file "data/fast/series.tsv")) (.exists (io/file "data/raw/fast-fx/WS_XRU_csv_flat.zip")))
    (let [held (with-open [r (io/reader "data/fast/series.tsv")] (filterv #(str/includes? % "\tfast/fx\t") (line-seq r)))
          port (mapv #(str/join "\t" %) (of/fx-rows (oe/read-zip-csv "data/raw/fast-fx/WS_XRU_csv_flat.zip") (of/iso2->3)))]
      (is (= (count held) (count port)))
      (is (= held port)))))
