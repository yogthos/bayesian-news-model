(ns bnm.rer-annual-test
  (:require [bnm.rer-annual :as ra]
            [clojure.java.io :as io]
            [clojure.string :as str]
            [clojure.test :refer [deftest is]]))

(deftest the-latest-run-cumulates-prices
  (let [rows (ra/rer ["AAA\tfinance/fx_per_usd\ta\t2000-12-31\t2001-09-30\t10.0"
                      "AAA\tfinance/fx_per_usd\ta\t2001-12-31\t2002-09-30\t11.0"
                      "AAA\teconomy/inflation\ta\t2000-12-31\t2001-03-31\t5.0"
                      "AAA\teconomy/inflation\ta\t2001-12-31\t2002-10-31\t10.0"
                      "USA\teconomy/inflation\ta\t2000-12-31\t2001-01-31\t2.0"
                      "USA\teconomy/inflation\ta\t2001-12-31\t2002-01-31\t2.0"])]
    (is (= [["AAA" "derived/rer_usd" "a" "2000-12-31" "2001-09-30"] ["AAA" "derived/rer_usd" "a" "2001-12-31" "2002-10-31"]]
           (mapv #(subvec % 0 5) rows)) "available when the last input is")
    (is (< (Math/abs (- (+ (- (Math/log 11.0) (Math/log1p 0.1)) (Math/log1p 0.02)) (parse-double (get-in (vec rows) [1 5])))) 1e-12))))

(deftest the-port-matches-the-held-file
  ;; to the last bit or two: jolt's Math/log1p is up to 5 ulps off libm
  ;; (fixed upstream on jolt's fix/log1p-accuracy), so compare as numbers
  (when (.exists (io/file "data/derived/rer-annual.tsv"))
    (let [held (mapv #(str/split % #"\t") (str/split-lines (slurp "data/derived/rer-annual.tsv")))
          port (with-open [r (io/reader "data/slow/series.tsv")] (vec (ra/rer (line-seq r))))]
      (is (= (map #(subvec % 0 5) held) (map #(subvec % 0 5) port)))
      (is (every? true? (map (fn [h p] (< (Math/abs (- (parse-double (h 5)) (parse-double (p 5)))) 1e-13)) held port))))))
